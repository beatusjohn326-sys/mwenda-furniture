package com.example.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.Furniture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID

class ImageStorageManager(private val context: Context) {

    val imagesDir: File
        get() {
            val dir = File(context.filesDir, "furniture_images")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            return dir
        }

    val shareCacheDir: File
        get() {
            val dir = File(context.cacheDir, "shared_images")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            return dir
        }

    suspend fun saveImageFromUri(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        processAndEncodeImage(sourceUri)
    }

    suspend fun processAndEncodeImage(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val inputStream: InputStream = context.contentResolver.openInputStream(sourceUri)
                ?: return@withContext Result.failure(Exception("Haikuweza kusoma picha kutoka chanzo cha simu."))

            val originalBitmap = BitmapFactory.decodeStream(inputStream)
                ?: return@withContext Result.failure(Exception("Faili si picha sahihi au imeachwa."))

            // Resize down to max 640px while maintaining aspect ratio
            val maxDim = 640
            val width = originalBitmap.width
            val height = originalBitmap.height
            val scaledBitmap = if (width > maxDim || height > maxDim) {
                val ratio = width.toFloat() / height.toFloat()
                val targetW: Int
                val targetH: Int
                if (ratio > 1) {
                    targetW = maxDim
                    targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
                } else {
                    targetH = maxDim
                    targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
                }
                Bitmap.createScaledBitmap(originalBitmap, targetW, targetH, true)
            } else {
                originalBitmap
            }

            // Compress to JPEG with 75% quality for ultra-compact storage (~30-40KB)
            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
            val bytes = outputStream.toByteArray()

            // Also save locally in app cache for fast offline access
            val uniqueFileName = "furniture_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
            val destinationFile = File(imagesDir, uniqueFileName)
            destinationFile.writeBytes(bytes)

            // Encode as standard Base64 Data URI for universal cross-device sync
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$base64"

            Log.d("ImageStorageManager", "Picha imeandaliwa (${bytes.size / 1024} KB) na kuhifadhiwa kwa wateja wote")
            Result.success(dataUri)
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Kosa wakati wa kuandaa picha: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun decodeBase64ToFile(base64DataUri: String, nameHint: String = ""): File? {
        if (!base64DataUri.startsWith("data:image/")) return null
        return try {
            val commaIndex = base64DataUri.indexOf(",")
            if (commaIndex == -1) return null
            val rawBase64 = base64DataUri.substring(commaIndex + 1)
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)

            // Hash the data to create a stable file name
            val md = MessageDigest.getInstance("MD5")
            val hashBytes = md.digest(bytes)
            val hashHex = hashBytes.joinToString("") { "%02x".format(it) }.take(12)
            val safeName = nameHint.filter { it.isLetterOrDigit() }.take(16).ifBlank { "item" }
            val targetFile = File(imagesDir, "mwenda_${safeName}_${hashHex}.jpg")

            if (!targetFile.exists() || targetFile.length() == 0L) {
                targetFile.writeBytes(bytes)
            }
            targetFile
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Haikuweza kubadilisha base64 kuwa faili: ${e.message}")
            null
        }
    }

    fun resolveImageFile(imagePath: String, nameHint: String = ""): File? {
        if (imagePath.isBlank()) return null
        // 1. Direct local file on disk
        val directFile = File(imagePath)
        if (directFile.exists() && directFile.isFile && directFile.length() > 0) {
            return directFile
        }

        // 2. Base64 Data URI from cloud
        if (imagePath.startsWith("data:image/")) {
            return decodeBase64ToFile(imagePath, nameHint)
        }

        return null
    }

