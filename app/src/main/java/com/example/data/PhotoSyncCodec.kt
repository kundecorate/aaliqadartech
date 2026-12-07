package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.graphics.scale
import androidx.core.net.toUri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object PhotoSyncCodec {
    const val MAX_FIRESTORE_PHOTO_LENGTH = 250_000
    private const val TARGET_MAX_DIMENSION = 384
    private const val FALLBACK_MAX_DIMENSION = 256
    private const val TINY_FALLBACK_MAX_DIMENSION = 160
    private const val TARGET_MAX_BYTES = 100_000
    private const val MAX_INPUT_STREAM_BYTES = 24 * 1024 * 1024

    fun isLocalDeviceUri(uri: String?): Boolean {
        val trimmed = uri?.trim().orEmpty()
        return trimmed.startsWith("content://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true) ||
            trimmed.startsWith("/")
    }

    fun isSyncedDataUri(uri: String?): Boolean {
        val trimmed = uri?.trim().orEmpty()
        return trimmed.startsWith("data:image/", ignoreCase = true) &&
            trimmed.contains(";base64,", ignoreCase = true)
    }

    fun decodeDataUriToBytes(uri: String?): ByteArray? {
        val trimmed = uri?.trim() ?: return null
        if (!isSyncedDataUri(trimmed)) return null
        val commaIndex = trimmed.indexOf(',')
        if (commaIndex <= 0 || commaIndex >= trimmed.lastIndex) return null
        val base64Part = trimmed.substring(commaIndex + 1).filterNot { it.isWhitespace() }
        if (base64Part.isEmpty()) return null
        return try {
            Base64.decode(base64Part, Base64.DEFAULT)
        } catch (_: IllegalArgumentException) {
            try {
                Base64.decode(base64Part, Base64.URL_SAFE)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    fun decodeDataUriToBitmap(uri: String?): Bitmap? {
        val bytes = decodeDataUriToBytes(uri) ?: return null
        if (bytes.isEmpty()) return null
        return try {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun encodeForFirestoreSync(context: Context, photoUri: String?): String? {
        val trimmed = photoUri?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (isSyncedDataUri(trimmed) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed.takeIf { it.length <= MAX_FIRESTORE_PHOTO_LENGTH }
        }
        if (!isLocalDeviceUri(trimmed)) {
            return trimmed.takeIf { it.length <= MAX_FIRESTORE_PHOTO_LENGTH }
        }
        val parsedUri = if (trimmed.startsWith("/")) {
            Uri.fromFile(File(trimmed))
        } else {
            trimmed.toUri()
        }
        return encodeUriToDataUri(context, parsedUri)
    }

    fun encodeIfLocalReadable(context: Context, photoUri: String?): String? {
        val trimmed = photoUri?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!isLocalDeviceUri(trimmed)) return null
        val parsedUri = if (trimmed.startsWith("/")) {
            Uri.fromFile(File(trimmed))
        } else {
            trimmed.toUri()
        }
        return encodeUriToDataUri(context, parsedUri)
    }

    private fun readUriBytesOnce(context: Context, uri: Uri): ByteArray? {
        val resolver = context.contentResolver
        val fromResolver = try {
            resolver.openInputStream(uri)?.use { stream ->
                readStreamWithCap(stream)
            }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
        if (fromResolver != null && fromResolver.isNotEmpty()) {
            return fromResolver
        }
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val filePath = uri.path ?: return null
            return try {
                val file = File(filePath)
                if (file.exists() && file.length() <= MAX_INPUT_STREAM_BYTES) file.readBytes() else null
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    private fun readStreamWithCap(stream: java.io.InputStream): ByteArray? {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(chunk)
            if (read <= 0) break
            total += read
            if (total > MAX_INPUT_STREAM_BYTES) return null
            buffer.write(chunk, 0, read)
        }
        return buffer.toByteArray()
    }

    private fun encodeUriToDataUri(context: Context, uri: Uri): String? {
        return try {
            val rawBytes = readUriBytesOnce(context, uri) ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val orientation = ByteArrayInputStream(rawBytes).use { exifStream ->
                try {
                    ExifInterface(exifStream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } catch (_: Exception) {
                    ExifInterface.ORIENTATION_NORMAL
                }
            }

            val sampleSize = calculateInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                TARGET_MAX_DIMENSION
            )
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return null

            val oriented = applyExifOrientation(decoded, orientation)
            if (oriented !== decoded) decoded.recycle()

            val primaryBitmap = scaleDownIfNeeded(oriented, TARGET_MAX_DIMENSION)
            if (primaryBitmap !== oriented) oriented.recycle()

            var compressedBytes = compressToTargetBytes(primaryBitmap, intArrayOf(82, 72, 60, 48))
            if (compressedBytes == null) {
                val smaller = scaleDownIfNeeded(primaryBitmap, FALLBACK_MAX_DIMENSION)
                if (smaller !== primaryBitmap) {
                    primaryBitmap.recycle()
                }
                compressedBytes = compressToTargetBytes(smaller, intArrayOf(64, 50, 38))
                if (compressedBytes == null) {
                    val tiny = scaleDownIfNeeded(smaller, TINY_FALLBACK_MAX_DIMENSION)
                    if (tiny !== smaller) {
                        smaller.recycle()
                    }
                    compressedBytes = compressToTargetBytes(tiny, intArrayOf(50, 36, 26), allowOversize = true)
                    tiny.recycle()
                } else {
                    smaller.recycle()
                }
            } else {
                primaryBitmap.recycle()
            }

            val finalBytes = compressedBytes ?: return null
            val dataUri = "data:image/jpeg;base64," + Base64.encodeToString(finalBytes, Base64.NO_WRAP)
            dataUri.takeIf { it.length <= MAX_FIRESTORE_PHOTO_LENGTH }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun compressToTargetBytes(
        bitmap: Bitmap,
        qualities: IntArray,
        allowOversize: Boolean = false
    ): ByteArray? {
        var lastBytes: ByteArray? = null
        for (quality in qualities) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            lastBytes = bytes
            if (bytes.size <= TARGET_MAX_BYTES) {
                return bytes
            }
        }
        return if (allowOversize) lastBytes else null
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val longest = max(width, height)
        while ((longest / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return bitmap.scale(targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}
