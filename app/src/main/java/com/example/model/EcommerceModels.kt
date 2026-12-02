package com.example.model

import java.text.NumberFormat
import java.util.Locale

enum class UserRole(val key: String) {
    GUEST("GUEST"),
    CUSTOMER("CUSTOMER"),
    ADMIN("ADMIN");

    companion object {
        fun fromKey(key: String?): UserRole {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CUSTOMER
        }
    }
}

enum class OrderStatus(val code: String, val stepIndex: Int) {
    ORDER_PLACED("ORDER_PLACED", 0),
    CONFIRMED("CONFIRMED", 1),
    PROCESSING("PROCESSING", 2),
    MANUFACTURING("MANUFACTURING", 3),
    READY_FOR_DELIVERY("READY_FOR_DELIVERY", 4),
    OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", 5),
    DELIVERED("DELIVERED", 6),
    CANCELLED("CANCELLED", -1);

    fun nextStage(): OrderStatus? {
        return when (this) {
            ORDER_PLACED -> CONFIRMED
            CONFIRMED -> PROCESSING
            PROCESSING -> MANUFACTURING
            MANUFACTURING -> READY_FOR_DELIVERY
            READY_FOR_DELIVERY -> OUT_FOR_DELIVERY
            OUT_FOR_DELIVERY -> DELIVERED
            DELIVERED, CANCELLED -> null
        }
    }

    companion object {
        val WORKFLOW_STEPS = listOf(
            ORDER_PLACED,
            CONFIRMED,
            PROCESSING,
            MANUFACTURING,
            READY_FOR_DELIVERY,
            OUT_FOR_DELIVERY,
            DELIVERED
        )

        fun fromCode(code: String?): OrderStatus {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ORDER_PLACED
        }
    }
}

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val deliveryAddress: String = "",
    val role: UserRole = UserRole.CUSTOMER,
    val preferredLanguage: String = "sw",
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CartItem(
    val productId: Long,
    val productName: String,
    val category: String,
    val unitPrice: Long,
    val quantity: Int,
    val imagePath: String = "",
    val iconEmoji: String = "🪑",
    val woodType: String = "Mbao ya Mninga",
    val dimensions: String = "Standard"
) {
    val lineTotal: Long get() = unitPrice * quantity.coerceAtLeast(1)

    fun formattedLineTotal(): String = formatTsh(lineTotal)
    fun formattedUnitPrice(): String = formatTsh(unitPrice)
}

data class OrderItem(
    val productId: Long = 0L,
    val productName: String = "",
    val category: String = "",
    val unitPrice: Long = 0L,
    val quantity: Int = 1,
    val imagePath: String = "",
    val iconEmoji: String = "🪑"
) {
    val lineTotal: Long get() = unitPrice * quantity.coerceAtLeast(1)
}

data class FurnitureOrder(
    val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val totalAmount: Long = 0L,
    val status: OrderStatus = OrderStatus.ORDER_PLACED,
    val paymentMethod: String = "M-Pesa / Tigo Pesa",
    val notes: String = "",
    val needsCustomManufacturing: Boolean = false,
    val statusNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedTotal(): String = formatTsh(totalAmount)
    fun totalUnits(): Int = items.sumOf { it.quantity }
}

data class Promotion(
    val id: String = "",
    val titleSw: String = "",
    val titleEn: String = "",
    val subtitleSw: String = "",
    val subtitleEn: String = "",
    val badgeText: String = "OFA",
    val discountPercent: Int = 0,
    val targetCategory: String = "Zote",
    val isActive: Boolean = true,
    val accentColorKey: String = "gold",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ProductReview(
    val id: String = "",
    val productId: Long = 0L,
    val productName: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class SalesReportSummary(
    val totalRevenue: Long = 0L,
    val totalOrders: Int = 0,
    val activeOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val totalCustomers: Int = 0,
    val lowStockCount: Int = 0,
    val topSellingProducts: List<Pair<String, Int>> = emptyList(),
    val revenueByCategory: Map<String, Long> = emptyMap()
) {
    fun formattedRevenue(): String = formatTsh(totalRevenue)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ChatSenderRole(val key: String) {
    CUSTOMER("CUSTOMER"),
    ADMIN("ADMIN");

    companion object {
        fun fromKey(key: String?): ChatSenderRole =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class ChatMessageType(val key: String) {
    TEXT("TEXT"),
    IMAGE("IMAGE"),
    PRODUCT_INQUIRY("PRODUCT_INQUIRY"),
    CUSTOM_SPEC("CUSTOM_SPEC");

    companion object {
        fun fromKey(key: String?): ChatMessageType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: TEXT
    }
}

enum class MessageDeliveryStatus(val key: String) {
    SENT("SENT"),
    DELIVERED("DELIVERED"),
    READ("READ");

    companion object {
        fun fromKey(key: String?): MessageDeliveryStatus =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DELIVERED
    }
}

data class ChatConversation(
    val customerId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val lastMessageText: String = "",
    val lastMessageType: ChatMessageType = ChatMessageType.TEXT,
    val lastSenderRole: ChatSenderRole = ChatSenderRole.CUSTOMER,
    val lastMessageAtMillis: Long = System.currentTimeMillis(),
    val unreadByCustomerCount: Int = 0,
    val unreadByAdminCount: Int = 0,
    val customerLastReadAtMillis: Long = 0L,
    val adminLastReadAtMillis: Long = 0L,
    val archived: Boolean = false,
    val relatedProductId: Long = 0L,
    val relatedProductName: String = "",
    val relatedOrderNumber: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = "",
    val customerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: ChatSenderRole = ChatSenderRole.CUSTOMER,
    val text: String = "",
    val imageData: String = "",
    val messageType: ChatMessageType = ChatMessageType.TEXT,
    val productId: Long = 0L,
    val productName: String = "",
    val productPrice: Long = 0L,
    val customDimensions: String = "",
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.DELIVERED,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

fun formatTsh(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("sw", "TZ"))
    return "TSh ${formatter.format(amount)}"
}
