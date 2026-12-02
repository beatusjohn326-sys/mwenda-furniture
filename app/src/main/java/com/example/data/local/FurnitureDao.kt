package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FurnitureDao {

    @Query("SELECT * FROM furniture_products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<FurnitureEntity>>

    @Query("SELECT * FROM furniture_products ORDER BY createdAt DESC")
    suspend fun getAllProductsList(): List<FurnitureEntity>

    @Query("SELECT * FROM furniture_products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): FurnitureEntity?

    @Query("SELECT * FROM furniture_products WHERE name = :name LIMIT 1")
    suspend fun getProductByName(name: String): FurnitureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: FurnitureEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<FurnitureEntity>)

    @Update
    suspend fun updateProduct(product: FurnitureEntity)

    @Delete
    suspend fun deleteProduct(product: FurnitureEntity)

    @Query("DELETE FROM furniture_products WHERE id = :id")
    suspend fun deleteProductById(id: Long)

    @Query("UPDATE furniture_products SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Query("UPDATE furniture_products SET stockQuantity = :stockQuantity WHERE id = :id")
    suspend fun updateStockQuantity(id: Long, stockQuantity: Int)

    @Query("UPDATE furniture_products SET averageRating = :averageRating, reviewCount = :reviewCount WHERE id = :id")
    suspend fun updateRatingStats(id: Long, averageRating: Double, reviewCount: Int)

    @Query("SELECT COUNT(*) FROM furniture_products WHERE imagePath = :imagePath AND imagePath != ''")
    suspend fun countProductsWithImagePath(imagePath: String): Int

    @Query("SELECT COUNT(*) FROM furniture_products")
    suspend fun getProductCount(): Int

    @Query("DELETE FROM furniture_products")
    suspend fun clearAll()
}
