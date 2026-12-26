package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppTab
import com.example.data.CommandLogEntity
import com.example.data.CredentialsStore
import com.example.data.LocationPointEntity
import com.example.data.MaintenanceItemEntity
import com.example.data.MoreSubScreen
import com.example.data.PointSource
import com.example.data.St901ParseResult
import com.example.data.St901SmsParser
import com.example.data.SyncOutcome
import com.example.data.TileCacheManager
import com.example.data.TrackerDeviceEntity
import com.example.data.TrackerRepository
import com.example.data.TrackingMode
import com.example.data.calculatePathDistanceKm
import com.example.data.haversineDistanceMeters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class HistoryFilter(val labelBn: String) {
    ALL("সব"),
    SMS("SMS"),
    SERVER("সার্ভার")
}

data class HistoryStats(
    val totalPoints: Int = 0,
    val maxSpeedKmh: Float = 0f,
    val totalDistanceKm: Double = 0.0,
    val todayKm: Double = 0.0,
    val yesterdayKm: Double = 0.0,
    val last7DaysKm: Double = 0.0,
    val thisMonthKm: Double = 0.0
)

data class TrackerUiState(
    val currentTab: AppTab = AppTab.MAP,
    val moreSubScreen: MoreSubScreen = MoreSubScreen.HUB,
    val device: TrackerDeviceEntity = TrackerDeviceEntity(),
    val locations: List<LocationPointEntity> = emptyList(),
    val maintenanceItems: List<MaintenanceItemEntity> = emptyList(),
    val focusedLocation: LocationPointEntity? = null,
    val commandLogs: List<CommandLogEntity> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val isSyncing: Boolean = false,
    val showPasteDialog: Boolean = false,
    val showManualCoordDialog: Boolean = false,
    val darkMode: Boolean = false,
    val isPinEnabled: Boolean = false,
    val isUnlocked: Boolean = true,
    val traccarPasswordSaved: Boolean = false,
    val trackingMode: TrackingMode = TrackingMode.BOTH,
    val completedSteps: Set<Int> = emptySet()
) {
    val latestLocation: LocationPointEntity? get() = locations.firstOrNull()
    val activeMapPoint: LocationPointEntity? get() = focusedLocation ?: latestLocation

    val filteredLocations: List<LocationPointEntity>
        get() = when (historyFilter) {
            HistoryFilter.ALL -> locations
            HistoryFilter.SMS -> locations.filter { it.source == PointSource.SMS.name }
            HistoryFilter.SERVER -> locations.filter { it.source == PointSource.TRACCAR.name }
        }

    val historyStats: HistoryStats
        get() {
            if (locations.isEmpty()) return HistoryStats()
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startOfToday = cal.timeInMillis
            val startOfYesterday = startOfToday - 86_400_000L
            val startOf7Days = startOfToday - 6 * 86_400_000L

            val monthCal = Calendar.getInstance()
            monthCal.set(Calendar.DAY_OF_MONTH, 1)
            monthCal.set(Calendar.HOUR_OF_DAY, 0)
            monthCal.set(Calendar.MINUTE, 0)
            monthCal.set(Calendar.SECOND, 0)
            monthCal.set(Calendar.MILLISECOND, 0)
            val startOfMonth = monthCal.timeInMillis

            val todayPts = locations.filter { it.timestampMillis >= startOfToday }
            val yestPts = locations.filter { it.timestampMillis in startOfYesterday until startOfToday }
            val weekPts = locations.filter { it.timestampMillis >= startOf7Days }
            val monthPts = locations.filter { it.timestampMillis >= startOfMonth }

            return HistoryStats(
                totalPoints = locations.size,
                maxSpeedKmh = locations.maxOfOrNull { it.speedKmh } ?: 0f,
                totalDistanceKm = calculatePathDistanceKm(locations),
                todayKm = calculatePathDistanceKm(todayPts),
                yesterdayKm = calculatePathDistanceKm(yestPts),
                last7DaysKm = calculatePathDistanceKm(weekPts),
                thisMonthKm = calculatePathDistanceKm(monthPts)
            )
        }

    fun distanceInRangeKm(startMillis: Long, endMillis: Long): Double {
        val pts = locations.filter { it.timestampMillis in startMillis..endMillis }
        return calculatePathDistanceKm(pts)
    }

    val isOutsideGeofence: Boolean
        get() {
            val d = device
            val point = latestLocation ?: return false
            val gLat = d.geofenceLat ?: return false
            val gLng = d.geofenceLng ?: return false
            if (!d.geofenceEnabled) return false
            return haversineDistanceMeters(gLat, gLng, point.latitude, point.longitude) > d.geofenceRadiusMeters
        }

    val distanceFromGeofenceMeters: Double?
        get() {
            val d = device
            val point = latestLocation ?: return null
            val gLat = d.geofenceLat ?: return null
            val gLng = d.geofenceLng ?: return null
            return haversineDistanceMeters(gLat, gLng, point.latitude, point.longitude)
        }
}

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val credentialsStore = CredentialsStore(application)
    private val database = AppDatabase.getInstance(application)
    val repository = TrackerRepository(database, credentialsStore)
    val tileCacheManager = TileCacheManager(application)

    private val _currentTab = MutableStateFlow(AppTab.MAP)
    private val _moreSubScreen = MutableStateFlow(MoreSubScreen.HUB)
    private val _focusedLocationId = MutableStateFlow<Long?>(null)
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val _isSyncing = MutableStateFlow(false)
    private val _showPasteDialog = MutableStateFlow(false)
    private val _showManualCoordDialog = MutableStateFlow(false)
    private val _isUnlocked = MutableStateFlow(!credentialsStore.isPinEnabled.value)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val uiState: StateFlow<TrackerUiState> = combine(
        repository.deviceFlow,
        repository.locationsFlow,
        repository.maintenanceFlow,
        repository.commandLogsFlow,
        _currentTab,
        _moreSubScreen,
        _focusedLocationId,
        _historyFilter,
        _isSyncing,
        _showPasteDialog,
        _showManualCoordDialog,
        credentialsStore.isDarkMode,
        credentialsStore.isPinEnabled,
        _isUnlocked,
        credentialsStore.trackingMode,
        credentialsStore.completedSteps
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val device = values[0] as TrackerDeviceEntity
        @Suppress("UNCHECKED_CAST")
        val locations = values[1] as List<LocationPointEntity>
        @Suppress("UNCHECKED_CAST")
        val maintenance = values[2] as List<MaintenanceItemEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[3] as List<CommandLogEntity>
        val tab = values[4] as AppTab
        val sub = values[5] as MoreSubScreen
        val focusedId = values[6] as Long?
        val filter = values[7] as HistoryFilter
        val syncing = values[8] as Boolean
        val pasteOpen = values[9] as Boolean
        val manualOpen = values[10] as Boolean
        val dark = values[11] as Boolean
        val pinEnabled = values[12] as Boolean
        val unlocked = values[13] as Boolean
        val mode = values[14] as TrackingMode
        @Suppress("UNCHECKED_CAST")
        val steps = values[15] as Set<Int>

        TrackerUiState(
            currentTab = tab,
            moreSubScreen = sub,
            device = device,
            locations = locations,
            maintenanceItems = maintenance,
            focusedLocation = locations.firstOrNull { it.id == focusedId },
            commandLogs = logs,
            historyFilter = filter,
            isSyncing = syncing,
            showPasteDialog = pasteOpen,
            showManualCoordDialog = manualOpen,
            darkMode = dark,
            isPinEnabled = pinEnabled,
            isUnlocked = unlocked,
            traccarPasswordSaved = credentialsStore.getTraccarPassword().isNotBlank(),
            trackingMode = mode,
            completedSteps = steps
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrackerUiState(
            darkMode = credentialsStore.isDarkMode.value,
            isPinEnabled = credentialsStore.isPinEnabled.value,
            isUnlocked = !credentialsStore.isPinEnabled.value,
            trackingMode = credentialsStore.trackingMode.value,
            completedSteps = credentialsStore.completedSteps.value
        )
    )

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
        if (tab != AppTab.MORE) {
            _moreSubScreen.value = MoreSubScreen.HUB
        }
    }

    fun openMoreSubScreen(sub: MoreSubScreen) {
        _currentTab.value = AppTab.MORE
        _moreSubScreen.value = sub
    }

    fun backFromMoreSubScreen() {
        _moreSubScreen.value = MoreSubScreen.HUB
    }

    fun focusLocationOnMap(point: LocationPointEntity) {
        _focusedLocationId.value = point.id
        _currentTab.value = AppTab.MAP
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun openPasteDialog() { _showPasteDialog.value = true }
    fun dismissPasteDialog() { _showPasteDialog.value = false }
    fun openManualCoordDialog() { _showManualCoordDialog.value = true }
    fun dismissManualCoordDialog() { _showManualCoordDialog.value = false }

    fun toggleDarkMode(enabled: Boolean) {
        credentialsStore.setDarkMode(enabled)
    }

    fun getTraccarPassword(): String = credentialsStore.getTraccarPassword()

    fun saveDeviceConfig(device: TrackerDeviceEntity, newTraccarPassword: String?) {
        viewModelScope.launch {
            repository.saveDevice(device, newTraccarPassword)
            _snackbarMessage.tryEmit("ট্র্যাকারের তথ্য সেভ হয়েছে ✓")
        }
    }

    fun updateApn(apn: String) {
        viewModelScope.launch {
            val current = uiState.value.device
            repository.saveDevice(current.copy(apn = apn.trim()))
        }
    }

    fun updateServer(host: String, port: Int) {
        viewModelScope.launch {
            val current = uiState.value.device
            repository.saveDevice(current.copy(serverHost = host.trim(), serverPort = port))
            _snackbarMessage.tryEmit("সার্ভার আপডেট হয়েছে: $host:$port")
        }
    }

    fun setTrackingMode(mode: TrackingMode) {
        credentialsStore.setTrackingMode(mode)
        _snackbarMessage.tryEmit("মোড নির্বাচিত: ${mode.labelBn}")
    }

    fun setStepCompleted(step: Int, completed: Boolean) {
        credentialsStore.setStepCompleted(step, completed)
    }

    fun saveQuickSimInfo(simNumber: String, password: String, deviceId: String, apn: String) {
        viewModelScope.launch {
            val current = uiState.value.device
            repository.saveDevice(
                current.copy(
                    simNumber = simNumber.trim(),
                    smsPassword = St901SmsParser.normalizePassword(password),
                    deviceId = deviceId.trim().ifBlank { current.deviceId },
                    apn = apn.trim().ifBlank { "gpinternet" }
                )
            )
            credentialsStore.setStepCompleted(1, simNumber.isNotBlank())
            _snackbarMessage.tryEmit("সিম ও পাসওয়ার্ড সেভ হয়েছে ✓")
        }
    }

    fun saveMaintenanceItem(item: MaintenanceItemEntity) {
        viewModelScope.launch {
            repository.upsertMaintenance(item)
            _snackbarMessage.tryEmit("মেইনটেন্যান্স রিমাইন্ডার সেভ হয়েছে ✓")
        }
    }

    fun deleteMaintenanceItem(id: Long) {
        viewModelScope.launch {
            repository.deleteMaintenance(id)
            _snackbarMessage.tryEmit("রিমাইন্ডার মুছে ফেলা হয়েছে")
        }
    }

    fun parseAndSaveSms(rawText: String) {
        when (val result = St901SmsParser.parse(rawText)) {
            is St901ParseResult.Location -> {
                viewModelScope.launch {
                    val saved = repository.addParsedLocation(result.data)
                    credentialsStore.setStepCompleted(4, true)
                    _focusedLocationId.value = saved.id
                    _showPasteDialog.value = false
                    _currentTab.value = AppTab.MAP
                    _snackbarMessage.tryEmit("নতুন লোকেশন ম্যাপে যুক্ত হয়েছে ✓")
                }
            }
            is St901ParseResult.Config -> {
                viewModelScope.launch {
                    repository.applyParsedConfig(result.data)
                    credentialsStore.setStepCompleted(1, true)
                    _showPasteDialog.value = false
                    _snackbarMessage.tryEmit("RCONF তথ্য ট্র্যাকার প্রোফাইলে আপডেট হয়েছে ✓")
                }
            }
            is St901ParseResult.Error -> {
                _snackbarMessage.tryEmit(result.reasonBn)
            }
        }
    }

    fun addManualCoordinate(latText: String, lngText: String, note: String) {
        val lat = latText.trim().toDoubleOrNull()
        val lng = lngText.trim().toDoubleOrNull()
        if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
            _snackbarMessage.tryEmit("সঠিক Latitude (-90..90) এবং Longitude (-180..180) লিখুন।")
            return
        }
        viewModelScope.launch {
            val saved = repository.addManualLocation(lat, lng, note.trim())
            _focusedLocationId.value = saved.id
            _showManualCoordDialog.value = false
            _currentTab.value = AppTab.MAP
            _snackbarMessage.tryEmit("ম্যানুয়াল লোকেশন সেভ হয়েছে ✓")
        }
    }

    fun setCurrentLocationAsGeofence(radiusMeters: Int) {
        val point = uiState.value.activeMapPoint
        if (point == null) {
            _snackbarMessage.tryEmit("জিও-ফেন্স সেট করতে আগে একটি লোকেশন যোগ করুন।")
            return
        }
        viewModelScope.launch {
            repository.setGeofenceCenter(point.latitude, point.longitude, radiusMeters, enabled = true)
            _snackbarMessage.tryEmit("জিও-ফেন্স চালু হয়েছে (${radiusMeters}মি) ✓")
        }
    }

    fun toggleGeofence(enabled: Boolean, radiusMeters: Int) {
        val device = uiState.value.device
        val lat = device.geofenceLat ?: uiState.value.activeMapPoint?.latitude
        val lng = device.geofenceLng ?: uiState.value.activeMapPoint?.longitude
        if (enabled && (lat == null || lng == null)) {
            _snackbarMessage.tryEmit("আগে একটি লোকেশন যোগ করে কেন্দ্র নির্ধারণ করুন।")
            return
        }
        viewModelScope.launch {
            repository.setGeofenceCenter(
                lat = lat ?: 0.0,
                lng = lng ?: 0.0,
                radiusMeters = radiusMeters,
                enabled = enabled
            )
            _snackbarMessage.tryEmit(if (enabled) "জিও-ফেন্স চালু ✓" else "জিও-ফেন্স বন্ধ")
        }
    }

    fun syncTraccar() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            when (val outcome = repository.syncFromTraccar()) {
                is SyncOutcome.Success -> {
                    _focusedLocationId.value = outcome.point.id
                    _snackbarMessage.tryEmit("${outcome.deviceName} থেকে লাইভ লোকেশন পাওয়া গেছে ✓")
                }
                is SyncOutcome.Failure -> {
                    _snackbarMessage.tryEmit(outcome.messageBn)
                }
            }
            _isSyncing.value = false
        }
    }

    fun logCommandAction(titleBn: String, commandText: String, actionType: String) {
        viewModelScope.launch {
            repository.logCommand(titleBn, commandText, actionType)
        }
    }

    fun deleteLocationPoint(id: Long) {
        viewModelScope.launch {
            repository.deleteLocation(id)
            if (_focusedLocationId.value == id) _focusedLocationId.value = null
            _snackbarMessage.tryEmit("লোকেশন মুছে ফেলা হয়েছে")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _focusedLocationId.value = null
            _snackbarMessage.tryEmit("সব হিস্টোরি মুছে ফেলা হয়েছে")
        }
    }

    fun clearCommandLogs() {
        viewModelScope.launch {
            repository.clearCommandLogs()
            _snackbarMessage.tryEmit("কমান্ড লগ পরিষ্কার হয়েছে")
        }
    }

    fun enablePinLock(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            _snackbarMessage.tryEmit("৪ সংখ্যার একটি PIN দিন।")
            return false
        }
        credentialsStore.setAppPin(pin)
        _isUnlocked.value = true
        _snackbarMessage.tryEmit("পার্সোনাল PIN লক চালু হয়েছে 🔒")
        return true
    }

    fun disablePinLock() {
        credentialsStore.clearAppPin()
        _isUnlocked.value = true
        _snackbarMessage.tryEmit("PIN লক বন্ধ করা হয়েছে")
    }

    fun tryUnlock(pin: String): Boolean {
        val ok = credentialsStore.verifyPin(pin)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun lockNow() {
        if (credentialsStore.isPinEnabled.value) _isUnlocked.value = false
    }
}
