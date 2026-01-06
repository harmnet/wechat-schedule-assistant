package com.wechat.schedule.model.database

import androidx.lifecycle.LiveData
import androidx.room.*
import com.wechat.schedule.model.Schedule

/**
 * 日程数据访问对象
 */
@Dao
interface ScheduleDao {
    
    @Query("SELECT * FROM schedules ORDER BY startTime ASC")
    fun getAllSchedules(): LiveData<List<Schedule>>
    
    @Query("SELECT * FROM schedules WHERE startTime >= :fromTime ORDER BY startTime ASC")
    fun getUpcomingSchedules(fromTime: Long = System.currentTimeMillis()): LiveData<List<Schedule>>
    
    @Query("SELECT * FROM schedules WHERE isCompleted = 0 AND startTime >= :fromTime ORDER BY startTime ASC")
    fun getActiveSchedules(fromTime: Long = System.currentTimeMillis()): LiveData<List<Schedule>>
    
    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getScheduleById(id: Long): Schedule?
    
    @Query("SELECT * FROM schedules WHERE sourceMessageId = :messageId")
    suspend fun getScheduleByMessageId(messageId: Long): Schedule?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: Schedule): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<Schedule>)
    
    @Update
    suspend fun updateSchedule(schedule: Schedule)
    
    @Delete
    suspend fun deleteSchedule(schedule: Schedule)
    
    @Query("DELETE FROM schedules WHERE isCompleted = 1 AND startTime < :timestamp")
    suspend fun deleteOldCompletedSchedules(timestamp: Long)
    
    @Query("DELETE FROM schedules")
    suspend fun deleteAllSchedules()
    
    @Query("""
        DELETE FROM schedules 
        WHERE id NOT IN (
            SELECT MIN(id) 
            FROM schedules 
            GROUP BY title, startTime, location
        )
    """)
    suspend fun deleteDuplicateSchedules(): Int
}

