package com.press.pdfeditor.data.repository

import com.press.pdfeditor.data.remote.model.UserDto
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    /**
     * Returns a Flow stream of users from the local Room database (single source of truth).
     */
    fun getUsers(): Flow<List<UserDto>>

    /**
     * Returns a Flow stream of a specific user by ID.
     */
    fun getUserById(id: Long): Flow<UserDto?>

    /**
     * Refreshes local storage by fetching the latest user list from the remote API.
     */
    suspend fun refreshUsers()

    /**
     * Fetches a single user from network and updates local DB cache.
     */
    suspend fun fetchUserById(id: Long)

    /**
     * Creates a new user via API and caches it locally.
     */
    suspend fun createUser(user: UserDto): UserDto

    /**
     * Deletes a user by ID remotely and locally.
     */
    suspend fun deleteUser(id: Long)
}
