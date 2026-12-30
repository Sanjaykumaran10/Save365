package com.sanjay.save365

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable format: authenticated version header, random salt, random GCM nonce, ciphertext + tag.
 * No device key, app PIN, or biometric setting is exported.
 */
object PortableBackup {
    private val magic = "S365BK01".toByteArray(Charsets.US_ASCII)
    private const val saltSize = 16
    private const val nonceSize = 12
    const val MAX_BYTES = 12 * 1024 * 1024
    private const val iterations = 310_000
    private val random = SecureRandom()

    private fun key(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 8 && password.size <= 128) { "Use an 8–128 character password." }
        require(plain.size <= MAX_BYTES - 64)
        val salt = ByteArray(saltSize).also(random::nextBytes)
        val nonce = ByteArray(nonceSize).also(random::nextBytes)
        val header = magic + salt + nonce
        val key = key(password, salt)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                updateAAD(header)
            }
            header + cipher.doFinal(plain)
        } finally { key.fill(0) }
    }

    fun decrypt(bytes: ByteArray, password: CharArray): ByteArray {
        val prefix = magic.size + saltSize + nonceSize
        require(bytes.size in (prefix + 16)..MAX_BYTES) { "Invalid backup size." }
        require(bytes.copyOfRange(0, magic.size).contentEquals(magic)) { "Unrecognized backup version." }
        require(password.size in 8..128)
        val salt = bytes.copyOfRange(magic.size, magic.size + saltSize)
        val nonce = bytes.copyOfRange(magic.size + saltSize, prefix)
        val key = key(password,salt)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(key,"AES"),GCMParameterSpec(128,nonce))
                updateAAD(bytes.copyOfRange(0,prefix))
            }
            cipher.doFinal(bytes,prefix,bytes.size-prefix)
        } finally { key.fill(0) }
    }
}
