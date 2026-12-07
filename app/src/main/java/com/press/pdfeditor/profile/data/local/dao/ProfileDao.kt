package com.press.pdfeditor.profile.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.press.pdfeditor.profile.data.local.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ProfileDao {

    @Query("SELECT * FROM profile")
    abstract fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profile WHERE id = :id")
    abstract fun observeById(id: Long): Flow<ProfileEntity?>

    @Upsert
    abstract suspend fun upsert(item: ProfileEntity)

    @Upsert
    abstract suspend fun upsertAll(items: List<ProfileEntity>)

    @Query("DELETE FROM profile WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("DELETE FROM profile")
    abstract suspend fun clear()

    @Transaction
    open suspend fun replaceAll(items: List<ProfileEntity>) {
        clear()
        upsertAll(items)
    }
}
