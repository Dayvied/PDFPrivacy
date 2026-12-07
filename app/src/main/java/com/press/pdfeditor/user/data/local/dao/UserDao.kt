package com.press.pdfeditor.user.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.press.pdfeditor.user.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UserDao {

    @Query("SELECT * FROM users")
    abstract fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    abstract fun observeById(id: Long): Flow<UserEntity?>

    @Upsert
    abstract suspend fun upsert(item: UserEntity)

    @Upsert
    abstract suspend fun upsertAll(items: List<UserEntity>)

    @Query("DELETE FROM users WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("DELETE FROM users")
    abstract suspend fun clear()

    @Transaction
    open suspend fun replaceAll(items: List<UserEntity>) {
        clear()
        upsertAll(items)
    }
}
