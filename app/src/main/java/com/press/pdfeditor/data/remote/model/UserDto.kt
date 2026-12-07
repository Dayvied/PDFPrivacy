package com.press.pdfeditor.data.remote.model

import com.press.pdfeditor.data.local.entity.UserEntity
import com.press.pdfeditor.data.local.entity.UserProfileEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    @SerialName("id")
    val id: Long,
    @SerialName("uuid")
    val uuid: String,
    @SerialName("username")
    val username: String,
    @SerialName("email")
    val email: String,
    @SerialName("is_active")
    val isActive: Boolean,
    @SerialName("role")
    val role: String,
    @SerialName("profile")
    val profile: ProfileDto,
    @SerialName("tags")
    val tags: List<String> = emptyList(),
    @SerialName("created_at")
    val createdAt: String
)

@Serializable
data class ProfileDto(
    @SerialName("first_name")
    val firstName: String,
    @SerialName("last_name")
    val lastName: String,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("bio")
    val bio: String? = null
)

// Extension mapping functions to convert network DTO to database entity
fun UserDto.toEntity(): UserEntity = UserEntity(
    id = id,
    uuid = uuid,
    username = username,
    email = email,
    isActive = isActive,
    role = role,
    profile = profile.toEntity(),
    tags = tags,
    createdAt = createdAt
)

fun ProfileDto.toEntity(): UserProfileEntity = UserProfileEntity(
    firstName = firstName,
    lastName = lastName,
    avatarUrl = avatarUrl,
    bio = bio
)

fun UserEntity.toDto(): UserDto = UserDto(
    id = id,
    uuid = uuid,
    username = username,
    email = email,
    isActive = isActive,
    role = role,
    profile = profile.toDto(),
    tags = tags,
    createdAt = createdAt
)

fun UserProfileEntity.toDto(): ProfileDto = ProfileDto(
    firstName = firstName,
    lastName = lastName,
    avatarUrl = avatarUrl,
    bio = bio
)
