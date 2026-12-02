package com.example.data.firestore

import androidx.annotation.Keep
import com.example.model.CartItem
import com.example.model.ChatConversation
import com.example.model.ChatMessage
import com.example.model.ChatMessageType
import com.example.model.ChatSenderRole
import com.example.model.Furniture
import com.example.model.FurnitureOrder
import com.example.model.MessageDeliveryStatus
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.ProductReview
import com.example.model.Promotion
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class FirestoreFurnitureItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "",
    val price: Long = 0L,
    val description: String = "",
    val imagePath: String = "",
    val woodType: String = "Mbao ya Mninga",
    val dimensions: String = "5x6 ft / Standard",
    val iconEmoji: String = "🪑",
    val isFavorite: Boolean = false,
    val stockQuantity: Int = 8,
    val originalPrice: Long = 0L,
    val isFeatured: Boolean = false,
    val soldCount: Int = 0,
    val averageRating: Double = 4.8,
    val reviewCount: Int = 0,
    val creatorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFurniture(fallbackId: Long = 0L): Furniture {
        val numericId = id.hashCode().toLong().let { if (it <= 0) kotlin.math.abs(it) + 1000L else it }
        return Furniture(
            id = if (fallbackId != 0L) fallbackId else numericId,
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
            isFeatured = isFeatured,
            soldCount = soldCount,
            averageRating = averageRating,
            reviewCount = reviewCount
        )
    }
}

@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val targetProductId: String = "",
    val authorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class AppDistributionConfig(
    @DocumentId val id: String = "general",
    val downloadUrl: String = "",
    val playStoreUrl: String = "",
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val releaseNotes: String = "Toleo rasmi la MWENDA FURNITURE WORKS. Samani bora na imara za mbao Mbeya.",
    val isApkAvailable: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun getEffectiveDownloadUrl(): String {
        val candidate = downloadUrl.trim()
        val isLegacyPreviewUrl = candidate.contains("2o5slmco7hkzoynlq2vr5s-243759190812.europe-west2.run.app", ignoreCase = true)
        return when {
            candidate.isNotBlank() && !isLegacyPreviewUrl -> candidate
            playStoreUrl.isNotBlank() -> playStoreUrl.trim()
            else -> "https://mwenda-furniture-works.pages.dev"
        }
    }
}

