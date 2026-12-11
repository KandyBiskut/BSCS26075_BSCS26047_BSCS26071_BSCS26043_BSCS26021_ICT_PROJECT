package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "halal_cart_items",
    indices = [Index(value = ["productKey"], unique = true)]
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productKey: String,
    val productName: String,
    val brandAndManufacturer: String,
    val packageVariantAndOrigin: String,
    val pricePkr: Int,
    val quantity: Int = 1,
    val addedAtMillis: Long = System.currentTimeMillis()
)
