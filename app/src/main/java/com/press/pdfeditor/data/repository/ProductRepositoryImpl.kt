package com.press.pdfeditor.data.repository

import com.press.pdfeditor.data.local.dao.ProductDao
import com.press.pdfeditor.data.local.entity.ProductEntity
import com.press.pdfeditor.data.remote.api.ProductApiService
import com.press.pdfeditor.data.remote.model.ProductDto
import com.press.pdfeditor.data.remote.model.toDto
import com.press.pdfeditor.data.remote.model.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val apiService: ProductApiService,
    private val productDao: ProductDao
) : ProductRepository {

    override fun getProducts(): Flow<List<ProductDto>> {
        return productDao.getAllProducts().map { entities ->
            entities.map(ProductEntity::toDto)
        }
    }

    override fun getProductById(id: Long): Flow<ProductDto?> {
        return productDao.getProductById(id).map { entity ->
            entity?.toDto()
        }
    }

    override fun getProductsByUserId(userId: Long): Flow<List<ProductDto>> {
        return productDao.getProductsByUserId(userId).map { entities ->
            entities.map(ProductEntity::toDto)
        }
    }

    override suspend fun refreshProducts() {
        val remoteProducts = apiService.getProducts()
        productDao.clearAll()
        productDao.upsertAll(remoteProducts.map(ProductDto::toEntity))
    }

    override suspend fun fetchProductById(id: Long) {
        val remoteProduct = apiService.getProductById(id)
        productDao.upsertProduct(remoteProduct.toEntity())
    }

    override suspend fun createProduct(product: ProductDto): ProductDto {
        val createdProduct = apiService.createProduct(product)
        productDao.upsertProduct(createdProduct.toEntity())
        return createdProduct
    }

    override suspend fun updateProduct(id: Long, product: ProductDto): ProductDto {
        val updatedProduct = apiService.updateProduct(id, product)
        productDao.upsertProduct(updatedProduct.toEntity())
        return updatedProduct
    }

    override suspend fun deleteProduct(id: Long) {
        apiService.deleteProduct(id)
        productDao.deleteProductById(id)
    }
}
