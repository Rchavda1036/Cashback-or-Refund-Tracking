package com.roniapps.paybacktracker.data.storage

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.roniapps.paybacktracker.data.crypto.KeystoreCryptoManager
import com.roniapps.paybacktracker.domain.repository.AttachmentStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Encrypts user-selected receipt images / PDFs with AES-256-GCM inside app-private storage.
 * Raw files are never stored unencrypted on disk.
 */
class EncryptedAttachmentStorage(
    private val context: Context,
    private val cryptoManager: KeystoreCryptoManager
) : AttachmentStorage {

    private val proofsDir = File(context.filesDir, PROOFS_DIR)
    private val previewCacheDir = File(context.cacheDir, PREVIEW_DIR)

    override suspend fun saveEncryptedAttachment(rawBytes: ByteArray, extension: String): String =
        withContext(Dispatchers.IO) {
            require(rawBytes.size <= MAX_ATTACHMENT_BYTES) {
                "Attachment is too large. Please select a file under 10 MB."
            }
            if (!proofsDir.exists()) proofsDir.mkdirs()
            val safeExt = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "bin" }
            val fileName = "${UUID.randomUUID()}.$safeExt.encbin"
            val target = File(proofsDir, fileName)
            val encrypted = cryptoManager.encryptBytes(rawBytes)
            target.writeBytes(encrypted)
            fileName
        }

    suspend fun importFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: when {
            mime.contains("pdf") -> "pdf"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes()
        } ?: error("Unable to read the selected file.")
        saveEncryptedAttachment(bytes, ext)
    }

    override suspend fun readDecryptedAttachment(storedPath: String): ByteArray? =
        withContext(Dispatchers.IO) {
            val file = resolveSafeProofFile(storedPath) ?: return@withContext null
            if (!file.exists()) return@withContext null
            runCatching { cryptoManager.decryptBytes(file.readBytes()) }.getOrNull()
        }

    /**
     * Writes a temporary decrypted copy solely inside cacheDir/proof_preview/ for viewing PDFs
     * via FileProvider. Old previews are cleared beforehand.
     */
    suspend fun createTempPreviewFile(storedPath: String): Pair<File, String>? =
        withContext(Dispatchers.IO) {
            clearTempPreviews()
            val bytes = readDecryptedAttachment(storedPath) ?: return@withContext null
            if (!previewCacheDir.exists()) previewCacheDir.mkdirs()
            val originalExt = extractExtension(storedPath)
            val outFile = File(previewCacheDir, "proof_preview.$originalExt")
            outFile.writeBytes(bytes)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(originalExt)
                ?: if (originalExt == "pdf") "application/pdf" else "image/*"
            outFile to mime
        }

    fun isImageAttachment(storedPath: String?): Boolean {
        if (storedPath.isNullOrBlank()) return false
        val ext = extractExtension(storedPath)
        return ext in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")
    }

    fun extractExtension(storedPath: String): String {
        val stripped = storedPath.removeSuffix(".encbin")
        return stripped.substringAfterLast('.', missingDelimiterValue = "bin").lowercase()
    }

    override suspend fun deleteAttachment(storedPath: String?) = withContext(Dispatchers.IO) {
        if (storedPath.isNullOrBlank()) return@withContext
        val file = resolveSafeProofFile(storedPath)
        if (file != null && file.exists()) file.delete()
    }

    override suspend fun deleteAllAttachments() = withContext(Dispatchers.IO) {
        if (proofsDir.exists()) proofsDir.deleteRecursively()
        clearTempPreviews()
    }

    fun clearTempPreviews() {
        if (previewCacheDir.exists()) previewCacheDir.deleteRecursively()
    }

    private fun resolveSafeProofFile(storedPath: String): File? {
        val name = File(storedPath).name
        if (name.isBlank() || name != storedPath) return null
        return File(proofsDir, name)
    }

    companion object {
        private const val PROOFS_DIR = "proofs"
        private const val PREVIEW_DIR = "proof_preview"
        private const val MAX_ATTACHMENT_BYTES = 10 * 1024 * 1024 // 10 MB
    }
}
