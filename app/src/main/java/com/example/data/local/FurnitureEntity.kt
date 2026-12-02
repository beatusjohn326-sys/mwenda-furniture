package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Furniture

@Entity(tableName = "furniture_products")
data class FurnitureEntity(
    @PrimaryKey(autoGenerate = true)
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
    val createdAt: Long = System.currentTimeMillis(),
    val stockQuantity: Int = 8,
    val originalPrice: Long = 0L,
    val isFeatured: Boolean = false,
    val soldCount: Int = 0,
    val averageRating: Double = 4.8,
    val reviewCount: Int = 0
) {
    fun toFurniture(): Furniture = Furniture(
        id = id,
        name = name,
        category = category,
        price = price,
        description = description,
        imagePath = imagePath,
        woodType = woodType,
        dimensions = dimensions,
        isFavorite = isFavorite,
        iconEmoji = iconEmoji,
        stockQuantity = stockQuantity,
        originalPrice = originalPrice,
        isFeatured = isFeatured,
        soldCount = soldCount,
        averageRating = averageRating,
        reviewCount = reviewCount
    )
}

fun Furniture.toEntity(): FurnitureEntity = FurnitureEntity(
    id = id,
    name = name,
    category = category,
    price = price,
    description = description,
    imagePath = imagePath,
    woodType = woodType,
    dimensions = dimensions,
    isFavorite = isFavorite,
    iconEmoji = iconEmoji,
    stockQuantity = stockQuantity,
    originalPrice = originalPrice,
    isFeatured = isFeatured,
    soldCount = soldCount,
    averageRating = averageRating,
    reviewCount = reviewCount
)
