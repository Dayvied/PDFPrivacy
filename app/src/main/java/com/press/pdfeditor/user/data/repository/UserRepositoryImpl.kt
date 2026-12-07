package com.press.pdfeditor.user.data.repository

import com.press.pdfeditor.core.util.suspendRunCatching
import com.press.pdfeditor.user.data.local.dao.UserDao
import com.press.pdfeditor.user.data.mapper.toDomain
import com.press.pdfeditor.user.data.mapper.toDto
import com.press.pdfeditor.user.data.mapper.toEntity
import com.press.pdfeditor.user.data.remote.api.UserApi
import com.press.pdfeditor.user.domain.model.User
import com.press.pdfeditor.user.domain.repository.UserRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Offline-first: the UI observes Room; network calls write through to Room. */
class UserRepositoryImpl @Inject constructor(
    private val api: UserApi,
    private val dao: UserDao,
) : UserRepository {

    override fun observeAll(): Flow<List<User>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<User?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun refresh(): Result<Unit> = suspendRunCatching {
        val remote = api.getAll()
        dao.replaceAll(remote.map { it.toEntity() })
    }

    override suspend fun create(item: User): Result<Unit> = suspendRunCatching {
        val saved = api.create(item.toDto())
        dao.upsert(saved.toEntity())
    }

    override suspend fun update(item: User): Result<Unit> = suspendRunCatching {
        val saved = api.update(item.id, item.toDto())
        dao.upsert(saved.toEntity())
    }

    override suspend fun delete(id: Long): Result<Unit> = suspendRunCatching {
        api.delete(id)
        dao.deleteById(id)
    }
}
