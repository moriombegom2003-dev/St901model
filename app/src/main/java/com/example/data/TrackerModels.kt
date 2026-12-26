package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class VehicleType(val labelBn: String) {
    BIKE("বাইক"),
    CAR("কার"),
    CNG("সিএনজি"),
    VAN("ভ্যান/ট্রাক"),
    PERSONAL("ব্যক্তিগত")
}

enum class PointSource(val labelBn: String) {
    SMS("SMS"),
    TRACCAR("সার্ভার"),
    MANUAL("ম্যানুয়াল")
}

enum class AppTab(val route: String) {
    MAP("map"),
    HISTORY("history"),
    COMMANDS("commands"),
    MORE("more")
}

enum class MoreSubScreen {
    HUB,
    KM_SUMMARY,
    MAINTENANCE,
    SETUP_WIZARD,
    TRACKER_SETTINGS
}

enum class TrackingMode(val labelBn: String, val shortDescBn: String) {
    BOTH("দুটোই একসাথে (সেরা)", "SMS লোকেশন + অনলাইন সার্ভার লাইভ ট্র্যাকিং দুটোই চালু থাকবে"),
    SMS_ONLY("শুধু SMS মোড", "কোনো সার্ভার বা মাসিক বিল নেই — কল/SMS-এ Google Maps লিংক"),
    SERVER_LIVE("অনলাইন সার্ভার মোড", "SinoTrack ফ্রি সার্ভার বা নিজের Traccar সার্ভারে লাইভ ম্যাপ")
}

@Entity(tableName = "tracker_devices")
data class TrackerDeviceEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "আমার ST-901",
    val vehiclePlate: String = "",
    val deviceId: String = "",
    val simNumber: String = "",
    val smsPassword: String = "0000",
    val vehicleType: String = VehicleType.CAR.name,
    val apn: String = "gpinternet",
    val serverHost: String = "45.112.204.245",
    val serverPort: Int = 8090,
    val timezoneOffset: String = "E06",
    val geofenceEnabled: Boolean = false,
    val geofenceLat: Double? = null,
    val geofenceLng: Double? = null,
    val geofenceRadiusMeters: Int = 500,
    val traccarUrl: String = "",
    val traccarEmail: String = "",
    val traccarDeviceId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun vehicleTypeEnum(): VehicleType =
        runCatching { VehicleType.valueOf(vehicleType) }.getOrDefault(VehicleType.CAR)

    fun isConfigured(): Boolean = simNumber.isNotBlank() || deviceId.isNotBlank() || traccarUrl.isNotBlank()
}

@Entity(tableName = "location_points")
data class LocationPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float = 0f,
    val batteryLevel: Int? = null,
    val fixStatus: String = "A",
    val source: String = PointSource.SMS.name,
    val deviceTimeLabel: String = "",
    val rawMessage: String = "",
    val deviceReportedId: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
) {
    fun sourceEnum(): PointSource =
        runCatching { PointSource.valueOf(source) }.getOrDefault(PointSource.SMS)

    fun isValidFix(): Boolean = !fixStatus.equals("V", ignoreCase = true)
}

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleBn: String,
    val commandText: String,
    val actionType: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "maintenance_items")
data class MaintenanceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetKm: Int = 0,
    val currentKm: Int = 0,
    val dueDateMillis: Long? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

fun haversineDistanceMeters(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val earthRadiusMeters = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2).pow(2)
    val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return earthRadiusMeters * c
}

fun calculatePathDistanceKm(points: List<LocationPointEntity>): Double {
    if (points.size < 2) return 0.0
    val sorted = points.sortedBy { it.timestampMillis }
    var meters = 0.0
    for (i in 1 until sorted.size) {
        meters += haversineDistanceMeters(
            sorted[i - 1].latitude,
            sorted[i - 1].longitude,
            sorted[i].latitude,
            sorted[i].longitude
        )
    }
    return meters / 1000.0
}
