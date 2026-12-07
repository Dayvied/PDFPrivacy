package com.press.pdfeditor.profile.data.repository

import com.press.pdfeditor.core.util.suspendRunCatching
import com.press.pdfeditor.profile.data.local.dao.ProfileDao
import com.press.pdfeditor.profile.data.mapper.toDomain
import com.press.pdfeditor.profile.data.mapper.toDto
import com.press.pdfeditor.profile.data.mapper.toEntity
import com.press.pdfeditor.profile.data.remote.api.ProfileApi
import com.press.pdfeditor.profile.domain.model.Profile
import com.press.pdfeditor.profile.domain.repository.ProfileRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Offline-first: the UI observes Room; network calls write through to Room. */
class ProfileRepositoryImpl @Inject constructor(
    private val api: ProfileApi,
    private val dao: ProfileDao,
) : ProfileRepository {

    override fun observeAll(): Flow<List<Profile>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<Profile?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun refresh(): Result<Unit> = suspendRunCatching {
        val remote = api.getAll()
        dao.replaceAll(remote.map { it.toEntity() })
    }

    override suspend fun create(item: Profile): Result<Unit> = suspendRunCatching {
        val saved = api.create(item.toDto())
        dao.upsert(saved.toEntity())
    }

    override suspend fun update(item: Profile): Result<Unit> = suspendRunCatching {
        val saved = api.update(item.id, item.toDto())
        dao.upsert(saved.toEntity())
    }

    override suspend fun delete(id: Long): Result<Unit> = suspendRunCatching {
        api.delete(id)
        dao.deleteById(id)
    }
}
