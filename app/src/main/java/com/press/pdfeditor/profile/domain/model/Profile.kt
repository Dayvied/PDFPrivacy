package com.press.pdfeditor.profile.domain.model

data class Profile(
    val id: Long,
    val profileName: String,
    val profileEmail: String?,
    val phoneNo: String?,
    val createdAt: String,
)
