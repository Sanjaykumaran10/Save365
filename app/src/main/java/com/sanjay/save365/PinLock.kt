package com.sanjay.save365

import android.content.Context
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class PinLock(context: Context) {
    private val prefs = context.getSharedPreferences("app-lock", Context.MODE_PRIVATE)
    val configured get() = prefs.contains("verifier")
    var useBiometrics: Boolean
        get() = prefs.getBoolean("biometrics", false)
        set(value) { check(prefs.edit().putBoolean("biometrics", value).commit()) }
    fun waitSeconds(): Long = ((prefs.getLong("blockedUntil", 0) - System.currentTimeMillis() + 999) / 1000).coerceAtLeast(0)
    private fun digest(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 210000, 256)
        val derived = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
        return try {
            Mac.getInstance("HmacSHA256").run {
                init(DeviceKeys.key("save365-pin-v1", KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KeyProperties.PURPOSE_SIGN))
                doFinal(derived)
            }
        } finally { derived.fill(0) }
    }
    private fun encode(a: ByteArray) = Base64.encodeToString(a, Base64.NO_WRAP)
    private fun decode(s: String) = Base64.decode(s, Base64.NO_WRAP)
    fun setPin(pin: String) {
        require(pin.length == 6 && pin.all { it in '0'..'9' })
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        check(prefs.edit().putString("salt", encode(salt)).putString("verifier", encode(digest(pin, salt)))
            .putInt("failures", 0).putLong("blockedUntil", 0).commit())
    }
    fun verify(pin: String): Boolean {
        if (!configured || waitSeconds() > 0) return false
        val salt = decode(prefs.getString("salt", "")!!)
        val ok = MessageDigest.isEqual(digest(pin, salt), decode(prefs.getString("verifier", "")!!))
        if (ok) clearFailures()
        else {
            val failures = prefs.getInt("failures", 0) + 1
            val edit = prefs.edit().putInt("failures", failures)
            if (failures >= 5) edit.putLong("blockedUntil", System.currentTimeMillis() + 30000).putInt("failures", 0)
            check(edit.commit())
        }
        return ok
    }
    fun clearFailures() { check(prefs.edit().putInt("failures", 0).putLong("blockedUntil", 0).commit()) }
}
