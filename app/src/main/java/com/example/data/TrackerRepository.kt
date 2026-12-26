package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

sealed interface SyncOutcome {
    data class Success(val point: LocationPointEntity, val deviceName: String) : SyncOutcome
    data class Failure(val messageBn: String) : SyncOutcome
}

class TrackerRepository(
    private val database: AppDatabase,
    val credentialsStore: CredentialsStore
) {
    private val deviceDao = database.trackerDeviceDao()
    private val pointDao = database.locationPointDao()
    private val logDao = database.commandLogDao()
    private val maintenanceDao = database.maintenanceDao()

    val deviceFlow: Flow<TrackerDeviceEntity> = deviceDao.observeDevice()
        .map { it ?: TrackerDeviceEntity() }

    val locationsFlow: Flow<List<LocationPointEntity>> = pointDao.observeAllPoints()

    val commandLogsFlow: Flow<List<CommandLogEntity>> = logDao.observeRecentLogs()

    val maintenanceFlow: Flow<List<MaintenanceItemEntity>> = maintenanceDao.observeAll()

    suspend fun saveDevice(device: TrackerDeviceEntity, traccarPassword: String? = null) {
        deviceDao.upsertDevice(device.copy(id = 1, updatedAt = System.currentTimeMillis()))
        if (traccarPassword != null) {
            credentialsStore.setTraccarPassword(traccarPassword)
        }
    }

    suspend fun addParsedLocation(parsed: ParsedSt901Location): LocationPointEntity {
        val entity = LocationPointEntity(
            latitude = parsed.latitude,
            longitude = parsed.longitude,
            speedKmh = parsed.speedKmh,
            batteryLevel = parsed.batteryLevel,
            fixStatus = parsed.fixStatus,
            source = PointSource.SMS.name,
            deviceTimeLabel = parsed.deviceTimeLabel,
            rawMessage = parsed.rawMessage,
            deviceReportedId = parsed.deviceReportedId,
            timestampMillis = System.currentTimeMillis()
        )
        val insertedId = pointDao.insertPoint(entity)
        return entity.copy(id = insertedId)
    }

    suspend fun addManualLocation(lat: Double, lng: Double, note: String = ""): LocationPointEntity {
        val now = System.currentTimeMillis()
        val label = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(now)
        val entity = LocationPointEntity(
            latitude = lat,
            longitude = lng,
            speedKmh = 0f,
            fixStatus = "A",
            source = PointSource.MANUAL.name,
            deviceTimeLabel = label,
            rawMessage = note,
            timestampMillis = now
        )
        val insertedId = pointDao.insertPoint(entity)
        return entity.copy(id = insertedId)
    }

    suspend fun applyParsedConfig(config: ParsedSt901Config) {
        val current = deviceDao.getDevice() ?: TrackerDeviceEntity()
        deviceDao.upsertDevice(
            current.copy(
                id = 1,
                deviceId = config.deviceId ?: current.deviceId,
                apn = config.apn ?: current.apn,
                serverHost = config.serverHost ?: current.serverHost,
                serverPort = config.serverPort ?: current.serverPort,
                timezoneOffset = config.timezone ?: current.timezoneOffset,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setGeofenceCenter(lat: Double, lng: Double, radiusMeters: Int, enabled: Boolean) {
        val current = deviceDao.getDevice() ?: TrackerDeviceEntity()
        deviceDao.upsertDevice(
            current.copy(
                id = 1,
                geofenceLat = lat,
                geofenceLng = lng,
                geofenceRadiusMeters = radiusMeters.coerceIn(100, 10_000),
                geofenceEnabled = enabled,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun logCommand(titleBn: String, commandText: String, actionType: String) {
        logDao.insertLog(
            CommandLogEntity(
                titleBn = titleBn,
                commandText = commandText,
                actionType = actionType,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteLocation(id: Long) = pointDao.deleteById(id)

    suspend fun clearHistory() = pointDao.clearAll()

    suspend fun clearCommandLogs() = logDao.clearAll()

    suspend fun upsertMaintenance(item: MaintenanceItemEntity) =
        maintenanceDao.upsert(item.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteMaintenance(id: Long) = maintenanceDao.deleteById(id)

    suspend fun syncFromTraccar(): SyncOutcome = withContext(Dispatchers.IO) {
        val device = deviceDao.getDevice() ?: TrackerDeviceEntity()
        val url = device.traccarUrl.trim()
        val email = device.traccarEmail.trim()
        val password = credentialsStore.getTraccarPassword()

        if (url.isBlank() || email.isBlank() || password.isBlank()) {
            return@withContext SyncOutcome.Failure(
                "সার্ভার সিঙ্ক করতে ট্র্যাকার ট্যাবে Traccar URL, ইমেইল ও পাসওয়ার্ড দিন।"
            )
        }

        try {
            val api = TraccarClientFactory.create(url, email, password)
            val devices = api.getDevices()
            if (devices.isEmpty()) {
                return@withContext SyncOutcome.Failure("এই অ্যাকাউন্টে কোনো ST-901 ডিভাইস পাওয়া যায়নি।")
            }

            val matched = devices.firstOrNull {
                (device.deviceId.isNotBlank() && it.uniqueId.equals(device.deviceId.trim(), ignoreCase = true)) ||
                    (device.traccarDeviceId != null && it.id == device.traccarDeviceId)
            } ?: devices.first()

            val positions = api.getPositions(deviceId = matched.id)
            val latest = positions.firstOrNull()
                ?: return@withContext SyncOutcome.Failure(
                    "\"${matched.name}\" পাওয়া গেছে, কিন্তু এখনো কোনো GPS লোকেশন রিপোর্ট আসেনি।"
                )

            // Traccar speed is in knots (1 knot = 1.852 km/h)
            val speedKmh = (latest.speed * 1.852).toFloat()
            val batteryPct = latest.attributes?.batteryLevel?.roundToInt()
            val now = System.currentTimeMillis()
            val timeLabel = latest.fixTime?.take(16)?.replace("T", " ")
                ?: SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(now)

            val entity = LocationPointEntity(
                latitude = latest.latitude,
                longitude = latest.longitude,
                speedKmh = speedKmh,
                batteryLevel = batteryPct,
                fixStatus = if (latest.valid) "A" else "V",
                source = PointSource.TRACCAR.name,
                deviceTimeLabel = timeLabel,
                rawMessage = "Traccar: ${matched.name} (${matched.uniqueId})",
                deviceReportedId = matched.uniqueId,
                timestampMillis = now
            )
            val id = pointDao.insertPoint(entity)
            deviceDao.upsertDevice(
                device.copy(
                    id = 1,
                    traccarDeviceId = matched.id,
                    deviceId = device.deviceId.ifBlank { matched.uniqueId },
                    updatedAt = now
                )
            )
            SyncOutcome.Success(entity.copy(id = id), matched.name)
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                SyncOutcome.Failure("ইমেইল বা পাসওয়ার্ড ভুল হয়েছে (HTTP ${e.code()})।")
            } else {
                SyncOutcome.Failure("সার্ভার থেকে ত্রুটি এসেছে (HTTP ${e.code()})।")
            }
        } catch (e: Exception) {
            SyncOutcome.Failure("সার্ভারে যুক্ত হওয়া যায়নি: ${e.localizedMessage ?: "নেটওয়ার্ক সমস্যা"}")
        }
    }
}
