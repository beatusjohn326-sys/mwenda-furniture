package com.example.model

import java.text.NumberFormat
import java.util.Locale

data class Furniture(
    val id: Long = 0L,
    val name: String,
    val category: String,
    val price: Long,
    val description: String,
    val imagePath: String = "",
    val woodType: String = "Mbao ya Mninga",
    val dimensions: String = "5x6 ft / Standard",
    val isFavorite: Boolean = false,
    val iconEmoji: String = "🪑",
    val stockQuantity: Int = 8,
    val originalPrice: Long = 0L,
    val isFeatured: Boolean = false,
    val soldCount: Int = 0,
    val averageRating: Double = 4.8,
    val reviewCount: Int = 0
) {
    // Backward compatibility for existing references to imageUri
    val imageUri: String
        get() = imagePath

    fun hasDiscount(): Boolean = originalPrice > price && price > 0L

    fun discountPercent(): Int {
        if (!hasDiscount()) return 0
        return (((originalPrice - price).toDouble() / originalPrice.toDouble()) * 100.0).toInt().coerceIn(1, 95)
    }

    fun formattedPrice(): String {
        val formatter = NumberFormat.getNumberInstance(Locale("sw", "TZ"))
        return "TSh ${formatter.format(price)}"
    }

    fun formattedOriginalPrice(): String {
        val formatter = NumberFormat.getNumberInstance(Locale("sw", "TZ"))
        return "TSh ${formatter.format(originalPrice)}"
    }

    fun formattedPriceTzs(): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        return "TZS ${formatter.format(price)}"
    }
}
