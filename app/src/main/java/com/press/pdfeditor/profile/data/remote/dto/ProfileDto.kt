package com.press.pdfeditor.profile.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: Long,
    val profileName: String,
    val profileEmail: String? = null,
    val phoneNo: String? = null,
    @SerialName("created_at") val createdAt: String,
)
