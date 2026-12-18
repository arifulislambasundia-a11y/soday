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
        var rotated: Bitmap? = null
        var cropped: Bitmap? = null
        var resized: Bitmap? = null
        try {
            val safeRot = ((rotationDegrees % 360) + 360) % 360
            rotated = if (safeRot == 0) {
                sourceBitmap
            } else {
                val matrix = Matrix().apply { postRotate(safeRot.toFloat()) }
                Bitmap.createBitmap(
                    sourceBitmap,
                    0,
                    0,
                    sourceBitmap.width,
                    sourceBitmap.height,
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

            val cropW = (baseCropW / safeZoom).roundToInt().coerceIn(32, srcW)
            val cropH = (baseCropH / safeZoom).roundToInt().coerceIn(32, srcH)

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
            val outputFile = File(
                targetDir,
                "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            FileOutputStream(outputFile).use { out ->
                resized.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            if (!oldImagePath.isNullOrBlank() && oldImagePath != outputFile.absolutePath) {
                deleteImageFile(oldImagePath)
            }
            outputFile.absolutePath
        } catch (_: Exception) {
            null
        } finally {
            if (resized != null && resized !== cropped && resized !== rotated && resized !== sourceBitmap) {
                resized.recycle()
            }
            if (cropped != null && cropped !== rotated && cropped !== sourceBitmap) {
                cropped.recycle()
            }
            if (rotated != null && rotated !== sourceBitmap) {
                rotated.recycle()
            }
        }
    }

    suspend fun saveCompressedCameraFile(
        sourceFile: File,
        isProduct: Boolean,
        oldImagePath: String? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (!sourceFile.exists() || sourceFile.length() == 0L) return@withContext null
            val targetDir = if (isProduct) productImagesDir else shopImagesDir
            val bitmap = decodeAndScaleFile(sourceFile, maxDimension = 800) ?: return@withContext null
            val outputFile = File(
                targetDir,
                "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bitmap.recycle()
            runCatching { sourceFile.delete() }
            if (!oldImagePath.isNullOrBlank() && oldImagePath != outputFile.absolutePath) {
                deleteImageFile(oldImagePath)
            }
            outputFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun saveCompressedImage(
        sourceUri: Uri,
        targetDir: File,
        oldImagePath: String?
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeAndScaleUri(sourceUri, maxDimension = 800) ?: return@withContext null
            val outputFile = File(
                targetDir,
                "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            FileOutputStream(outputFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bitmap.recycle()

            if (!oldImagePath.isNullOrBlank() && oldImagePath != outputFile.absolutePath) {
                deleteImageFile(oldImagePath)
            }
            outputFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeAndScaleUri(sourceUri: Uri, maxDimension: Int = 800): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > maxDimension) {
                        val ratio = maxDimension.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        val tempFile = File(context.cacheDir, "tmp_img_${System.currentTimeMillis()}.jpg")
        return try {
            val copied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
            if (!copied || !tempFile.exists() || tempFile.length() == 0L) return null
            decodeAndScaleFile(tempFile, maxDimension)
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun decodeAndScaleFile(file: File, maxDimension: Int = 800): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > maxDimension) {
                        val ratio = maxDimension.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        val sampled = decodeSampledBitmapFromFile(file.absolutePath, maxDimension, maxDimension) ?: return null
        val rotated = applyExifRotation(sampled, file.absolutePath)
        if (rotated != sampled) sampled.recycle()
        return rotated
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
        val sampled = BitmapFactory.decodeFile(path, options) ?: return null
        val maxDim = maxOf(sampled.width, sampled.height)
        if (maxDim <= reqWidth) return sampled
        val ratio = reqWidth.toFloat() / maxDim.toFloat()
        val targetW = (sampled.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (sampled.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
        if (scaled != sampled) sampled.recycle()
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
        } catch (_: Exception) {
            bitmap
        }
    }
}
