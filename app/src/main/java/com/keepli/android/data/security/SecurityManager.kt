package com.keepli.android.data.security

import android.content.Context
import android.content.SharedPreferences
import com.keepli.android.domain.repository.CategoryRepository
import com.keepli.android.domain.repository.KvRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val kvRepository: KvRepository,
    private val categoryRepository: CategoryRepository
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("keepli_security_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_MPIN_HASH = "key_mpin_hash"
        private const val KEY_MPIN_SALT = "key_mpin_salt"
        private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
        private const val KEY_FAILED_ATTEMPTS = "key_failed_attempts"
        const val MAX_ALLOWED_ATTEMPTS = 3
    }

    fun isMpinSet(): Boolean {
        return prefs.getString(KEY_MPIN_HASH, null) != null
    }

    fun isBiometricEnabled(): Boolean {
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun getFailedAttempts(): Int {
        return prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
    }

    fun getRemainingAttempts(): Int {
        val current = getFailedAttempts()
        return (MAX_ALLOWED_ATTEMPTS - current).coerceAtLeast(0)
    }

    fun setupMpin(pin: String, enableBiometric: Boolean) {
        val salt = generateSalt()
        val hash = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_MPIN_HASH, hash)
            .putString(KEY_MPIN_SALT, salt)
            .putBoolean(KEY_BIOMETRIC_ENABLED, enableBiometric)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .apply()
    }

    fun changeMpin(currentPin: String, newPin: String): Boolean {
        val storedHash = prefs.getString(KEY_MPIN_HASH, null) ?: return false
        val storedSalt = prefs.getString(KEY_MPIN_SALT, null) ?: return false

        val currentInputHash = hashPin(currentPin, storedSalt)
        if (currentInputHash != storedHash) {
            return false
        }

        val newSalt = generateSalt()
        val newHash = hashPin(newPin, newSalt)
        prefs.edit()
            .putString(KEY_MPIN_HASH, newHash)
            .putString(KEY_MPIN_SALT, newSalt)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .apply()
        return true
    }

    suspend fun verifyMpin(pin: String): VerifyResult {
        val storedHash = prefs.getString(KEY_MPIN_HASH, null)
        val storedSalt = prefs.getString(KEY_MPIN_SALT, null)

        if (storedHash == null || storedSalt == null) {
            return VerifyResult.NoMpinSet
        }

        val inputHash = hashPin(pin, storedSalt)
        if (inputHash == storedHash) {
            resetFailedAttempts()
            return VerifyResult.Success
        } else {
            val failedCount = getFailedAttempts() + 1
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, failedCount).apply()

            if (failedCount >= MAX_ALLOWED_ATTEMPTS) {
                wipeAllVaultData()
                return VerifyResult.WipedDueToMaxFailures
            } else {
                val remaining = MAX_ALLOWED_ATTEMPTS - failedCount
                return VerifyResult.IncorrectPin(remainingAttempts = remaining)
            }
        }
    }

    fun onBiometricAuthSuccess() {
        resetFailedAttempts()
    }

    fun resetFailedAttempts() {
        prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).apply()
    }

    suspend fun wipeAllVaultData() {
        kvRepository.deleteAllItems()
        categoryRepository.resetDefaultCategories()
        prefs.edit().clear().apply()
    }

    private fun generateSalt(): String {
        val randomBytes = ByteArray(16)
        java.security.SecureRandom().nextBytes(randomBytes)
        return randomBytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPin(pin: String, salt: String): String {
        val bytes = "$salt:$pin".toByteArray(Charsets.UTF_8)
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    sealed interface VerifyResult {
        data object Success : VerifyResult
        data class IncorrectPin(val remainingAttempts: Int) : VerifyResult
        data object WipedDueToMaxFailures : VerifyResult
        data object NoMpinSet : VerifyResult
    }
}
