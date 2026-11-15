package com.dongyaowei.cardlibrary.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Entity(tableName = "report_cache")
data class ReportCacheEntity(
    @PrimaryKey val id: Int = 1,
    val playerTag: String,
    val payload: String,
    val queriedAtMillis: Long,
)

@Dao
interface ReportCacheDao {
    @Query("SELECT * FROM report_cache WHERE id = 1")
    suspend fun get(): ReportCacheEntity?

    @Upsert
    suspend fun upsert(entity: ReportCacheEntity)
}

@Database(
    entities = [ReportCacheEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ReportDatabase : RoomDatabase() {
    abstract fun reportCacheDao(): ReportCacheDao
}
