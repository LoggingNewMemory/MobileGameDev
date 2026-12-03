package amba.dojo.pulse

import android.content.Context
import android.content.ContextWrapper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Helper for Android BiometricPrompt authentication and Keystore-encrypted
 * credential storage for fingerprint/biometric login.
 */
object BiometricAuthHelper {

    private const val PREFS_NAME = "dojo_biometric_prefs"
    private const val KEY_ENABLED = "biometric_enabled"
    private const val KEY_EMAIL = "biometric_email"
    private const val KEY_ENC_PASSWORD = "biometric_enc_password"
    private const val KEY_ENC_IV = "biometric_enc_iv"

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "DojoPulseBiometricKey"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private const val AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isBiometricEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_ENABLED, enabled)
                if (!enabled) {
                    remove(KEY_EMAIL)
                    remove(KEY_ENC_PASSWORD)
                    remove(KEY_ENC_IV)
                }
            }
    }

    fun hasSavedCredentials(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return isBiometricEnabled(context) &&
            !prefs.getString(KEY_EMAIL, null).isNullOrBlank() &&
            !prefs.getString(KEY_ENC_PASSWORD, null).isNullOrBlank() &&
            !prefs.getString(KEY_ENC_IV, null).isNullOrBlank()
    }

    fun savedEmail(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_EMAIL, null)
    }

    fun saveEncryptedCredentials(context: Context, email: String, password: String) {
        try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv

            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit {
                    putBoolean(KEY_ENABLED, true)
                    putString(KEY_EMAIL, email)
                    putString(KEY_ENC_PASSWORD, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    putString(KEY_ENC_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                }
        } catch (_: Exception) {
            // If Keystore fails on an unusual device, do not store plaintext
        }
    }

    fun getDecryptedCredentials(context: Context): Pair<String, String>? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val encPass = prefs.getString(KEY_ENC_PASSWORD, null) ?: return null
        val encIv = prefs.getString(KEY_ENC_IV, null) ?: return null

        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val ivBytes = Base64.decode(encIv, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(encPass, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, ivBytes))
            val plainPassword = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            email to plainPassword
        } catch (_: Exception) {
            null
        }
    }

    fun authenticate(
        context: Context,
        title: String = "Biometric Authentication",
        subtitle: String = "Verify your fingerprint to continue",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = findFragmentActivity(context)
        if (activity == null) {
            onError("Unable to launch biometric prompt from this screen.")
            return
        }
        if (!isBiometricAvailable(activity)) {
            onError("Biometric authentication is not available or not enrolled on this device.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Fingerprint not recognized. Try again.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .setNegativeButtonText("Cancel")
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun findFragmentActivity(context: Context): FragmentActivity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is FragmentActivity) return current
            current = current.baseContext
        }
        return null
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
