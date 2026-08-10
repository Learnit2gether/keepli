package com.keepli.android.di

import com.keepli.android.data.repository.CategoryRepositoryImpl
import com.keepli.android.data.repository.KvRepositoryImpl
import com.keepli.android.domain.repository.CategoryRepository
import com.keepli.android.domain.repository.KvRepository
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
    abstract fun bindKvRepository(
        impl: KvRepositoryImpl
    ): KvRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(
        impl: CategoryRepositoryImpl
    ): CategoryRepository
}
