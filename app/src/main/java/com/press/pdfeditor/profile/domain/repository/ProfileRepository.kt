package com.press.pdfeditor.profile.domain.repository

import com.press.pdfeditor.profile.domain.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeAll(): Flow<List<Profile>>
    fun observeById(id: Long): Flow<Profile?>
    suspend fun refresh(): Result<Unit>
    suspend fun create(item: Profile): Result<Unit>
    suspend fun update(item: Profile): Result<Unit>
    suspend fun delete(id: Long): Result<Unit>
}
