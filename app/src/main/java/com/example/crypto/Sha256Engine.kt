package com.example.crypto

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Pure local SHA-256 cryptographic hashing and validation engine.
 *
 * All operations execute strictly on-device without storing file contents
 * or transmitting data over the network.
 */
object Sha256Engine {
  const val MAX_FILE_SIZE_BYTES: Long = 100L * 1024L * 1024L // 100 MB
  private const val BUFFER_SIZE_BYTES = 64 * 1024
  private val HEX_CHARS = "0123456789abcdef".toCharArray()
  private val HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
  private val HEX_CHAR_ONLY_REGEX = Regex("^[0-9a-fA-F]+$")

  data class FileMetadata(
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val lastModifiedMillis: Long?,
  )

  data class HashResult(
    val metadata: FileMetadata,
    val sha256Hex: String,
    val elapsedMillis: Long,
  )

  sealed interface HexValidationResult {
    data class Valid(val normalizedHex: String) : HexValidationResult

    data class Invalid(val message: String) : HexValidationResult
  }

  class FileTooLargeException(val actualBytes: Long) :
    IOException(
      "File exceeds the 100 MB safety limit (${formatBytes(actualBytes)}). " +
        "Choose a smaller file to hash locally."
    )

  class UnsupportedCryptoException(cause: Throwable? = null) :
    Exception(
      "This device environment does not support SHA-256 cryptographic hashing.",
      cause,
    )

  /** Checks whether SHA-256 is available in the device's JCA security providers. */
  fun isSha256Supported(): Boolean =
    try {
      MessageDigest.getInstance("SHA-256")
      true
    } catch (_: NoSuchAlgorithmException) {
      false
    }

