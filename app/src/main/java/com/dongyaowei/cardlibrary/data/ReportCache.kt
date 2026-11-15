package com.dongyaowei.cardlibrary.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "report_cache")
data class ReportCacheEntity(
    @PrimaryKey val playerTag: String,
    val playerName: String,
    val payload: String,
    val queriedAtMillis: Long,
)

@Dao
interface ReportCacheDao {
    @Query("SELECT * FROM report_cache ORDER BY queriedAtMillis DESC")
    fun observeAll(): Flow<List<ReportCacheEntity>>

    @Query("SELECT * FROM report_cache WHERE playerTag = :tag LIMIT 1")
    suspend fun getByTag(tag: String): ReportCacheEntity?

    @Upsert
    suspend fun upsert(entity: ReportCacheEntity)
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE report_cache_new (
                playerTag TEXT NOT NULL PRIMARY KEY,
                playerName TEXT NOT NULL,
                payload TEXT NOT NULL,
                queriedAtMillis INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT INTO report_cache_new(playerTag, playerName, payload, queriedAtMillis)
            SELECT playerTag, playerTag, payload, queriedAtMillis FROM report_cache
            """.trimIndent(),
        )
        db.execSQL("DROP TABLE report_cache")
        db.execSQL("ALTER TABLE report_cache_new RENAME TO report_cache")
    }
}

@Database(
    entities = [ReportCacheEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class ReportDatabase : RoomDatabase() {
    abstract fun reportCacheDao(): ReportCacheDao
}
