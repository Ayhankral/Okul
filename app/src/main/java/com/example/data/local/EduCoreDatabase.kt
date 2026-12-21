package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_grades")
data class CachedGradeEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val studentName: String,
    val studentNumber: String,
    val subjectName: String,
    val termName: String,
    val academicYear: String,
    val gradeType: String,
    val score: Double,
    val weightPercent: Double,
    val weeklyHours: Long,
    val note: String,
    val cachedAtMs: Long,
)

@Entity(tableName = "cached_attendance")
data class CachedAttendanceEntity(
    @PrimaryKey val id: String,
    val ownerKey: String,
    val studentName: String,
    val dateKey: String,
    val status: String,
    val durationDays: Double,
    val reason: String,
    val cachedAtMs: Long,
)

@Entity(tableName = "cached_timetable")
data class CachedTimetableEntity(
    @PrimaryKey val id: String,
    val classId: String,
    val className: String,
    val dayOfWeek: Long,
    val period: Long,
    val startTime: String,
    val endTime: String,
    val subjectName: String,
    val teacherName: String,
    val classroom: String,
    val changedNotice: String,
    val cachedAtMs: Long,
)

@Entity(tableName = "cached_announcements")
data class CachedAnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val authorName: String,
    val audienceLabel: String,
    val priority: String,
    val cachedAtMs: Long,
)

@Dao
interface EduCoreCacheDao {
    @Query("SELECT * FROM cached_grades WHERE ownerKey = :ownerKey ORDER BY subjectName ASC")
    fun observeGrades(ownerKey: String): Flow<List<CachedGradeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGrades(items: List<CachedGradeEntity>)

    @Query("DELETE FROM cached_grades WHERE ownerKey = :ownerKey")
    suspend fun clearGrades(ownerKey: String)

    @Query("SELECT * FROM cached_attendance WHERE ownerKey = :ownerKey ORDER BY dateKey DESC")
    fun observeAttendance(ownerKey: String): Flow<List<CachedAttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(items: List<CachedAttendanceEntity>)

    @Query("DELETE FROM cached_attendance WHERE ownerKey = :ownerKey")
    suspend fun clearAttendance(ownerKey: String)

    @Query("SELECT * FROM cached_timetable ORDER BY dayOfWeek ASC, period ASC")
    fun observeTimetable(): Flow<List<CachedTimetableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimetable(items: List<CachedTimetableEntity>)

    @Query("SELECT * FROM cached_announcements ORDER BY cachedAtMs DESC")
    fun observeAnnouncements(): Flow<List<CachedAnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncements(items: List<CachedAnnouncementEntity>)

    @Query("DELETE FROM cached_grades")
    suspend fun wipeGrades()

    @Query("DELETE FROM cached_attendance")
    suspend fun wipeAttendance()

    @Query("DELETE FROM cached_timetable")
    suspend fun wipeTimetable()

    @Query("DELETE FROM cached_announcements")
    suspend fun wipeAnnouncements()
}

@Database(
    entities = [
        CachedGradeEntity::class,
        CachedAttendanceEntity::class,
        CachedTimetableEntity::class,
        CachedAnnouncementEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class EduCoreDatabase : RoomDatabase() {
    abstract fun cacheDao(): EduCoreCacheDao

    companion object {
        @Volatile
        private var INSTANCE: EduCoreDatabase? = null

        fun getInstance(context: Context): EduCoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EduCoreDatabase::class.java,
                    "educore_ultra_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
