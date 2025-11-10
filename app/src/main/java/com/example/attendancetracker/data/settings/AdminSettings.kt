package com.example.attendancetracker.data.settings

import android.content.Context
import android.content.Context.MODE_PRIVATE
import java.security.MessageDigest

class AdminSettings(private val context: Context) {

    private val prefs by lazy { context.getSharedPreferences("admin_settings", MODE_PRIVATE) }

    fun isAdminPasswordSet(): Boolean {
        val v = prefs.getString(KEY_ADMIN_PASSWORD_HASH, null)
        return !v.isNullOrEmpty()
    }

    fun setAdminPassword(raw: String) {
        prefs.edit().putString(KEY_ADMIN_PASSWORD_HASH, sha256(raw)).apply()
    }

    fun verifyAdminPassword(raw: String): Boolean {
        val expected = prefs.getString(KEY_ADMIN_PASSWORD_HASH, null) ?: return false
        return expected == sha256(raw)
    }

    fun isCameraEnabled(): Boolean {
        return prefs.getBoolean(KEY_CAMERA_ENABLED, true)
    }

    fun setCameraEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CAMERA_ENABLED, enabled).apply()
    }

    fun getActiveSessionId(): Long? {
        val v = prefs.getLong(KEY_ACTIVE_SESSION_ID, -1L)
        return if (v <= 0L) null else v
    }

    fun setActiveSessionId(sessionId: Long?) {
        prefs.edit().putLong(KEY_ACTIVE_SESSION_ID, sessionId ?: -1L).apply()
    }

    fun clearActiveSession() = setActiveSessionId(null)

    private fun sha256(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(input.toByteArray())
        return bytes.joinToString(separator = "") { b -> "%02x".format(b) }
    }

    companion object Keys {
        private const val KEY_ADMIN_PASSWORD_HASH = "admin_password_hash"
        private const val KEY_CAMERA_ENABLED = "camera_enabled"
        private const val KEY_ACTIVE_SESSION_ID = "active_session_id"
    }
}