  /**
   * Validates user-entered SHA-256 text:
   * must be non-empty and contain exactly 64 hexadecimal characters (0-9, a-f).
   */
  fun validateHexInput(rawInput: String): HexValidationResult {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return HexValidationResult.Invalid(
        "Enter or paste a 64-character SHA-256 hexadecimal hash to verify."
      )
    }
    if (!HEX_CHAR_ONLY_REGEX.matches(trimmed)) {
      return HexValidationResult.Invalid(
        "Invalid characters detected. SHA-256 hashes may only contain hexadecimal digits (0–9, a–f)."
      )
    }
    if (!HEX_REGEX.matches(trimmed)) {
      return HexValidationResult.Invalid(
        "SHA-256 hash must be exactly 64 hexadecimal characters (currently ${trimmed.length})."
      )
    }
    return HexValidationResult.Valid(trimmed.lowercase(Locale.US))
  }

  fun isValidSha256Hex(rawInput: String): Boolean =
    validateHexInput(rawInput) is HexValidationResult.Valid

  /** Converts a 32-byte SHA-256 digest into a 64-character lowercase hexadecimal string. */
  fun bytesToLowerHex(bytes: ByteArray): String {
    val chars = CharArray(bytes.size * 2)
    for (i in bytes.indices) {
      val v = bytes[i].toInt() and 0xFF
      chars[i * 2] = HEX_CHARS[v ushr 4]
      chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
    }
    return String(chars)
  }

  /**
   * Computes the SHA-256 hash of an [InputStream] using actual stream bytes.
   * Returns a pair of (64-char lowercase hex hash, total bytes read).
   */
  suspend fun hashStream(
    inputStream: InputStream,
    expectedSizeBytes: Long? = null,
    onProgress: (Float) -> Unit = {},
  ): Pair<String, Long> {
    if (expectedSizeBytes != null && expectedSizeBytes > MAX_FILE_SIZE_BYTES) {
      throw FileTooLargeException(expectedSizeBytes)
    }

    val digest =
      try {
        MessageDigest.getInstance("SHA-256")
      } catch (e: NoSuchAlgorithmException) {
        throw UnsupportedCryptoException(e)
      }

    val buffer = ByteArray(BUFFER_SIZE_BYTES)
    var totalRead = 0L
    var lastReportedPercent = -1

    while (true) {
      coroutineContext.ensureActive()
      val read = inputStream.read(buffer)
      if (read == -1) break
      if (read > 0) {
        totalRead += read
        if (totalRead > MAX_FILE_SIZE_BYTES) {
          throw FileTooLargeException(totalRead)
        }
        digest.update(buffer, 0, read)
        if (expectedSizeBytes != null && expectedSizeBytes > 0L) {
          val fraction = (totalRead.toFloat() / expectedSizeBytes.toFloat()).coerceIn(0f, 1f)
          val pct = (fraction * 100f).toInt()
          if (pct != lastReportedPercent) {
            lastReportedPercent = pct
            onProgress(fraction)
          }
        }
      }
    }

    onProgress(1f)
    return bytesToLowerHex(digest.digest()) to totalRead
  }

  /**
   * Queries file metadata and computes the real SHA-256 hash from the document [Uri]
   * via [android.content.ContentResolver] without copying or persisting file contents.
   */
  suspend fun hashUri(
    context: Context,
    uri: Uri,
    onProgress: (Float) -> Unit = {},
  ): HashResult =
    withContext(Dispatchers.IO) {
      val startNanos = System.nanoTime()
      val metadata = queryMetadata(context, uri)

      if (metadata.sizeBytes > MAX_FILE_SIZE_BYTES) {
        throw FileTooLargeException(metadata.sizeBytes)
      }

      val expectedSize = metadata.sizeBytes.takeIf { it >= 0L }
      val stream =
        try {
          context.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open the selected file for reading.")
        } catch (se: SecurityException) {
          throw IOException(
            "Access to this file was denied or expired. Please select the file again.",
            se,
          )
        }

      val (hashHex, actualReadBytes) =
        stream.use { input ->
          hashStream(
            inputStream = input,
            expectedSizeBytes = expectedSize,
            onProgress = onProgress,
          )
        }

      val finalMetadata =
        if (metadata.sizeBytes < 0L) metadata.copy(sizeBytes = actualReadBytes) else metadata
      val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)

      HashResult(
        metadata = finalMetadata,
        sha256Hex = hashHex,
        elapsedMillis = elapsedMs,
      )
    }

  private fun queryMetadata(context: Context, uri: Uri): FileMetadata {
    val resolver = context.contentResolver
    var displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "Selected File"
    var sizeBytes = -1L
    var lastModified: Long? = null

    try {
      resolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (nameIdx != -1) {
            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
          }
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
            sizeBytes = cursor.getLong(sizeIdx)
          }
          val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
          if (modIdx != -1 && !cursor.isNull(modIdx)) {
            val rawMod = cursor.getLong(modIdx)
            if (rawMod > 0L) lastModified = rawMod
          }
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Fallback gracefully if a provider omits metadata columns
    }

    val mimeType =
      try {
        resolver.getType(uri)?.ifBlank { null } ?: inferTypeFromName(displayName)
      } catch (_: Exception) {
        inferTypeFromName(displayName)
      }

    return FileMetadata(
      name = displayName,
      sizeBytes = sizeBytes,
      mimeType = mimeType,
      lastModifiedMillis = lastModified,
    )
  }

  private fun inferTypeFromName(fileName: String): String {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
    return if (ext.isNotEmpty() && ext.length <= 10) {
      ".$ext file"
    } else {
      "application/octet-stream"
    }
  }

  fun formatBytes(bytes: Long): String {
    if (bytes < 0L) return "Unknown size"
    if (bytes < 1024L) return "$bytes B"
    val df = DecimalFormat("#,##0.##")
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${df.format(kb)} KB (${formatCount(bytes)} bytes)"
    val mb = kb / 1024.0
    return "${df.format(mb)} MB (${formatCount(bytes)} bytes)"
  }

  fun formatCount(number: Long): String = DecimalFormat("#,###").format(number)

  fun formatTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Not provided by source"
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault())
    return sdf.format(Date(millis))
  }
}
