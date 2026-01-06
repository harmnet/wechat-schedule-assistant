package com.wechat.schedule.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

/**
 * 日程数据模型
 */
@Entity(tableName = "schedules")
data class Schedule(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 日程标题
    val title: String,
    
    // 日程描述
    val description: String? = null,
    
    // 开始时间
    val startTime: Long,
    
    // 结束时间（可选）
    val endTime: Long? = null,
    
    // 地点
    val location: String? = null,
    
    // 提醒时间（提前多少分钟）
    val reminderMinutes: Int = 15,
    
    // 是否已添加到系统日历
    val isAddedToCalendar: Boolean = false,
    
    // 系统日历事件ID
    val calendarEventId: Long? = null,
    
    // 是否已设置闹钟
    val hasAlarm: Boolean = false,
    
    // 闹钟ID
    val alarmId: Int? = null,
    
    // 来源消息ID
    val sourceMessageId: Long,
    
    // 来源聊天
    val sourceChat: String,
    
    // 创建时间
    val createdAt: Long = System.currentTimeMillis(),
    
    // 是否已完成
    val isCompleted: Boolean = false,
    
    // 日程类型
    val type: ScheduleType = ScheduleType.MEETING
) {
    /**
     * 获取格式化的开始时间
     */
    fun getFormattedStartTime(): String {
        return android.text.format.DateFormat.format("yyyy-MM-dd HH:mm", Date(startTime)).toString()
    }
    
    /**
     * 获取格式化的结束时间
     */
    fun getFormattedEndTime(): String? {
        return endTime?.let {
            android.text.format.DateFormat.format("yyyy-MM-dd HH:mm", Date(it)).toString()
        }
    }
    
    /**
     * 获取提醒时间戳
     */
    fun getReminderTimestamp(): Long {
        return startTime - (reminderMinutes * 60 * 1000)
    }
}

/**
 * 日程类型枚举
 */
enum class ScheduleType {
    MEETING,      // 会议
    WORK,         // 工作任务
    PERSONAL,     // 个人事务
    DEADLINE,     // 截止日期
    REMINDER,     // 提醒事项
    OTHER         // 其他
}

/**
 * AI解析结果
 */
data class AIParseResult(
    val success: Boolean,
    val title: String? = null,
    val description: String? = null,
    val startTime: Long? = null,
    val endTime: Long? = null,
    val location: String? = null,
    val type: ScheduleType = ScheduleType.OTHER,
    val confidence: Float = 0.0f,  // 置信度 0-1
    val error: String? = null
)

