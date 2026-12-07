package com.press.pdfeditor.profile.data.mapper

import com.press.pdfeditor.profile.data.local.entity.ProfileEntity
import com.press.pdfeditor.profile.data.remote.dto.ProfileDto
import com.press.pdfeditor.profile.domain.model.Profile

fun ProfileDto.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    profileName = profileName,
    profileEmail = profileEmail,
    phoneNo = phoneNo,
    createdAt = createdAt,
)

fun ProfileEntity.toDomain(): Profile = Profile(
    id = id,
    profileName = profileName,
    profileEmail = profileEmail,
    phoneNo = phoneNo,
    createdAt = createdAt,
)

fun Profile.toDto(): ProfileDto = ProfileDto(
    id = id,
    profileName = profileName,
    profileEmail = profileEmail,
    phoneNo = phoneNo,
    createdAt = createdAt,
)

fun Profile.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    profileName = profileName,
    profileEmail = profileEmail,
    phoneNo = phoneNo,
    createdAt = createdAt,
)
