package com.example.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.press.pdfeditor.profile.data.local.dao.ProfileDao
import com.press.pdfeditor.profile.data.local.entity.ProfileEntity
import com.press.pdfeditor.user.data.local.dao.UserDao
import com.press.pdfeditor.user.data.local.entity.UserEntity
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [ProfileEntity::class, UserEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun userDao(): UserDao
}

@Module
@InstallIn(SingletonComponent::class)
object GeneratedDatabaseModule {
    @Provides
    @Singleton
    fun provideGeneratedAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "generated_features.db"
        ).build()
    }
}
