package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.max

sealed interface PhotoUploadResult {
    data class Success(
        val dataUri: String,
        val fileName: String,
        val compressedKb: Int
    ) : PhotoUploadResult

    data class Failure(val reasonAr: String) : PhotoUploadResult
}

object ImageCompressionUtil {
    private const val MAX_DIMENSION_PX = 720
    private const val MAX_BASE64_LENGTH = 105_000 // Up to 8 photos safely fit under Firestore 1 MiB doc limit
    const val MAX_RAW_FILE_BYTES = 15L * 1024L * 1024L // 15 MB raw file size cap
    const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
    const val RES_URI_PREFIX = "res://"

    private val ALLOWED_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

    fun isSupportedFormat(mimeType: String?, fileName: String?): Boolean {
        val cleanMime = mimeType?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (cleanMime.isNotEmpty()) {
            return cleanMime in ALLOWED_MIME_TYPES
        }
        val ext = fileName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return ext.isEmpty() || ext in ALLOWED_EXTENSIONS
    }

    suspend fun validateAndCompressUri(context: Context, uri: Uri): PhotoUploadResult =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri)
                var displayName = "photo.jpg"
                var fileSizeBytes = -1L

                resolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            fileSizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }

                if (!isSupportedFormat(mimeType, displayName)) {
                    return@withContext PhotoUploadResult.Failure(
                        "صيغة الملف «$displayName» غير مدعومة. الصيغ المقبولة: JPG و JPEG و PNG و WEBP."
                    )
                }

                if (fileSizeBytes > MAX_RAW_FILE_BYTES) {
                    return@withContext PhotoUploadResult.Failure(
                        "حجم الصورة «$displayName» كبير جداً (الحد الأقصى 15 ميجابايت)."
                    )
                }

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }
                val origW = boundsOptions.outWidth
                val origH = boundsOptions.outHeight
                if (origW <= 0 || origH <= 0) {
                    return@withContext PhotoUploadResult.Failure(
                        "تعذر قراءة الصورة «$displayName». تأكد من أنها صورة صالحة."
                    )
                }

                // Secondary MIME verification from decoded header
                val decodedMime = boundsOptions.outMimeType
                if (!decodedMime.isNullOrBlank() && !isSupportedFormat(decodedMime, displayName)) {
                    return@withContext PhotoUploadResult.Failure(
                        "صيغة الصورة غير مدعومة ($decodedMime). استخدم JPG أو PNG أو WEBP."
                    )
                }

                var sampleSize = 1
                while ((origW / sampleSize) > MAX_DIMENSION_PX * 2 || (origH / sampleSize) > MAX_DIMENSION_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext PhotoUploadResult.Failure("تعذر معالجة الصورة «$displayName».")

                val maxSide = max(decoded.width, decoded.height)
                val scaled = if (maxSide > MAX_DIMENSION_PX) {
                    val ratio = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
                    val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                var quality = 70
                var encoded: String
                var rawJpegSize = 0
                val baos = ByteArrayOutputStream()
                do {
                    baos.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                    val bytes = baos.toByteArray()
                    rawJpegSize = bytes.size
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    encoded = "$DATA_URI_PREFIX$b64"
                    quality -= 10
                } while (encoded.length > MAX_BASE64_LENGTH && quality >= 20)

                scaled.recycle()
                if (encoded.length <= MAX_BASE64_LENGTH) {
                    PhotoUploadResult.Success(
                        dataUri = encoded,
                        fileName = displayName,
                        compressedKb = (rawJpegSize / 1024).coerceAtLeast(1)
                    )
                } else {
                    PhotoUploadResult.Failure(
                        "تعذر ضغط الصورة «$displayName» إلى الحجم المناسب للحفظ السحابي."
                    )
                }
            } catch (_: Exception) {
                PhotoUploadResult.Failure("حدث خطأ أثناء قراءة أو ضغط الصورة المختارة.")
            }
        }

    suspend fun compressUriToDataUri(context: Context, uri: Uri): String? {
        return when (val result = validateAndCompressUri(context, uri)) {
            is PhotoUploadResult.Success -> result.dataUri
            is PhotoUploadResult.Failure -> null
        }
    }

    fun decodeDataUriToBytes(dataUri: String): ByteArray? {
        if (!dataUri.startsWith("data:image/")) return null
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex == -1 || commaIndex + 1 >= dataUri.length) return null
        return try {
            Base64.decode(dataUri.substring(commaIndex + 1), Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }
}
