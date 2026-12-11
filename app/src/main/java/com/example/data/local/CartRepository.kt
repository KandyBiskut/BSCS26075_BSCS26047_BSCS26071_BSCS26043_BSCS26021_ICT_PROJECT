package com.example.data.local

import com.example.data.ai.HalalStatus
import com.example.data.ai.ScanResult
import kotlinx.coroutines.flow.Flow

class CartRepository(private val cartDao: CartDao) {
    val cartItems: Flow<List<CartItemEntity>> = cartDao.observeCartItems()

    suspend fun addVerifiedHalalItem(result: ScanResult) {
        require(result.status == HalalStatus.HALAL) {
            "Only verified HALAL products can be added to the Halal Cart."
        }
        val normalizedKey = "${result.productName.trim().lowercase()}|${result.brandAndManufacturer.trim().lowercase()}"
        val existing = cartDao.getByProductKey(normalizedKey)
        if (existing != null) {
            cartDao.updateQuantity(existing.id, existing.quantity + 1)
        } else {
            cartDao.upsert(
                CartItemEntity(
                    productKey = normalizedKey,
                    productName = result.productName,
                    brandAndManufacturer = result.brandAndManufacturer,
                    packageVariantAndOrigin = result.packageVariantAndOrigin,
                    pricePkr = result.estimatedPricePkr.coerceAtLeast(1),
                    quantity = 1
                )
            )
        }
    }

    suspend fun incrementQuantity(item: CartItemEntity) {
        cartDao.updateQuantity(item.id, item.quantity + 1)
    }

    suspend fun decrementOrRemove(item: CartItemEntity) {
        if (item.quantity <= 1) {
            cartDao.deleteById(item.id)
        } else {
            cartDao.updateQuantity(item.id, item.quantity - 1)
        }
    }

    suspend fun removeItem(id: Long) {
        cartDao.deleteById(id)
    }

    suspend fun clearCart() {
        cartDao.clearCart()
    }
}
