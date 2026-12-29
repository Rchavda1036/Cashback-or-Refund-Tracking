package com.roniapps.paybacktracker.data.crypto

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed envelope encryption manager:
 * - A non-exportable AES-256-GCM Master Key (KEK) lives in AndroidKeyStore (StrongBox preferred).
 * - Two 256-bit Data Keys are generated via SecureRandom and stored wrapped by the KEK in noBackupFilesDir:
 *   1. SQLCipher DB passphrase (32 bytes)
 *   2. Fast in-process AES-256-GCM Field & Attachment DEK (32 bytes)
 *
 * This avoids Binder IPC per row when rendering 10,000+ entries while ensuring every key
 * at rest is bound to the device's hardware-backed Keystore.
 */
class KeystoreCryptoManager(context: Context) : FieldEncryptor {

    private val envelopeDir = File(context.noBackupFilesDir, ENVELOPE_DIR_NAME)
    private val dbKeyFile = File(envelopeDir, DB_KEY_FILE)
    private val fieldDekFile = File(envelopeDir, FIELD_DEK_FILE)
    private val lock = Any()
    private val secureRandom = SecureRandom()

    @Volatile
    private var cachedDbPassphrase: ByteArray? = null

    @Volatile
    private var cachedFieldDek: SecretKeySpec? = null

    fun getDatabasePassphrase(): ByteArray = synchronized(lock) {
        cachedDbPassphrase?.let { return it.copyOf() }
        val unwrapped = loadOrCreateWrappedKey(dbKeyFile)
        cachedDbPassphrase = unwrapped
        return unwrapped.copyOf()
    }

    private fun getFieldDek(): SecretKeySpec = synchronized(lock) {
        cachedFieldDek?.let { return it }
        val raw = loadOrCreateWrappedKey(fieldDekFile)
        val spec = SecretKeySpec(raw, "AES")
        Arrays.fill(raw, 0.toByte())
        cachedFieldDek = spec
        return spec
    }

    override fun encrypt(plainText: String?): String? {
        if (plainText.isNullOrEmpty()) return null
        val cipherBytes = encryptBytes(plainText.toByteArray(Charsets.UTF_8))
        return "$FIELD_PREFIX${Base64.encodeToString(cipherBytes, Base64.NO_WRAP)}"
    }

    override fun decrypt(cipherText: String?): String? {
        if (cipherText.isNullOrEmpty()) return null
        return runCatching {
            if (!cipherText.startsWith(FIELD_PREFIX)) return null
            val encoded = cipherText.removePrefix(FIELD_PREFIX)
            val blob = Base64.decode(encoded, Base64.NO_WRAP)
            String(decryptBytes(blob), Charsets.UTF_8)
        }.getOrNull()
    }

    fun encryptBytes(plainBytes: ByteArray): ByteArray {
        val iv = ByteArray(GCM_IV_LENGTH).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getFieldDek(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plainBytes)
        return ByteArray(1 + iv.size + encrypted.size).apply {
            this[0] = ENVELOPE_VERSION
            System.arraycopy(iv, 0, this, 1, iv.size)
            System.arraycopy(encrypted, 0, this, 1 + iv.size, encrypted.size)
        }
    }

