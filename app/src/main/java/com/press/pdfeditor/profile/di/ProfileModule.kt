package com.press.pdfeditor.profile.di

import com.example.app.core.database.AppDatabase
import com.press.pdfeditor.profile.data.local.dao.ProfileDao
import com.press.pdfeditor.profile.data.remote.api.ProfileApi
import com.press.pdfeditor.profile.data.repository.ProfileRepositoryImpl
import com.press.pdfeditor.profile.domain.repository.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import retrofit2.Retrofit

@Module
@InstallIn(SingletonComponent::class)
abstract class ProfileModule {

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    companion object {
        @Provides
        @Singleton
        fun provideProfileApi(retrofit: Retrofit): ProfileApi =
            retrofit.create(ProfileApi::class.java)

        @Provides
        fun provideProfileDao(db: AppDatabase): ProfileDao = db.profileDao()
    }
}
