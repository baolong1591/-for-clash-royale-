package com.dongyaowei.cardlibrary.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "report_cache")
data class ReportCacheEntity(
    @PrimaryKey val playerTag: String,
    val playerName: String,
    val payload: String,
    val queriedAtMillis: Long,
    @ColumnInfo(defaultValue = "0") val commonWildcards: Int = 0,
    @ColumnInfo(defaultValue = "0") val rareWildcards: Int = 0,
    @ColumnInfo(defaultValue = "0") val epicWildcards: Int = 0,
    @ColumnInfo(defaultValue = "0") val legendaryWildcards: Int = 0,
    @ColumnInfo(defaultValue = "0") val championWildcards: Int = 0,
)

@Entity(tableName = "report_history", primaryKeys = ["playerTag", "queriedAtMillis"])
data class HistoricalReport(val playerTag: String, val queriedAtMillis: Long, val payload: String)

@Dao
interface ReportCacheDao {
    @Query("SELECT * FROM report_cache ORDER BY queriedAtMillis DESC")
    fun observeAll(): Flow<List<ReportCacheEntity>>

    @Query("SELECT * FROM report_cache WHERE playerTag = :tag LIMIT 1")
    suspend fun getByTag(tag: String): ReportCacheEntity?

    @Query("SELECT payload FROM report_history WHERE playerTag = :tag AND queriedAtMillis < :before ORDER BY queriedAtMillis")
    suspend fun history(tag: String, before: Long): List<String>

    @Query("""INSERT OR IGNORE INTO report_history(playerTag, queriedAtMillis, payload)
        SELECT playerTag, queriedAtMillis, payload FROM report_cache WHERE playerTag = :tag""")
    suspend fun archive(tag: String)

    @Transaction
    suspend fun replaceReport(entity: ReportCacheEntity) {
        archive(entity.playerTag)
        upsert(entity)
    }

    @Upsert
    suspend fun upsert(entity: ReportCacheEntity)

    @Query(
        """
        UPDATE report_cache SET
            commonWildcards = :common,
            rareWildcards = :rare,
            epicWildcards = :epic,
            legendaryWildcards = :legendary,
            championWildcards = :champion
        WHERE playerTag = :tag
        """,
    )
    suspend fun updateWildcards(
        tag: String,
        common: Int,
        rare: Int,
        epic: Int,
        legendary: Int,
        champion: Int,
    ): Int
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

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE report_cache ADD COLUMN commonWildcards INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE report_cache ADD COLUMN rareWildcards INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE report_cache ADD COLUMN epicWildcards INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE report_cache ADD COLUMN legendaryWildcards INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "ALTER TABLE report_cache ADD COLUMN championWildcards INTEGER NOT NULL DEFAULT 0",
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE report_history (
            playerTag TEXT NOT NULL, queriedAtMillis INTEGER NOT NULL,
            payload TEXT NOT NULL, PRIMARY KEY(playerTag, queriedAtMillis))""")
    }
}

@Database(
    entities = [ReportCacheEntity::class, HistoricalReport::class],
    version = 4,
    exportSchema = false,
)
abstract class ReportDatabase : RoomDatabase() {
    abstract fun reportCacheDao(): ReportCacheDao
}
