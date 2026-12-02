package com.example.data.backup

import android.content.Context
import android.util.Log
import com.example.data.local.FurnitureDao
import com.example.data.local.FurnitureEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSummary(
    val totalProducts: Int,
    val productsWithImages: Int,
    val backupFilePath: String,
    val timestamp: String,
    val isSuccessful: Boolean,
    val message: String
)

class CatalogBackupManager(
    private val context: Context,
    private val dao: FurnitureDao
) {

    suspend fun exportCatalogBackup(): BackupSummary = withContext(Dispatchers.IO) {
        try {
            val products = dao.getAllProductsList()
            var imagesCount = 0

            val jsonArray = JSONArray()
            for (p in products) {
                if (p.imagePath.isNotBlank()) {
                    imagesCount++
                }
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("category", p.category)
                    put("price", p.price)
                    put("description", p.description)
                    put("imagePath", p.imagePath)
                    put("woodType", p.woodType)
                    put("dimensions", p.dimensions)
                    put("iconEmoji", p.iconEmoji)
                    put("isFavorite", p.isFavorite)
                    put("createdAt", p.createdAt)
                }
                jsonArray.put(obj)
            }

            val timestampStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val root = JSONObject().apply {
                put("app", "Mwenda Furniture Works")
                put("slogan", "Built to Last. Made with Pride.")
                put("location", "Ikuti, mkabala na kanisa la FCPT, Mbeya, Tanzania")
                put("phone", "+255 746 916 874")
                put("exportDate", timestampStr)
                put("totalProducts", products.size)
                put("productsWithImages", imagesCount)
                put("version", 1)
                put("products", jsonArray)
            }

            // Save to internal storage
            val backupFile = File(context.filesDir, "furniture_catalog_backup.json")
            backupFile.writeText(root.toString(2))

            Log.d("CatalogBackupManager", "Backup imeundwa yenye bidhaa ${products.size} na picha $imagesCount")
            BackupSummary(
                totalProducts = products.size,
                productsWithImages = imagesCount,
                backupFilePath = backupFile.absolutePath,
                timestamp = timestampStr,
                isSuccessful = true,
                message = "Hifadhi nakala (Backup) ya bidhaa ${products.size} (picha $imagesCount) imekamilika kikamilifu."
            )
        } catch (e: Exception) {
            Log.e("CatalogBackupManager", "Kosa la kuunda backup: ${e.message}", e)
            BackupSummary(
                totalProducts = 0,
                productsWithImages = 0,
                backupFilePath = "",
                timestamp = "",
                isSuccessful = false,
                message = "Imeshindwa kuunda backup: ${e.message}"
            )
        }
    }

    suspend fun restoreCatalogBackup(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val backupFile = File(context.filesDir, "furniture_catalog_backup.json")
            if (!backupFile.exists()) {
                return@withContext Result.failure(Exception("Faili la backup halikupatikana."))
            }

            val content = backupFile.readText()
            val root = JSONObject(content)
            val jsonArray = root.getJSONArray("products")

            val restoredList = mutableListOf<FurnitureEntity>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                restoredList.add(
                    FurnitureEntity(
                        id = obj.optLong("id", 0L),
                        name = obj.getString("name"),
                        category = obj.getString("category"),
                        price = obj.getLong("price"),
                        description = obj.optString("description", ""),
                        imagePath = obj.optString("imagePath", ""),
                        woodType = obj.optString("woodType", "Mbao ya Mninga"),
                        dimensions = obj.optString("dimensions", "Standard"),
                        iconEmoji = obj.optString("iconEmoji", "🪑"),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val existingNames = dao.getAllProductsList().map { it.name.trim().lowercase() }.toSet()
            var count = 0
            for (item in restoredList) {
                if (item.name.trim().lowercase() !in existingNames) {
                    dao.insertProduct(item.copy(id = 0L))
                    count++
                }
            }

            Result.success(count)
        } catch (e: Exception) {
            Log.e("CatalogBackupManager", "Kosa la kurejesha backup: ${e.message}", e)
            Result.failure(e)
        }
    }
}
