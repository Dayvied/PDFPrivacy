package com.press.pdfeditor.profile.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Long,
    val profileName: String,
    val profileEmail: String?,
    val phoneNo: String?,
    val createdAt: String,
)
