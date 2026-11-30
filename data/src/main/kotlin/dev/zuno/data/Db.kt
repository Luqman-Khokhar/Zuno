package dev.zuno.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Insert

@Entity(tableName = "day")
data class DayEntity(
    @PrimaryKey val epochDay: Long,
    val totalMs: Long,
    val goalMin: Int,
    val earlyNight: Boolean,
)

@Dao
interface DayDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(d: DayEntity)

    @Query("SELECT * FROM day ORDER BY epochDay")
    suspend fun all(): List<DayEntity>

    @Query("SELECT MAX(epochDay) FROM day")
    suspend fun lastClosed(): Long?
}

// Bump version + add a Migration (never destructive) whenever the schema changes; schemas/ is committed.
@Database(entities = [DayEntity::class], version = 1, exportSchema = true)
abstract class ZunoDb : RoomDatabase() {
    abstract fun days(): DayDao

    companion object {
        @Volatile private var inst: ZunoDb? = null

        fun get(ctx: Context): ZunoDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, ZunoDb::class.java, "zuno.db").build().also { inst = it }
        }
    }
}
