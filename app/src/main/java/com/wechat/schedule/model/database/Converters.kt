package com.wechat.schedule.model.database

import androidx.room.TypeConverter
import com.wechat.schedule.model.ScheduleType

/**
 * Room类型转换器
 */
class Converters {
    
    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String {
        return value.name
    }
    
    @TypeConverter
    fun toScheduleType(value: String): ScheduleType {
        return try {
            ScheduleType.valueOf(value)
        } catch (e: IllegalArgumentException) {
            ScheduleType.OTHER
        }
    }
}

