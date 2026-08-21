package com.keepli.android.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.keepli.android.data.local.CategoryDao
import com.keepli.android.data.local.CategoryEntity
import com.keepli.android.data.local.KeepliDatabase
import com.keepli.android.data.local.KvDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideKeepliDatabase(
        @ApplicationContext context: Context,
        categoryDaoProvider: Provider<CategoryDao>
    ): KeepliDatabase {
        return Room.databaseBuilder(
            context,
            KeepliDatabase::class.java,
            "keepli_db"
        ).fallbackToDestructiveMigration(dropAllTables = true)
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val defaultCategories = listOf(
                        CategoryEntity(id = "cat_gen", name = "General", isDefault = true),
                        CategoryEntity(id = "cat_pers", name = "Personal", isDefault = false),
                        CategoryEntity(id = "cat_work", name = "Work", isDefault = false),
                        CategoryEntity(id = "cat_pass", name = "Passwords", isDefault = false),
                        CategoryEntity(id = "cat_fin", name = "Finance", isDefault = false)
                    )
                    categoryDaoProvider.get().insertCategories(defaultCategories)
                }
            }
        }).build()
    }

    @Provides
    fun provideKvDao(database: KeepliDatabase): KvDao = database.kvDao()

    @Provides
    fun provideCategoryDao(database: KeepliDatabase): CategoryDao = database.categoryDao()
}