    fun generateProductCardImage(product: Furniture): File? {
        return try {
            val width = 720
            val height = 720
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background gradient-like solid rich wood tone
            val bgPaint = Paint().apply {
                color = 0xFF4A2810.toInt() // WoodBrownPrimary
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Inner cream card
            val innerPaint = Paint().apply {
                color = 0xFFFFF8F0.toInt()
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val rect = RectF(36f, 36f, width - 36f, height - 36f)
            canvas.drawRoundRect(rect, 32f, 32f, innerPaint)

            // Gold border
            val borderPaint = Paint().apply {
                color = 0xFFC28B38.toInt() // ArtisanGold
                style = Paint.Style.STROKE
                strokeWidth = 6f
                isAntiAlias = true
            }
            canvas.drawRoundRect(rect, 32f, 32f, borderPaint)

            // Header banner
            val headerPaint = Paint().apply {
                color = 0xFF4A2810.toInt()
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val headerRect = RectF(36f, 36f, width - 36f, 150f)
            canvas.drawRoundRect(headerRect, 32f, 32f, headerPaint)
            // Fix bottom corners of header
            canvas.drawRect(36f, 110f, width - 36f, 150f, headerPaint)

            // Header text
            val headerTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 34f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("MWENDA FURNITURE WORKS", width / 2f, 95f, headerTextPaint)

            val sloganPaint = Paint().apply {
                color = 0xFFE0B46A.toInt()
                textSize = 22f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("Built to Last. Made with Pride.", width / 2f, 130f, sloganPaint)

            // Emoji icon or graphic in center
            val emojiPaint = Paint().apply {
                textSize = 150f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText(product.iconEmoji.ifBlank { "🪑" }, width / 2f, 320f, emojiPaint)

            // Product Name
            val namePaint = Paint().apply {
                color = 0xFF2C1504.toInt()
                textSize = 40f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            val displayName = if (product.name.length > 28) product.name.take(25) + "..." else product.name
            canvas.drawText(displayName, width / 2f, 390f, namePaint)

            // Price badge
            val priceBadgePaint = Paint().apply {
                color = 0xFF2E7D32.toInt()
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            val priceRect = RectF(width / 2f - 200f, 420f, width / 2f + 200f, 485f)
            canvas.drawRoundRect(priceRect, 20f, 20f, priceBadgePaint)

            val priceTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 34f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText(product.formattedPrice(), width / 2f, 468f, priceTextPaint)

            // Specs
            val specPaint = Paint().apply {
                color = 0xFF5C544F.toInt()
                textSize = 24f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("Mbao: ${product.woodType} | ${product.category}", width / 2f, 530f, specPaint)
            canvas.drawText("Vipimo: ${product.dimensions}", width / 2f, 565f, specPaint)

            // Footer location & phone
            val footerPaint = Paint().apply {
                color = 0xFF4A2810.toInt()
                textSize = 24f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("📍 Ikuti, mkabala na kanisa la FCPT, Mbeya", width / 2f, 620f, footerPaint)
            canvas.drawText("📞 Simu / WhatsApp: +255 746 916 874", width / 2f, 655f, footerPaint)

            val cardFile = File(shareCacheDir, "mwenda_card_${product.id}.jpg")
            val fos = java.io.FileOutputStream(cardFile)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            fos.flush()
            fos.close()
            cardFile
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Kosa la kuunda picha ya tangazo: ${e.message}")
            null
        }
    }

    fun getImageUriForSharing(product: Furniture): Uri? {
        return try {
            val fileToShare = resolveImageFile(product.imagePath, product.name)
                ?: generateProductCardImage(product)
                ?: return null

            // Copy to shareCacheDir if not already in an exposed directory
            val exposedFile = File(shareCacheDir, "share_${product.id}_${fileToShare.name}")
            if (!exposedFile.exists() || exposedFile.length() != fileToShare.length()) {
                fileToShare.copyTo(exposedFile, overwrite = true)
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                exposedFile
            )
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Kosa wakati wa kuandaa URI ya picha: ${e.message}", e)
            null
        }
    }

    suspend fun deleteImageFile(filePath: String): Boolean = withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext false
        try {
            val file = File(filePath)
            if (file.exists() && file.isFile) {
                val deleted = file.delete()
                Log.d("ImageStorageManager", "Picha imefutwa: $filePath, hali: $deleted")
                deleted
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("ImageStorageManager", "Kosa wakati wa kufuta faili la picha: ${e.message}", e)
            false
        }
    }

    fun isInternalStorageImage(filePath: String): Boolean {
        if (filePath.isBlank()) return false
        val file = File(filePath)
        return file.absolutePath.startsWith(imagesDir.absolutePath)
    }

    fun ensureRemoteImagePath(localOrRemotePath: String): String {
        if (localOrRemotePath.isBlank()) return ""
        if (localOrRemotePath.startsWith("data:image/") || localOrRemotePath.startsWith("http://") || localOrRemotePath.startsWith("https://")) {
            return localOrRemotePath
        }
        val file = File(localOrRemotePath)
        if (file.exists() && file.isFile && file.length() > 0) {
            return try {
                val bytes = file.readBytes()
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:image/jpeg;base64,$base64"
            } catch (e: Exception) {
                localOrRemotePath
            }
        }
        return localOrRemotePath
    }

    fun ensureRemoteImagePathForFurniture(name: String, category: String, price: Long, woodType: String, dimensions: String, iconEmoji: String, imagePath: String): String {
        if (imagePath.isNotBlank()) {
            val remote = ensureRemoteImagePath(imagePath)
            if (remote.isNotBlank()) return remote
        }
        val tempFurniture = Furniture(
            id = Math.abs(name.hashCode()).toLong(),
            name = name,
            category = category,
            price = price,
            description = "",
            imagePath = "",
            woodType = woodType,
            dimensions = dimensions,
            iconEmoji = iconEmoji
        )
        val cardFile = generateProductCardImage(tempFurniture)
        if (cardFile != null && cardFile.exists()) {
            return try {
                val bytes = cardFile.readBytes()
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:image/jpeg;base64,$base64"
            } catch (e: Exception) {
                ""
            }
        }
        return ""
    }
}
