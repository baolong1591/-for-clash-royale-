package com.dongyaowei.cardlibrary.data

import android.content.Context
import androidx.room.Room
import com.dongyaowei.cardlibrary.scrape.PageParser
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun providePageParser(): PageParser = PageParser()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ReportDatabase =
        Room.databaseBuilder(
            context,
            ReportDatabase::class.java,
            "card-library.db",
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()

    @Provides
    fun provideReportCacheDao(database: ReportDatabase): ReportCacheDao =
        database.reportCacheDao()
}