@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val deliveryAddress: String = "",
    val role: String = "CUSTOMER",
    val preferredLanguage: String = "sw",
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUserProfile(): UserProfile = UserProfile(
        uid = uid.ifBlank { id },
        displayName = displayName,
        email = email,
        phone = phone,
        deliveryAddress = deliveryAddress,
        role = UserRole.fromKey(role),
        preferredLanguage = preferredLanguage,
        isActive = isActive,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@IgnoreExtraProperties
data class FirestoreCartItem(
    @DocumentId val id: String = "",
    val productId: Long = 0L,
    val productName: String = "",
    val category: String = "",
    val unitPrice: Long = 0L,
    val quantity: Int = 1,
    val imagePath: String = "",
    val iconEmoji: String = "🪑",
    val woodType: String = "Mbao ya Mninga",
    val dimensions: String = "Standard",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCartItem(): CartItem = CartItem(
        productId = productId,
        productName = productName,
        category = category,
        unitPrice = unitPrice,
        quantity = quantity.coerceAtLeast(1),
        imagePath = imagePath,
        iconEmoji = iconEmoji,
        woodType = woodType,
        dimensions = dimensions
    )
}

@IgnoreExtraProperties
data class FirestoreOrderItem(
    val productId: Long = 0L,
    val productName: String = "",
    val category: String = "",
    val unitPrice: Long = 0L,
    val quantity: Int = 1,
    val imagePath: String = "",
    val iconEmoji: String = "🪑"
) {
    fun toOrderItem(): OrderItem = OrderItem(
        productId = productId,
        productName = productName,
        category = category,
        unitPrice = unitPrice,
        quantity = quantity.coerceAtLeast(1),
        imagePath = imagePath,
        iconEmoji = iconEmoji
    )
}

@IgnoreExtraProperties
data class FirestoreOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val items: List<FirestoreOrderItem> = emptyList(),
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val totalAmount: Long = 0L,
    val status: String = "ORDER_PLACED",
    val paymentMethod: String = "M-Pesa / Tigo Pesa",
    val notes: String = "",
    val needsCustomManufacturing: Boolean = false,
    val statusNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toFurnitureOrder(): FurnitureOrder = FurnitureOrder(
        id = id,
        orderNumber = orderNumber,
        customerId = customerId,
        customerName = customerName,
        customerEmail = customerEmail,
        customerPhone = customerPhone,
        deliveryAddress = deliveryAddress,
        items = items.map { it.toOrderItem() },
        subtotal = subtotal,
        deliveryFee = deliveryFee,
        totalAmount = totalAmount,
        status = OrderStatus.fromCode(status),
        paymentMethod = paymentMethod,
        notes = notes,
        needsCustomManufacturing = needsCustomManufacturing,
        statusNotes = statusNotes,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@IgnoreExtraProperties
data class FirestorePromotion(
    @DocumentId val id: String = "",
    val titleSw: String = "",
    val titleEn: String = "",
    val subtitleSw: String = "",
    val subtitleEn: String = "",
    val badgeText: String = "OFA",
    val discountPercent: Int = 0,
    val targetCategory: String = "Zote",
    val isActive: Boolean = true,
    val accentColorKey: String = "gold",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPromotion(): Promotion = Promotion(
        id = id,
        titleSw = titleSw,
        titleEn = titleEn,
        subtitleSw = subtitleSw,
        subtitleEn = subtitleEn,
        badgeText = badgeText,
        discountPercent = discountPercent,
        targetCategory = targetCategory,
        isActive = isActive,
        accentColorKey = accentColorKey,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@IgnoreExtraProperties
data class FirestoreReview(
    @DocumentId val id: String = "",
    val productId: Long = 0L,
    val productName: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toProductReview(): ProductReview = ProductReview(
        id = id,
        productId = productId,
        productName = productName,
        userId = userId,
        userName = userName,
        rating = rating.coerceIn(1, 5),
        comment = comment,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreChatConversation(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val lastMessageText: String = "",
    val lastMessageType: String = "TEXT",
    val lastSenderRole: String = "CUSTOMER",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val unreadByCustomerCount: Int = 0,
    val unreadByAdminCount: Int = 0,
    val customerLastReadAt: Timestamp? = null,
    val adminLastReadAt: Timestamp? = null,
    val archived: Boolean = false,
    val relatedProductId: Long = 0L,
    val relatedProductName: String = "",
    val relatedOrderNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toChatConversation(): ChatConversation = ChatConversation(
        customerId = customerId.ifBlank { id },
        customerName = customerName,
        customerEmail = customerEmail,
        customerPhone = customerPhone,
        lastMessageText = lastMessageText,
        lastMessageType = ChatMessageType.fromKey(lastMessageType),
        lastSenderRole = ChatSenderRole.fromKey(lastSenderRole),
        lastMessageAtMillis = lastMessageAt?.toDate()?.time
            ?: updatedAt?.toDate()?.time
            ?: createdAt?.toDate()?.time
            ?: System.currentTimeMillis(),
        unreadByCustomerCount = unreadByCustomerCount.coerceAtLeast(0),
        unreadByAdminCount = unreadByAdminCount.coerceAtLeast(0),
        customerLastReadAtMillis = customerLastReadAt?.toDate()?.time ?: 0L,
        adminLastReadAtMillis = adminLastReadAt?.toDate()?.time ?: 0L,
        archived = archived,
        relatedProductId = relatedProductId.coerceAtLeast(0L),
        relatedProductName = relatedProductName,
        relatedOrderNumber = relatedOrderNumber,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreChatMessage(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER",
    val text: String = "",
    val imageData: String = "",
    val messageType: String = "TEXT",
    val productId: Long = 0L,
    val productName: String = "",
    val productPrice: Long = 0L,
    val customDimensions: String = "",
    val deliveryStatus: String = "DELIVERED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toChatMessage(isPendingWrite: Boolean = false): ChatMessage = ChatMessage(
        id = id,
        customerId = customerId,
        senderId = senderId,
        senderName = senderName,
        senderRole = ChatSenderRole.fromKey(senderRole),
        text = text,
        imageData = imageData,
        messageType = ChatMessageType.fromKey(messageType),
        productId = productId.coerceAtLeast(0L),
        productName = productName,
        productPrice = productPrice.coerceAtLeast(0L),
        customDimensions = customDimensions,
        deliveryStatus = if (isPendingWrite) {
            MessageDeliveryStatus.SENT
        } else {
            MessageDeliveryStatus.fromKey(deliveryStatus)
        },
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}
