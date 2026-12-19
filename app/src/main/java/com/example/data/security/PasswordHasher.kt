package com.example.data.security

import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted PBKDF2 password hashing with constant-time verification.
 * Uses PBKDF2WithHmacSHA256 on Android 8.0+ (API 26+) and falls back to
 * PBKDF2WithHmacSHA1 on Android 7.0–7.1 (API 24–25) so minSdk 24 devices never crash.
 */
object PasswordHasher {
    private const val ALG_SHA256 = "PBKDF2WithHmacSHA256"
    private const val ALG_SHA1 = "PBKDF2WithHmacSHA1"
    private const val ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private val random = SecureRandom()

    private fun preferredAlgorithm(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ALG_SHA256 else ALG_SHA1
    }

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val alg = preferredAlgorithm()
        val (usedAlg, derived) = try {
            alg to derive(alg, password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        } catch (_: NoSuchAlgorithmException) {
            ALG_SHA1 to derive(ALG_SHA1, password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        }
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        derived.fill(0)
        return "$usedAlg:$ITERATIONS:$saltB64:$hashB64"
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        val alg: String
        val iterStr: String
        val saltStr: String
        val hashStr: String
        when (parts.size) {
            4 -> {
                alg = parts[0]
                if (alg != ALG_SHA256 && alg != ALG_SHA1) return false
                iterStr = parts[1]
                saltStr = parts[2]
                hashStr = parts[3]
            }
            3 -> {
                // Backward compatibility with previously stored SHA-256 hashes
                alg = ALG_SHA256
                iterStr = parts[0]
                saltStr = parts[1]
                hashStr = parts[2]
            }
            else -> return false
        }

        val iterations = iterStr.toIntOrNull() ?: return false
        if (iterations < 10_000) return false
        val salt = runCatching { Base64.decode(saltStr, Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(hashStr, Base64.NO_WRAP) }.getOrNull() ?: return false

        val actual = try {
            derive(alg, password.toCharArray(), salt, iterations, expected.size * 8)
        } catch (_: NoSuchAlgorithmException) {
            return false
        }
        val matches = MessageDigest.isEqual(actual, expected)
        actual.fill(0)
        return matches
    }

    fun generateOpaqueToken(byteLength: Int = 32): String {
        val bytes = ByteArray(byteLength)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun generateReferralCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder("TAKA")
        repeat(6) {
            sb.append(alphabet[random.nextInt(alphabet.length)])
        }
        return sb.toString()
    }

    private fun derive(
        algorithm: String,
        password: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyBits: Int
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
