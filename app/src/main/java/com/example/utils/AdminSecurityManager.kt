package com.example.utils

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

class AdminSecurityManager {

    companion object {
        // SHA-256 of the required admin password, avoiding literal exposure in UI/logs
        private const val ADMIN_PASS_SHA256 =
            "9d8d4fa15cef79fa1909118bca02e02c37398de67e96f79022883b8de81735a8"
        private const val SESSION_TIMEOUT_MS = 5 * 60 * 1000L // 5 minutes inactivity lock
    }

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private var lastInteractionMillis: Long = 0L

    fun verifyPassword(input: String): Boolean {
        val digest = sha256(input)
        val matched = constantTimeEquals(digest, ADMIN_PASS_SHA256)
        if (matched) {
            _isUnlocked.value = true
            lastInteractionMillis = System.currentTimeMillis()
        }
        return matched
    }

    fun recordActivity() {
        if (_isUnlocked.value) {
            val now = System.currentTimeMillis()
            if (now - lastInteractionMillis > SESSION_TIMEOUT_MS) {
                lock()
            } else {
                lastInteractionMillis = now
            }
        }
    }

    fun checkSessionValid(): Boolean {
        if (!_isUnlocked.value) return false
        val expired = (System.currentTimeMillis() - lastInteractionMillis) > SESSION_TIMEOUT_MS
        if (expired) {
            lock()
            return false
        }
        return true
    }

    fun lock() {
        _isUnlocked.value = false
        lastInteractionMillis = 0L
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
