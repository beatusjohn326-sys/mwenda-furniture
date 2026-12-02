package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.auth.AuthManager
import com.example.model.CartItem
import com.example.model.FurnitureOrder
import com.example.model.OrderStatus
import com.example.model.ProductReview
import com.example.model.Promotion
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FirestoreEcommerceService(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth: FirebaseAuth get() = Firebase.auth

    private fun requireUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required")
    }

    suspend fun hasAdminRecord(uid: String): Boolean {
        return try {
            val doc = db.collection("admins").document(uid).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun syncSignedInUserProfile(
        user: FirebaseUser,
        preferredLanguage: String = "sw"
    ): Result<UserProfile> {
        val docRef = db.collection("users").document(user.uid)
        return try {
            val isAdmin = AuthManager.isBootstrappedAdmin(user) || hasAdminRecord(user.uid)
            val resolvedRole = if (isAdmin) UserRole.ADMIN else UserRole.CUSTOMER
            val existingSnap = docRef.get().await()

            if (!existingSnap.exists()) {
                val payload = mapOf(
                    "uid" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Mwenda Customer"),
                    "email" to (user.email ?: "${user.uid}@mwenda.local"),
                    "phone" to (user.phoneNumber ?: ""),
                    "deliveryAddress" to "",
                    "role" to resolvedRole.key,
                    "preferredLanguage" to preferredLanguage,
                    "isActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        uid = user.uid,
                        displayName = payload["displayName"] as String,
                        email = payload["email"] as String,
                        phone = payload["phone"] as String,
                        deliveryAddress = "",
                        role = resolvedRole,
                        preferredLanguage = preferredLanguage,
                        isActive = true
                    )
                )
            } else {
                val existing = existingSnap.toObject(FirestoreUserProfile::class.java)
                val finalRole = if (isAdmin) UserRole.ADMIN else UserRole.fromKey(existing?.role)
                val updates = mutableMapOf<String, Any>(
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: existing?.displayName.orEmpty().ifBlank { "Mwenda Customer" }),
                    "email" to (user.email ?: existing?.email.orEmpty()),
                    "preferredLanguage" to preferredLanguage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isAdmin && existing?.role != UserRole.ADMIN.key) {
                    updates["role"] = UserRole.ADMIN.key
                }
                docRef.update(updates).await()
                Result.success(
                    (existing?.toUserProfile() ?: UserProfile(uid = user.uid)).copy(
                        displayName = updates["displayName"] as String,
                        email = updates["email"] as String,
                        role = finalRole,
                        preferredLanguage = preferredLanguage
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        displayName: String,
        phone: String,
        deliveryAddress: String,
        preferredLanguage: String
    ): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            requireUid()
            val updates = mapOf(
                "displayName" to displayName.trim().ifBlank { "Mwenda Customer" },
                "phone" to phone.trim(),
                "deliveryAddress" to deliveryAddress.trim(),
                "preferredLanguage" to preferredLanguage,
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

    fun observeAllCustomersForAdmin(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreUserProfile::class.java)
                    .map { it.toUserProfile() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .catch { error ->
                if (error is Exception) {
                    handleFirestoreError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun setCustomerActiveStatus(uid: String, isActive: Boolean): Result<Unit> {
        val docRef = db.collection("users").document(uid)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- CLOUD CART SYNC ---

    fun observeRemoteCart(uid: String): Flow<List<CartItem>> {
        val path = "users/$uid/cart"
        return db.collection("users").document(uid).collection("cart")
            .snapshots()
            .map { snap ->
                snap.toObjects(FirestoreCartItem::class.java).map { it.toCartItem() }
            }
            .catch { error ->
                if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun upsertRemoteCartItem(uid: String, item: CartItem): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("cart").document("p_${item.productId}")
        return try {
            val payload = mapOf(
                "productId" to item.productId,
                "productName" to item.productName,
                "category" to item.category,
                "unitPrice" to item.unitPrice,
                "quantity" to item.quantity.coerceIn(1, 100),
                "imagePath" to item.imagePath,
                "iconEmoji" to item.iconEmoji,
                "woodType" to item.woodType,
                "dimensions" to item.dimensions,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun removeRemoteCartItem(uid: String, productId: Long): Result<Unit> {
        val docRef = db.collection("users").document(uid).collection("cart").document("p_$productId")
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun clearRemoteCart(uid: String): Result<Unit> {
        return try {
            val snap = db.collection("users").document(uid).collection("cart").get().await()
            for (doc in snap.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/cart")
            Result.failure(e)
        }
    }

    // --- ORDERS ---

    fun observeCustomerOrders(uid: String): Flow<List<FurnitureOrder>> {
        val path = "orders"
        return db.collection(path)
            .whereEqualTo("customerId", uid)
            .snapshots(com.google.firebase.firestore.MetadataChanges.EXCLUDE)
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { it.toObject(FirestoreOrder::class.java)?.toFurnitureOrder() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .catch { error ->
                if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllOrdersForAdmin(): Flow<List<FurnitureOrder>> {
        val path = "orders"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { it.toObject(FirestoreOrder::class.java)?.toFurnitureOrder() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .catch { error ->
                if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun fetchOrdersOnce(uid: String, isAdmin: Boolean): Result<List<FurnitureOrder>> {
        val path = "orders"
        return try {
            val query = if (isAdmin) {
                db.collection(path)
            } else {
                db.collection(path).whereEqualTo("customerId", uid)
            }
            val snap = query.get().await()
            val list = snap.documents
                .mapNotNull { it.toObject(FirestoreOrder::class.java)?.toFurnitureOrder() }
                .sortedByDescending { it.createdAtMillis }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        deliveryAddress: String,
        cartItems: List<CartItem>,
        deliveryFee: Long,
        paymentMethod: String,
        notes: String,
        needsCustomManufacturing: Boolean
    ): Result<FurnitureOrder> {
        val path = "orders"
        return try {
            val uid = requireUid()
            require(cartItems.isNotEmpty()) { "Cart cannot be empty" }
            val subtotal = cartItems.sumOf { it.lineTotal }
            val totalAmount = subtotal + deliveryFee.coerceAtLeast(0L)
            val stamp = SimpleDateFormat("yyMMdd-HHmm", Locale.US).format(Date())
            val orderNumber = "MW-$stamp-${(100..999).random()}"

            val itemPayloads = cartItems.take(25).map { item ->
                mapOf(
                    "productId" to item.productId,
                    "productName" to item.productName.take(120),
                    "category" to item.category.take(60),
                    "unitPrice" to item.unitPrice,
                    "quantity" to item.quantity.coerceIn(1, 100),
                    "imagePath" to if (item.imagePath.startsWith("http")) item.imagePath else "",
                    "iconEmoji" to item.iconEmoji
                )
            }

            val payload = mapOf(
                "orderNumber" to orderNumber,
                "customerId" to uid,
                "customerName" to customerName.trim(),
                "customerEmail" to customerEmail.trim(),
                "customerPhone" to customerPhone.trim(),
                "deliveryAddress" to deliveryAddress.trim(),
                "items" to itemPayloads,
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee.coerceAtLeast(0L),
                "totalAmount" to totalAmount,
                "status" to OrderStatus.ORDER_PLACED.code,
                "paymentMethod" to paymentMethod.trim(),
                "notes" to notes.trim(),
                "needsCustomManufacturing" to needsCustomManufacturing,
                "statusNotes" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection(path).add(payload).await()
            val created = FurnitureOrder(
                id = docRef.id,
                orderNumber = orderNumber,
                customerId = uid,
                customerName = customerName.trim(),
                customerEmail = customerEmail.trim(),
                customerPhone = customerPhone.trim(),
                deliveryAddress = deliveryAddress.trim(),
                items = cartItems.map {
                    com.example.model.OrderItem(
                        productId = it.productId,
                        productName = it.productName,
                        category = it.category,
                        unitPrice = it.unitPrice,
                        quantity = it.quantity,
                        imagePath = it.imagePath,
                        iconEmoji = it.iconEmoji
                    )
                },
                subtotal = subtotal,
                deliveryFee = deliveryFee,
                totalAmount = totalAmount,
                status = OrderStatus.ORDER_PLACED,
                paymentMethod = paymentMethod,
                notes = notes.trim(),
                needsCustomManufacturing = needsCustomManufacturing
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        statusNotes: String
    ): Result<Unit> {
        val docRef = db.collection("orders").document(orderId)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "status" to newStatus.code,
                    "statusNotes" to statusNotes.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PROMOTIONS ---

    fun observePromotions(): Flow<List<Promotion>> {
        val path = "promotions"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestorePromotion::class.java)
                    .map { it.toPromotion() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .catch { error ->
                if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun fetchPromotionsOnce(): Result<List<Promotion>> {
        val path = "promotions"
        return try {
            val snap = db.collection(path).get().await()
            val list = snap.toObjects(FirestorePromotion::class.java)
                .map { it.toPromotion() }
                .sortedByDescending { it.createdAtMillis }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun createPromotion(
        titleSw: String,
        titleEn: String,
        subtitleSw: String,
        subtitleEn: String,
        badgeText: String,
        discountPercent: Int,
        targetCategory: String,
        accentColorKey: String = "gold"
    ): Result<String> {
        val path = "promotions"
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "titleSw" to titleSw.trim(),
                "titleEn" to titleEn.trim(),
                "subtitleSw" to subtitleSw.trim(),
                "subtitleEn" to subtitleEn.trim(),
                "badgeText" to badgeText.trim().ifBlank { "OFA" },
                "discountPercent" to discountPercent.coerceIn(0, 95),
                "targetCategory" to targetCategory.ifBlank { "Zote" },
                "isActive" to true,
                "accentColorKey" to accentColorKey,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun togglePromotionActive(promoId: String, isActive: Boolean): Result<Unit> {
        val docRef = db.collection("promotions").document(promoId)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePromotion(promoId: String): Result<Unit> {
        val docRef = db.collection("promotions").document(promoId)
        return try {
            requireUid()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PRODUCT REVIEWS ---

    fun observeReviews(): Flow<List<ProductReview>> {
        val path = "reviews"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FirestoreReview::class.java)
                    .map { it.toProductReview() }
                    .sortedByDescending { it.createdAtMillis }
            }
            .catch { error ->
                if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun submitReview(
        productId: Long,
        productName: String,
        userName: String,
        rating: Int,
        comment: String
    ): Result<String> {
        val path = "reviews"
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "productId" to productId,
                "productName" to productName.trim(),
                "userId" to uid,
                "userName" to userName.trim().ifBlank { "Mteja wa Mwenda" },
                "rating" to rating.coerceIn(1, 5),
                "comment" to comment.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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
}
