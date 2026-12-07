package com.press.pdfeditor.user.data.mapper

import com.press.pdfeditor.user.data.local.entity.UserEntity
import com.press.pdfeditor.user.data.remote.dto.UserDto
import com.press.pdfeditor.user.domain.model.User

fun UserDto.toEntity(): UserEntity = UserEntity(
    id = id,
    name = name,
    email = email,
    createdAt = createdAt,
)

fun UserEntity.toDomain(): User = User(
    id = id,
    name = name,
    email = email,
    createdAt = createdAt,
)

fun User.toDto(): UserDto = UserDto(
    id = id,
    name = name,
    email = email,
    createdAt = createdAt,
)

fun User.toEntity(): UserEntity = UserEntity(
    id = id,
    name = name,
    email = email,
    createdAt = createdAt,
)
