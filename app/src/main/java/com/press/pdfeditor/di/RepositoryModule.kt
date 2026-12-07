package com.press.pdfeditor.di

import com.press.pdfeditor.data.repository.ProductRepository
import com.press.pdfeditor.data.repository.ProductRepositoryImpl
import com.press.pdfeditor.data.repository.UserRepository
import com.press.pdfeditor.data.repository.UserRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindProductRepository(
        productRepositoryImpl: ProductRepositoryImpl
    ): ProductRepository
}
