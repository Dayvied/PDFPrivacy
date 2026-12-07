package com.press.pdfeditor.user.di

import com.example.app.core.database.AppDatabase
import com.press.pdfeditor.user.data.local.dao.UserDao
import com.press.pdfeditor.user.data.remote.api.UserApi
import com.press.pdfeditor.user.data.repository.UserRepositoryImpl
import com.press.pdfeditor.user.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class UserModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    companion object {
        @Provides
        @Singleton
        fun provideUserApi(retrofit: Retrofit): UserApi =
            retrofit.create(UserApi::class.java)

        @Provides
        fun provideUserDao(db: AppDatabase): UserDao = db.userDao()
    }
}
