package com.press.pdfeditor.user.domain.model

data class User(
    val id: Long,
    val name: String,
    val email: String?,
    val createdAt: String,
)
