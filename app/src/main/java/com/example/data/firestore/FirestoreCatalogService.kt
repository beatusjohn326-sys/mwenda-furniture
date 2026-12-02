package com.example.data.firestore

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreCatalogService(private val db: FirebaseFirestore) {

    // Mandatory constructor for runtime initialization with named custom database ID
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth: FirebaseAuth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Lazima uwe umeingia kama Admin kupitia Google Sign-In.")
    }

    fun observeFurniture(): Flow<List<FirestoreFurnitureItem>> {
        val path = "furniture"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreFurnitureItem::class.java)
            }
            .catch { error ->
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun fetchFurnitureOnce(): Result<List<FirestoreFurnitureItem>> {
        val path = "furniture"
        return try {
            val snapshot = db.collection(path).get().await()
            Result.success(snapshot.toObjects(FirestoreFurnitureItem::class.java))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAnnouncements(): Flow<List<AnnouncementItem>> {
        val path = "announcements"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AnnouncementItem::class.java)
            }
            .catch { error ->
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun createFurniture(
        name: String,
        category: String,
        price: Long,
        description: String,
        imagePath: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        isFavorite: Boolean = false,
        stockQuantity: Int = 8,
        originalPrice: Long = 0L,
        isFeatured: Boolean = false,
        soldCount: Int = 0,
        averageRating: Double = 4.8,
        reviewCount: Int = 0
    ): Result<String> {
        val path = "furniture"
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection(path)
            val payload = mapOf(
                "name" to name.trim(),
                "category" to category.trim(),
                "price" to price,
                "description" to description.trim(),
                "imagePath" to imagePath.trim(),
                "woodType" to woodType.ifBlank { "Mbao ya Mninga" },
                "dimensions" to dimensions.ifBlank { "5x6 ft / Standard" },
                "iconEmoji" to iconEmoji.ifBlank { "🪑" },
                "isFavorite" to isFavorite,
                "stockQuantity" to stockQuantity.coerceAtLeast(0),
                "originalPrice" to originalPrice.coerceAtLeast(0L),
                "isFeatured" to isFeatured,
                "soldCount" to soldCount.coerceAtLeast(0),
                "averageRating" to averageRating.coerceIn(0.0, 5.0),
                "reviewCount" to reviewCount.coerceAtLeast(0),
                "creatorId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = collectionRef.add(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFurniture(
        docId: String,
        name: String,
        category: String,
        price: Long,
        description: String,
        imagePath: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        isFavorite: Boolean,
        stockQuantity: Int = 8,
        originalPrice: Long = 0L,
        isFeatured: Boolean = false
    ): Result<Unit> {
        require(docId.isNotBlank()) { "Kitambulisho cha bidhaa hakiwezi kuwa tupu" }
        val docRef = db.collection("furniture").document(docId)

        return try {
            requireUserId()
            val updates = mapOf(
                "name" to name.trim(),
                "category" to category.trim(),
                "price" to price,
                "description" to description.trim(),
                "imagePath" to imagePath.trim(),
                "woodType" to woodType,
                "dimensions" to dimensions,
                "iconEmoji" to iconEmoji,
                "isFavorite" to isFavorite,
                "stockQuantity" to stockQuantity.coerceAtLeast(0),
                "originalPrice" to originalPrice.coerceAtLeast(0L),
                "isFeatured" to isFeatured,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFurniture(docId: String): Result<Unit> {
        require(docId.isNotBlank()) { "Kitambulisho cha bidhaa hakiwezi kuwa tupu" }
        val docRef = db.collection("furniture").document(docId)

        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun findDocIdByName(name: String): String? {
        return try {
            val snapshot = db.collection("furniture")
                .whereEqualTo("name", name.trim())
                .limit(1)
                .get()
                .await()
            snapshot.documents.firstOrNull()?.id
        } catch (e: Exception) {
            Log.w("FirestoreCatalogService", "Haikuweza kutafuta bidhaa '$name': ${e.message}")
            null
        }
    }

    suspend fun updateFurnitureByName(
        name: String,
        category: String,
        price: Long,
        description: String,
        imagePath: String,
        woodType: String,
        dimensions: String,
        iconEmoji: String,
        isFavorite: Boolean,
        stockQuantity: Int = 8,
        originalPrice: Long = 0L,
        isFeatured: Boolean = false
    ): Result<Unit> {
        val docId = findDocIdByName(name)
            ?: return createFurniture(
                name = name,
                category = category,
                price = price,
                description = description,
                imagePath = imagePath,
                woodType = woodType,
                dimensions = dimensions,
                iconEmoji = iconEmoji,
                isFavorite = isFavorite,
                stockQuantity = stockQuantity,
                originalPrice = originalPrice,
                isFeatured = isFeatured
            ).map { }
        return updateFurniture(
            docId = docId,
            name = name,
            category = category,
            price = price,
            description = description,
            imagePath = imagePath,
            woodType = woodType,
            dimensions = dimensions,
            iconEmoji = iconEmoji,
            isFavorite = isFavorite,
            stockQuantity = stockQuantity,
            originalPrice = originalPrice,
            isFeatured = isFeatured
        )
    }

    suspend fun deleteFurnitureByName(name: String): Result<Unit> {
        val docId = findDocIdByName(name) ?: return Result.success(Unit)
        return deleteFurniture(docId)
    }

    suspend fun publishAnnouncement(
        title: String,
        message: String,
        targetProductId: String = ""
    ): Result<String> {
        val path = "announcements"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "title" to title.trim(),
                "message" to message.trim(),
                "targetProductId" to targetProductId.trim(),
                "authorId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection(path).add(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAppDistributionConfig(): Flow<AppDistributionConfig?> {
        val path = "app_config"
        return db.collection(path).document("general")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(AppDistributionConfig::class.java)
                } else {
                    null
                }
            }
            .catch { error ->
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.GET, "$path/general")
                }
                throw error
            }
    }

    suspend fun updateAppDistributionConfig(
        downloadUrl: String,
        playStoreUrl: String,
        latestVersionCode: Long,
        latestVersionName: String,
        releaseNotes: String,
        isApkAvailable: Boolean
    ): Result<Unit> {
        val path = "app_config"
        val docRef = db.collection(path).document("general")
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "downloadUrl" to downloadUrl.trim(),
                "playStoreUrl" to playStoreUrl.trim(),
                "latestVersionCode" to latestVersionCode,
                "latestVersionName" to latestVersionName.trim(),
                "releaseNotes" to releaseNotes.trim(),
                "isApkAvailable" to isApkAvailable,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
