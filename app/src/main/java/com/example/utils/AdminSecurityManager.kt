package com.example.utils

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

class AdminSecurityManager(
    private val sessionPrefs: SharedPreferences? = null,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {

    companion object {
        // SHA-256 of the required admin password, avoiding literal exposure in UI/logs
        private const val ADMIN_PASS_SHA256 =
            "9d8d4fa15cef79fa1909118bca02e02c37398de67e96f79022883b8de81735a8"
        private const val SESSION_TIMEOUT_MS = 5 * 60 * 1000L // 5 minutes inactivity lock

        private const val KEY_UNLOCKED = "admin_session_unlocked"
        private const val KEY_LAST_INTERACTION = "admin_session_last_interaction"
        private const val KEY_EXTERNAL_FLOW = "admin_external_flow"
    }

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private var lastInteractionMillis: Long = 0L
    private var externalFlowActive: Boolean = false

    init {
        restorePersistedSessionIfExternalPickerInFlight()
    }

    /**
     * Cold app start must start locked so protected operations always require a password.
     * Persisted unlock is restored ONLY if OS process death occurred mid-external-picker
     * (Gallery / Camera / File Picker) within the active session timeout.
     */
    private fun restorePersistedSessionIfExternalPickerInFlight() {
        val prefs = sessionPrefs ?: return
        val wasUnlocked = prefs.getBoolean(KEY_UNLOCKED, false)
        val savedAt = prefs.getLong(KEY_LAST_INTERACTION, 0L)
        val wasExternalFlow = prefs.getBoolean(KEY_EXTERNAL_FLOW, false)
        val now = clock()
        if (wasUnlocked && wasExternalFlow && savedAt > 0L && (now - savedAt) <= SESSION_TIMEOUT_MS) {
            _isUnlocked.value = true
            lastInteractionMillis = now
            externalFlowActive = true
            persistSession()
        } else {
            clearPersistedSession()
        }
    }

    private fun persistSession() {
        sessionPrefs?.edit()
            ?.putBoolean(KEY_UNLOCKED, _isUnlocked.value)
            ?.putLong(KEY_LAST_INTERACTION, lastInteractionMillis)
            ?.putBoolean(KEY_EXTERNAL_FLOW, externalFlowActive)
            ?.apply()
    }

    private fun clearPersistedSession() {
        sessionPrefs?.edit()
            ?.remove(KEY_UNLOCKED)
            ?.remove(KEY_LAST_INTERACTION)
            ?.remove(KEY_EXTERNAL_FLOW)
            ?.apply()
    }

    fun verifyPassword(input: String): Boolean {
        val digest = sha256(input)
        val matched = constantTimeEquals(digest, ADMIN_PASS_SHA256)
        if (matched) {
            _isUnlocked.value = true
            lastInteractionMillis = clock()
            externalFlowActive = false
            persistSession()
        }
        return matched
    }

    /**
     * Called when restoring an already-verified edit session from AndroidX SavedStateHandle
     * across Activity recreation (e.g. rotation or "Don't keep activities" during Gallery).
     */
    fun restoreFromSavedState(authorized: Boolean) {
        if (authorized && !_isUnlocked.value) {
            _isUnlocked.value = true
            lastInteractionMillis = clock()
            persistSession()
        }
    }

    fun beginExternalFlow() {
        if (_isUnlocked.value) {
            externalFlowActive = true
            lastInteractionMillis = clock()
            persistSession()
        }
    }

    fun endExternalFlow() {
        externalFlowActive = false
        if (_isUnlocked.value) {
            lastInteractionMillis = clock()
            persistSession()
        } else {
            sessionPrefs?.edit()?.putBoolean(KEY_EXTERNAL_FLOW, false)?.apply()
        }
    }

    fun isExternalFlowActive(): Boolean = externalFlowActive

    fun recordActivity() {
        if (_isUnlocked.value) {
            val now = clock()
            if (!externalFlowActive && (now - lastInteractionMillis > SESSION_TIMEOUT_MS)) {
                lock()
            } else {
                lastInteractionMillis = now
                persistSession()
            }
        }
    }

    fun checkSessionValid(): Boolean {
        if (!_isUnlocked.value) return false
        if (externalFlowActive) {
            lastInteractionMillis = clock()
            persistSession()
            return true
        }
        val expired = (clock() - lastInteractionMillis) > SESSION_TIMEOUT_MS
        if (expired) {
            lock()
            return false
        }
        return true
    }

    fun lock() {
        _isUnlocked.value = false
        lastInteractionMillis = 0L
        externalFlowActive = false
        clearPersistedSession()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].code xor b[i].code)
        }
        return result == 0
    }
}
