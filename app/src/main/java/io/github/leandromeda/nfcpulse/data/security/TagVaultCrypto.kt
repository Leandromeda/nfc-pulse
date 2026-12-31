package io.github.leandromeda.nfcpulse.data.security

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based AES-256-GCM encryption for storing confidential notes on any NFC tag.
 * Wire format: NFCPULSE-AES256:v1:<base64(16B salt + 12B IV + ciphertext+16B GCM tag)>
 */
object TagVaultCrypto {

    private const val PREFIX = "NFCPULSE-AES256:v1:"
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val ITERATIONS = 60_000

    fun isEncryptedPayload(text: String): Boolean = text.trim().startsWith(PREFIX)

    fun encrypt(plaintext: String, password: String): String {
        require(plaintext.isNotEmpty()) { "O texto secreto não pode estar vazio." }
        require(password.length >= 4) { "A senha deve ter pelo menos 4 caracteres." }

        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))

        val combined = ByteArray(salt.size + iv.size + ciphertext.size)
        System.arraycopy(salt, 0, combined, 0, salt.size)
        System.arraycopy(iv, 0, combined, salt.size, iv.size)
        System.arraycopy(ciphertext, 0, combined, salt.size + iv.size, ciphertext.size)

        return PREFIX + Base64.getEncoder().encodeToString(combined)
    }

    fun decrypt(encoded: String, password: String): Result<String> {
        val trimmed = encoded.trim()
        if (!trimmed.startsWith(PREFIX)) {
            return Result.failure(IllegalArgumentException("Formato de nota criptografada inválido."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Informe a senha para descriptografar."))
        }
        return runCatching {
            val raw = Base64.getDecoder().decode(trimmed.removePrefix(PREFIX))
            if (raw.size <= SALT_BYTES + IV_BYTES + 16) {
                error("Dados criptografados corrompidos ou incompletos.")
            }
            val salt = raw.copyOfRange(0, SALT_BYTES)
            val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
            val ciphertext = raw.copyOfRange(SALT_BYTES + IV_BYTES, raw.size)

            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            String(plainBytes, StandardCharsets.UTF_8)
        }.recoverCatching {
            throw IllegalArgumentException("Senha incorreta ou dados corrompidos.")
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }
}
