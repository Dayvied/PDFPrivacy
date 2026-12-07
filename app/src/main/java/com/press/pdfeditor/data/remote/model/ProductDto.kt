package com.press.pdfeditor.data.remote.model

import com.press.pdfeditor.data.local.entity.ProductEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductDto(
    @SerialName("id")
    val id: Long,
    @SerialName("productName")
    val productName: String,
    @SerialName("userId")
    val userId: Long
)

// Extension mapping functions to convert network DTO to database entity and vice versa
fun ProductDto.toEntity(): ProductEntity = ProductEntity(
    id = id,
    productName = productName,
    userId = userId
)

fun ProductEntity.toDto(): ProductDto = ProductDto(
    id = id,
    productName = productName,
    userId = userId
)
