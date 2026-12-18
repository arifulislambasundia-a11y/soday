package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

class ImageStorageManager(private val context: Context) {

    private val productImagesDir: File
        get() = File(context.filesDir, "product_images").apply { if (!exists()) mkdirs() }

    private val shopImagesDir: File
        get() = File(context.filesDir, "shop_images").apply { if (!exists()) mkdirs() }

    suspend fun saveCompressedProductImage(sourceUri: Uri, oldImagePath: String? = null): String? =
        saveCompressedImage(sourceUri, productImagesDir, oldImagePath)

    suspend fun saveCompressedShopImage(sourceUri: Uri, oldImagePath: String? = null): String? =
        saveCompressedImage(sourceUri, shopImagesDir, oldImagePath)

    suspend fun loadEditableBitmap(sourceUri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { decodeAndScaleUri(sourceUri, maxDimension = 1400) }.getOrNull()
    }

    suspend fun loadEditableBitmapFromFile(file: File): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext null
        runCatching { decodeAndScaleFile(file, maxDimension = 1400) }.getOrNull()
    }

    /**
     * Permanently applies rotation, optional 1:1 square crop + pan/zoom, and target resize,
     * then writes JPEG directly to internal filesDir (never uses temporary URIs).
     */
    suspend fun saveEditedBitmap(
        sourceBitmap: Bitmap,
        isProduct: Boolean,
        cropSquare: Boolean = true,
        zoom: Float = 1f,
        offsetFractionX: Float = 0f,
        offsetFractionY: Float = 0f,
        rotationDegrees: Int = 0,
        maxOutputDim: Int = 800,
        oldImagePath: String? = null
    ): String? = withContext(Dispatchers.IO) {
        if (sourceBitmap.isRecycled || sourceBitmap.width <= 0 || sourceBitmap.height <= 0) {
            return@withContext null
        }
        var workingSource: Bitmap = sourceBitmap
        var rotated: Bitmap? = null
        var cropped: Bitmap? = null
        var resized: Bitmap? = null
        var outputFile: File? = null
        try {
            workingSource = ensureSoftwareArgb8888(sourceBitmap)
            val safeRot = ((rotationDegrees % 360) + 360) % 360
            rotated = if (safeRot == 0) {
                workingSource
            } else {
                val matrix = Matrix().apply { postRotate(safeRot.toFloat()) }
                Bitmap.createBitmap(
                    workingSource,
                    0,
                    0,
                    workingSource.width,
                    workingSource.height,
                    matrix,
                    true
                )
            }

            val srcW = rotated.width
            val srcH = rotated.height
            val safeZoom = zoom.coerceIn(1f, 3f)

            val baseCropW: Int
            val baseCropH: Int
            if (cropSquare) {
                val side = minOf(srcW, srcH)
                baseCropW = side
                baseCropH = side
            } else {
                baseCropW = srcW
                baseCropH = srcH
            }

            val cropW = (baseCropW / safeZoom).roundToInt().coerceIn(32.coerceAtMost(srcW), srcW)
            val cropH = (baseCropH / safeZoom).roundToInt().coerceIn(32.coerceAtMost(srcH), srcH)

            val maxSlackX = ((srcW - cropW) / 2f).coerceAtLeast(0f)
            val maxSlackY = ((srcH - cropH) / 2f).coerceAtLeast(0f)

            val centerX = srcW / 2f - (offsetFractionX.coerceIn(-1f, 1f) * maxSlackX)
            val centerY = srcH / 2f - (offsetFractionY.coerceIn(-1f, 1f) * maxSlackY)

            val left = (centerX - cropW / 2f).roundToInt().coerceIn(0, (srcW - cropW).coerceAtLeast(0))
            val top = (centerY - cropH / 2f).roundToInt().coerceIn(0, (srcH - cropH).coerceAtLeast(0))

            cropped = if (left == 0 && top == 0 && cropW == srcW && cropH == srcH) {
                rotated
            } else {
                Bitmap.createBitmap(rotated, left, top, cropW, cropH)
            }

            val targetMax = maxOutputDim.coerceIn(300, 1400)
            val currentMax = maxOf(cropped.width, cropped.height)
            resized = if (currentMax > targetMax) {
                val scale = targetMax.toFloat() / currentMax.toFloat()
                val outW = (cropped.width * scale).roundToInt().coerceAtLeast(1)
                val outH = (cropped.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(cropped, outW, outH, true)
            } else {
                cropped
            }

            val targetDir = if (isProduct) productImagesDir else shopImagesDir
            val created = File(
                targetDir,
                "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            outputFile = created
            FileOutputStream(created).use { out ->
                val ok = resized.compress(Bitmap.CompressFormat.JPEG, 85, out)
                if (!ok) {
                    throw IllegalStateException("JPEG compression failed")
                }
                out.flush()
            }

            if (!created.exists() || created.length() == 0L) {
                runCatching { created.delete() }
                return@withContext null
            }

            if (!oldImagePath.isNullOrBlank() && oldImagePath != created.absolutePath) {
                deleteImageFile(oldImagePath)
            }
            created.absolutePath
        } catch (_: Throwable) {
            outputFile?.let { f -> runCatching { if (f.exists()) f.delete() } }
            null
        } finally {
            if (resized != null && resized !== cropped && resized !== rotated && resized !== workingSource && resized !== sourceBitmap) {
                resized.recycle()
            }
            if (cropped != null && cropped !== rotated && cropped !== workingSource && cropped !== sourceBitmap) {
                cropped.recycle()
            }
            if (rotated != null && rotated !== workingSource && rotated !== sourceBitmap) {
                rotated.recycle()
            }
            if (workingSource !== sourceBitmap) {
                workingSource.recycle()
            }
        }
    }

    suspend fun saveCompressedCameraFile(
        sourceFile: File,
        isProduct: Boolean,
        oldImagePath: String? = null
    ): String? = withContext(Dispatchers.IO) {
        var outputFile: File? = null
        try {
            if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
            val targetDir = if (isProduct) productImagesDir else shopImagesDir
            val bitmap = decodeAndScaleFile(sourceFile, maxDimension = 800) ?: return@withContext null
            val created = File(
                targetDir,
                "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            outputFile = created
            FileOutputStream(created).use { out ->
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                if (!ok) throw IllegalStateException("JPEG compression failed")
                out.flush()
            }
            bitmap.recycle()
            if (!created.exists() || created.length() == 0L) {
                runCatching { created.delete() }
                return@withContext null
            }
            runCatching { sourceFile.delete() }
            if (!oldImagePath.isNullOrBlank() && oldImagePath != created.absolutePath) {
                deleteImageFile(oldImagePath)
            }
            created.absolutePath
        } catch (_: Throwable) {
            outputFile?.let { f -> runCatching { if (f.exists()) f.delete() } }
            null
        }
    }

    private suspend fun saveCompressedImage(
        sourceUri: Uri,
        targetDir: File,
        oldImagePath: String?
    ): String? = withContext(Dispatchers.IO) {
        var outputFile: File? = null
        try {
            val bitmap = decodeAndScaleUri(sourceUri, maxDimension = 800) ?: return@withContext null
            val created = File(
                targetDir,
                "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            outputFile = created
            FileOutputStream(created).use { out ->
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                if (!ok) throw IllegalStateException("JPEG compression failed")
                out.flush()
            }
            bitmap.recycle()
            if (!created.exists() || created.length() == 0L) {
                runCatching { created.delete() }
                return@withContext null
            }
            if (!oldImagePath.isNullOrBlank() && oldImagePath != created.absolutePath) {
                deleteImageFile(oldImagePath)
            }
            created.absolutePath
        } catch (_: Throwable) {
            outputFile?.let { f -> runCatching { if (f.exists()) f.delete() } }
            null
        }
    }

    /**
     * Always copies stream via ContentResolver into a private temporary file first when possible
     * (prevents Android 11 / OEM Gallery ContentProvider failures, single-read stream exhaustion,
     * and preserves exact bytes for both ImageDecoder and BitmapFactory + EXIF fallback).
     */
    private fun decodeAndScaleUri(sourceUri: Uri, maxDimension: Int = 800): Bitmap? {
        val tempFile = File(
            context.cacheDir,
            "tmp_img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}.tmp"
        )
        return try {
            val copied = runCatching {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                    tempFile.exists() && tempFile.length() > 0L
                } ?: false
            }.getOrDefault(false)

            if (copied) {
                val fromFile = decodeAndScaleFile(tempFile, maxDimension)
                if (fromFile != null) return fromFile
            }

            // Secondary attempt directly via ContentResolver ImageDecoder if stream copy wasn't seekable
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val decoded = runCatching {
                    val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val w = info.size.width
                        val h = info.size.height
                        val maxDim = maxOf(w, h)
                        if (w > 0 && h > 0 && maxDim > maxDimension) {
                            val ratio = maxDimension.toFloat() / maxDim.toFloat()
                            decoder.setTargetSize(
                                (w * ratio).toInt().coerceAtLeast(1),
                                (h * ratio).toInt().coerceAtLeast(1)
                            )
                        }
                    }
                }.getOrNull()
                if (decoded != null) return ensureSoftwareArgb8888(decoded)
            }
            null
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private fun decodeAndScaleFile(file: File, maxDimension: Int = 800): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxDim = maxOf(w, h)
                    if (w > 0 && h > 0 && maxDim > maxDimension) {
                        val ratio = maxDimension.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) {
                val safe = ensureSoftwareArgb8888(decoded)
                if (safe !== decoded) decoded.recycle()
                return safe
            }
        }

        val sampled = decodeSampledBitmapFromFile(file.absolutePath, maxDimension, maxDimension) ?: return null
        val rotated = applyExifRotation(sampled, file.absolutePath)
        if (rotated !== sampled) sampled.recycle()
        val safe = ensureSoftwareArgb8888(rotated)
        if (safe !== rotated) rotated.recycle()
        return safe
    }

    private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap {
        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            bitmap.config == Bitmap.Config.HARDWARE
        if (!isHardware && bitmap.config == Bitmap.Config.ARGB_8888) {
            return bitmap
        }
        return runCatching {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        }.getOrDefault(bitmap)
    }

    fun deleteImageFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    fun createTempCameraFile(): File {
        val dir = File(context.cacheDir, "camera_tmp").apply { if (!exists()) mkdirs() }
        return File(dir, "cam_${System.currentTimeMillis()}.jpg")
    }

    fun getAllStoredImageFiles(): List<File> {
        val prod = productImagesDir.listFiles()?.toList().orEmpty()
        val shop = shopImagesDir.listFiles()?.toList().orEmpty()
        return prod + shop
    }

    fun resolveRestoreTargetFile(relativeName: String): File {
        return if (relativeName.startsWith("shop_")) {
            File(shopImagesDir, relativeName.removePrefix("shop_"))
        } else {
            File(productImagesDir, relativeName.removePrefix("prod_"))
        }
    }

    private fun decodeSampledBitmapFromFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inJustDecodeBounds = false
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        val sampled = BitmapFactory.decodeFile(path, options) ?: return null
        val maxDim = maxOf(sampled.width, sampled.height)
        if (maxDim <= reqWidth) return sampled
        val ratio = reqWidth.toFloat() / maxDim.toFloat()
        val targetW = (sampled.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (sampled.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
        if (scaled !== sampled) sampled.recycle()
        return scaled
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun applyExifRotation(bitmap: Bitmap, filePath: String): Bitmap {
        return try {
            val exif = ExifInterface(filePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val angle = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (angle == 0f) bitmap
            else {
                val matrix = Matrix().apply { postRotate(angle) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            }
        } catch (_: Throwable) {
            bitmap
        }
    }
}