    fun decryptBytes(blob: ByteArray): ByteArray {
        require(blob.size > 1 + GCM_IV_LENGTH + 16) { "Encrypted blob is truncated" }
        require(blob[0] == ENVELOPE_VERSION) { "Unsupported encrypted blob version" }
        val iv = blob.copyOfRange(1, 1 + GCM_IV_LENGTH)
        val cipherData = blob.copyOfRange(1 + GCM_IV_LENGTH, blob.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getFieldDek(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherData)
    }

    /**
     * Permanently removes Keystore master key, wrapped key files, and in-memory key material.
     * Call as part of GDPR/DPDP/CCPA "Right to Erase".
     */
    fun wipeAllKeys() = synchronized(lock) {
        cachedDbPassphrase?.let { Arrays.fill(it, 0.toByte()) }
        cachedDbPassphrase = null
        cachedFieldDek = null

        if (dbKeyFile.exists()) dbKeyFile.delete()
        if (fieldDekFile.exists()) fieldDekFile.delete()
        if (envelopeDir.exists()) envelopeDir.deleteRecursively()

        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(MASTER_KEY_ALIAS)) {
                keyStore.deleteEntry(MASTER_KEY_ALIAS)
            }
        }
    }

    private fun loadOrCreateWrappedKey(targetFile: File): ByteArray {
        if (!envelopeDir.exists()) envelopeDir.mkdirs()

        if (targetFile.exists()) {
            val wrapped = targetFile.readBytes()
            val masterKey = getOrCreateMasterKey()
            val version = wrapped[0]
            require(version == ENVELOPE_VERSION) { "Invalid envelope version" }
            val ivLen = wrapped[1].toInt() and 0xFF
            val iv = wrapped.copyOfRange(2, 2 + ivLen)
            val cipherData = wrapped.copyOfRange(2 + ivLen, wrapped.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            return cipher.doFinal(cipherData)
        }

        val rawKey = ByteArray(KEY_SIZE_BYTES).also { secureRandom.nextBytes(it) }
        val masterKey = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val iv = cipher.iv
        val cipherData = cipher.doFinal(rawKey)

        val output = ByteArray(2 + iv.size + cipherData.size).apply {
            this[0] = ENVELOPE_VERSION
            this[1] = iv.size.toByte()
            System.arraycopy(iv, 0, this, 2, iv.size)
            System.arraycopy(cipherData, 0, this, 2 + iv.size, cipherData.size)
        }
        targetFile.writeBytes(output)
        return rawKey
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getKey(MASTER_KEY_ALIAS, null)?.let { return it as SecretKey }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                return generateMasterKey(useStrongBox = true)
            } catch (_: StrongBoxUnavailableException) {
                // Fall back to TEE-backed AndroidKeyStore
            } catch (_: Exception) {
                // Some OEMs throw ProviderException when StrongBox is missing
            }
        }
        return generateMasterKey(useStrongBox = false)
    }

    private fun generateMasterKey(useStrongBox: Boolean): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && useStrongBox) {
            builder.setIsStrongBoxBacked(true)
        }

        generator.init(builder.build())
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "payback_master_kek_v1"
        private const val ENVELOPE_DIR_NAME = "keystore_envelope"
        private const val DB_KEY_FILE = "db_passphrase.bin"
        private const val FIELD_DEK_FILE = "field_dek.bin"
        private const val ENVELOPE_VERSION: Byte = 1
        private const val KEY_SIZE_BYTES = 32
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val FIELD_PREFIX = "v1:"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"

        // Backup file format constants (pure JVM compatible)
        private val BACKUP_MAGIC = "PBKENC01".toByteArray(Charsets.US_ASCII)
        private const val BACKUP_SALT_LENGTH = 16
        private const val BACKUP_PBKDF2_ITERATIONS = 150_000

        /**
         * Encrypts backup JSON bytes with AES-256-GCM using a key derived from the user password
         * via PBKDF2WithHmacSHA256 (150,000 iterations, random 16-byte salt, random 12-byte IV).
         */
        fun encryptBackupPayload(plainBytes: ByteArray, password: CharArray): ByteArray {
            val random = SecureRandom()
            val salt = ByteArray(BACKUP_SALT_LENGTH).also { random.nextBytes(it) }
            val iv = ByteArray(GCM_IV_LENGTH).also { random.nextBytes(it) }
            val keyBytes = deriveBackupKey(password, salt)
            return try {
                val keySpec = SecretKeySpec(keyBytes, "AES")
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.updateAAD(BACKUP_MAGIC)
                cipher.updateAAD(salt)
                val cipherBytes = cipher.doFinal(plainBytes)

                ByteArray(BACKUP_MAGIC.size + salt.size + iv.size + cipherBytes.size).apply {
                    var pos = 0
                    System.arraycopy(BACKUP_MAGIC, 0, this, pos, BACKUP_MAGIC.size)
                    pos += BACKUP_MAGIC.size
                    System.arraycopy(salt, 0, this, pos, salt.size)
                    pos += salt.size
                    System.arraycopy(iv, 0, this, pos, iv.size)
                    pos += iv.size
                    System.arraycopy(cipherBytes, 0, this, pos, cipherBytes.size)
                }
            } finally {
                Arrays.fill(keyBytes, 0.toByte())
            }
        }

        /**
         * Decrypts an encrypted .enc backup file created by [encryptBackupPayload].
         * Throws IllegalArgumentException on invalid format or AEADBadTagException on wrong password.
         */
        fun decryptBackupPayload(encryptedBytes: ByteArray, password: CharArray): ByteArray {
            val minSize = BACKUP_MAGIC.size + BACKUP_SALT_LENGTH + GCM_IV_LENGTH + 16
            require(encryptedBytes.size > minSize) { "Backup file is too small or corrupted." }
            val magic = encryptedBytes.copyOfRange(0, BACKUP_MAGIC.size)
            require(magic.contentEquals(BACKUP_MAGIC)) {
                "Invalid backup file format. Expected a PayBack Tracker .enc backup."
            }
            var pos = BACKUP_MAGIC.size
            val salt = encryptedBytes.copyOfRange(pos, pos + BACKUP_SALT_LENGTH)
            pos += BACKUP_SALT_LENGTH
            val iv = encryptedBytes.copyOfRange(pos, pos + GCM_IV_LENGTH)
            pos += GCM_IV_LENGTH
            val cipherBytes = encryptedBytes.copyOfRange(pos, encryptedBytes.size)

            val keyBytes = deriveBackupKey(password, salt)
            return try {
                val keySpec = SecretKeySpec(keyBytes, "AES")
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.updateAAD(BACKUP_MAGIC)
                cipher.updateAAD(salt)
                cipher.doFinal(cipherBytes)
            } finally {
                Arrays.fill(keyBytes, 0.toByte())
            }
        }

        private fun deriveBackupKey(password: CharArray, salt: ByteArray): ByteArray {
            val spec = PBEKeySpec(password, salt, BACKUP_PBKDF2_ITERATIONS, 256)
            return try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        }
    }
}
