package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.model.CartItem
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_cart_items")
data class LocalCartItemEntity(
    @PrimaryKey
    val productId: Long,
    val productName: String,
    val category: String,
    val unitPrice: Long,
    val quantity: Int,
    val imagePath: String = "",
    val iconEmoji: String = "🪑",
    val woodType: String = "Mbao ya Mninga",
    val dimensions: String = "Standard",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toCartItem(): CartItem = CartItem(
        productId = productId,
        productName = productName,
        category = category,
        unitPrice = unitPrice,
        quantity = quantity,
        imagePath = imagePath,
        iconEmoji = iconEmoji,
        woodType = woodType,
        dimensions = dimensions
    )
}

@Entity(tableName = "local_wishlist_items")
data class LocalWishlistEntity(
    @PrimaryKey
    val productId: Long,
    val productName: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Dao
interface LocalCartDao {
    @Query("SELECT * FROM local_cart_items ORDER BY updatedAt DESC")
    fun observeCartItems(): Flow<List<LocalCartItemEntity>>

    @Query("SELECT * FROM local_cart_items")
    suspend fun getCartItemsList(): List<LocalCartItemEntity>

    @Query("SELECT * FROM local_cart_items WHERE productId = :productId LIMIT 1")
    suspend fun getCartItem(productId: Long): LocalCartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: LocalCartItemEntity)

    @Query("UPDATE local_cart_items SET quantity = :quantity, updatedAt = :updatedAt WHERE productId = :productId")
    suspend fun updateQuantity(productId: Long, quantity: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM local_cart_items WHERE productId = :productId")
    suspend fun removeCartItem(productId: Long)

    @Query("DELETE FROM local_cart_items")
    suspend fun clearCart()
}

@Dao
interface LocalWishlistDao {
    @Query("SELECT * FROM local_wishlist_items ORDER BY addedAt DESC")
    fun observeWishlist(): Flow<List<LocalWishlistEntity>>

    @Query("SELECT * FROM local_wishlist_items")
    suspend fun getWishlistList(): List<LocalWishlistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlist(item: LocalWishlistEntity)

    @Query("DELETE FROM local_wishlist_items WHERE productId = :productId")
    suspend fun removeWishlist(productId: Long)
}
