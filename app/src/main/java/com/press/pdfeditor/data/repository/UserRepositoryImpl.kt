package com.press.pdfeditor.data.repository

import com.press.pdfeditor.data.local.dao.UserDao
import com.press.pdfeditor.data.local.entity.UserEntity
import com.press.pdfeditor.data.remote.api.UserApiService
import com.press.pdfeditor.data.remote.model.UserDto
import com.press.pdfeditor.data.remote.model.toDto
import com.press.pdfeditor.data.remote.model.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val apiService: UserApiService,
    private val userDao: UserDao
) : UserRepository {

    override fun getUsers(): Flow<List<UserDto>> {
        return userDao.getAllUsers().map { entities ->
            entities.map(UserEntity::toDto)
        }
    }

    override fun getUserById(id: Long): Flow<UserDto?> {
        return userDao.getUserById(id).map { entity ->
            entity?.toDto()
        }
    }

    override suspend fun refreshUsers() {
        val remoteUsers = apiService.getUsers()
        userDao.clearAll()
        userDao.upsertAll(remoteUsers.map(UserDto::toEntity))
    }

    override suspend fun fetchUserById(id: Long) {
        val remoteUser = apiService.getUserById(id)
        userDao.upsertUser(remoteUser.toEntity())
    }

    override suspend fun createUser(user: UserDto): UserDto {
        val createdUser = apiService.createUser(user)
        userDao.upsertUser(createdUser.toEntity())
        return createdUser
    }

    override suspend fun deleteUser(id: Long) {
        apiService.deleteUser(id)
        userDao.deleteUserById(id)
    }
}
