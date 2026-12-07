package com.press.pdfeditor.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    val id: Long,
    val uuid: String,
    val username: String,
    val email: String,
    val isActive: Boolean,
    val role: String,
    @Embedded(prefix = "profile_")
    val profile: UserProfileEntity,
    val tags: List<String>,
    val createdAt: String
)

data class UserProfileEntity(
    val firstName: String,
    val lastName: String,
    val avatarUrl: String?,
    val bio: String?
)
