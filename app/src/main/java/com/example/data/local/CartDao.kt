package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {
    @Query("SELECT * FROM halal_cart_items ORDER BY addedAtMillis DESC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM halal_cart_items WHERE productKey = :productKey LIMIT 1")
    suspend fun getByProductKey(productKey: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CartItemEntity)

    @Query("UPDATE halal_cart_items SET quantity = :quantity WHERE id = :id")
    suspend fun updateQuantity(id: Long, quantity: Int)

    @Query("DELETE FROM halal_cart_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM halal_cart_items")
    suspend fun clearCart()
}
