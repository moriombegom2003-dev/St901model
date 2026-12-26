package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

class CredentialsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isPinEnabled = MutableStateFlow(prefs.getString(KEY_PIN_HASH, null) != null)
    val isPinEnabled: StateFlow<Boolean> = _isPinEnabled.asStateFlow()

    private val _trackingMode = MutableStateFlow(
        runCatching {
            TrackingMode.valueOf(prefs.getString(KEY_TRACKING_MODE, TrackingMode.BOTH.name) ?: TrackingMode.BOTH.name)
        }.getOrDefault(TrackingMode.BOTH)
    )
    val trackingMode: StateFlow<TrackingMode> = _trackingMode.asStateFlow()

    private val _completedSteps = MutableStateFlow(
        prefs.getStringSet(KEY_COMPLETED_STEPS, emptySet())?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
    )
    val completedSteps: StateFlow<Set<Int>> = _completedSteps.asStateFlow()

    fun getTraccarPassword(): String = prefs.getString(KEY_TRACCAR_PASSWORD, "").orEmpty()

    fun setTraccarPassword(password: String) {
        prefs.edit().putString(KEY_TRACCAR_PASSWORD, password).apply()
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _isDarkMode.value = enabled
    }

    fun setTrackingMode(mode: TrackingMode) {
        prefs.edit().putString(KEY_TRACKING_MODE, mode.name).apply()
        _trackingMode.value = mode
    }

    fun setStepCompleted(step: Int, completed: Boolean) {
        val next = _completedSteps.value.toMutableSet().apply {
            if (completed) add(step) else remove(step)
        }
        prefs.edit().putStringSet(KEY_COMPLETED_STEPS, next.map { it.toString() }.toSet()).apply()
        _completedSteps.value = next
    }

    fun setAppPin(pin: String) {
        val hash = sha256(pin)
        prefs.edit().putString(KEY_PIN_HASH, hash).apply()
        _isPinEnabled.value = true
    }

    fun clearAppPin() {
        prefs.edit().remove(KEY_PIN_HASH).apply()
        _isPinEnabled.value = false
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN_HASH, null) ?: return true
        return saved == sha256(pin)
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("st901:$value".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val PREFS_NAME = "st901_private_prefs"
        private const val KEY_TRACCAR_PASSWORD = "traccar_password"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_TRACKING_MODE = "tracking_mode"
        private const val KEY_COMPLETED_STEPS = "completed_steps"
    }
}
