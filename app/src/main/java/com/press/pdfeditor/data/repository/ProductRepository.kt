package com.press.pdfeditor.data.repository

import com.press.pdfeditor.data.remote.model.ProductDto
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    /**
     * Returns a Flow stream of products from the local Room database.
     */
    fun getProducts(): Flow<List<ProductDto>>

    /**
     * Returns a Flow stream of a specific product by ID.
     */
    fun getProductById(id: Long): Flow<ProductDto?>

    /**
     * Returns a Flow stream of products owned by a specific user.
     */
    fun getProductsByUserId(userId: Long): Flow<List<ProductDto>>

    /**
     * Refreshes local storage by fetching the latest product list from the remote API.
     */
    suspend fun refreshProducts()

    /**
     * Fetches a single product from network and updates local DB cache.
     */
    suspend fun fetchProductById(id: Long)

    /**
     * Creates a new product via API and caches it locally.
     */
    suspend fun createProduct(product: ProductDto): ProductDto

    /**
     * Updates an existing product via API and updates local DB cache.
     */
    suspend fun updateProduct(id: Long, product: ProductDto): ProductDto

    /**
     * Deletes a product by ID remotely and locally.
     */
    suspend fun deleteProduct(id: Long)
}
