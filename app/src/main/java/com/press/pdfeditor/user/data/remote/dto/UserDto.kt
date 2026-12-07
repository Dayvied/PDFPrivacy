package com.press.pdfeditor.user.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    val id: Long,
    val name: String,
    val email: String? = null,
    @SerialName("created_at") val createdAt: String,
)
