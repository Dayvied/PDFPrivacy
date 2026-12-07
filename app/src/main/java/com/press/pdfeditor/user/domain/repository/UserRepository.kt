package com.press.pdfeditor.user.domain.repository

import com.press.pdfeditor.user.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun observeAll(): Flow<List<User>>
    fun observeById(id: Long): Flow<User?>
    suspend fun refresh(): Result<Unit>
    suspend fun create(item: User): Result<Unit>
    suspend fun update(item: User): Result<Unit>
    suspend fun delete(id: Long): Result<Unit>
}
