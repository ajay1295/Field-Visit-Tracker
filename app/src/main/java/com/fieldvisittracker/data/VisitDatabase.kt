package com.fieldvisittracker.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

class VisitConverters {
    @TypeConverter fun outcome(value: String) = VisitOutcome.valueOf(value)
    @TypeConverter fun outcome(value: VisitOutcome) = value.name
    @TypeConverter fun status(value: String) = SyncStatus.valueOf(value)
    @TypeConverter fun status(value: SyncStatus) = value.name
}

@Dao
interface VisitDao {
    @Query("SELECT * FROM visits WHERE timestamp >= :start AND timestamp < :end ORDER BY timestamp DESC")
    fun observeToday(start: Long, end: Long): Flow<List<Visit>>
    @Query("SELECT * FROM visits WHERE id = :id") suspend fun get(id: String): Visit?
    @Query("SELECT * FROM visits WHERE status IN ('PENDING','FAILED') ORDER BY timestamp") suspend fun pending(): List<Visit>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(visit: Visit)
    @Update suspend fun update(visit: Visit)
    @Query("UPDATE visits SET status = :status WHERE id = :id") suspend fun setStatus(id: String, status: SyncStatus)
}

@Database(entities = [Visit::class], version = 2, exportSchema = false)
@TypeConverters(VisitConverters::class)
abstract class VisitDatabase : RoomDatabase() {
    abstract fun visitDao(): VisitDao
    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE visits ADD COLUMN photoPath TEXT")
            }
        }
    }
}
