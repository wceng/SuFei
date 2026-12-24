package dev.wceng.sufei.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.wceng.sufei.data.local.room.AppDatabase
import dev.wceng.sufei.data.local.room.PoemDao
import dev.wceng.sufei.data.local.room.PoemDraftDao
import dev.wceng.sufei.data.local.room.PoetDao
import dev.wceng.sufei.data.local.room.ReadingHistoryDao
import dev.wceng.sufei.data.local.room.TagDao
import dev.wceng.sufei.data.local.room.TuneDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "sufei.db"
        ).addMigrations(
            AppDatabase.MIGRATION_1_2, 
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_12_13
        )
            .build()
    }

    @Provides
    fun providePoemDao(database: AppDatabase): PoemDao {
        return database.poemDao()
    }

    @Provides
    fun providePoemDraftDao(database: AppDatabase): PoemDraftDao {
        return database.poemDraftDao()
    }

    @Provides
    fun providePoetDao(database: AppDatabase): PoetDao {
        return database.poetDao()
    }

    @Provides
    fun provideTagDao(database: AppDatabase): TagDao {
        return database.tagDao()
    }

    @Provides
    fun provideTuneDao(database: AppDatabase): TuneDao {
        return database.tuneDao()
    }

    @Provides
    fun provideReadingHistoryDao(database: AppDatabase): ReadingHistoryDao {
        return database.readingHistoryDao()
    }
}
