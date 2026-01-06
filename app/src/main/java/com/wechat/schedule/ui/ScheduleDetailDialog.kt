package com.wechat.schedule.ui

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.wechat.schedule.model.Schedule
import java.text.SimpleDateFormat
import java.util.*

/**
 * 日程详情对话框
 */
object ScheduleDetailDialog {
    
    private val dateFormat = SimpleDateFormat("yyyy年MM月dd日 HH:mm", Locale.CHINA)
    
    fun show(context: Context, schedule: Schedule) {
        val message = buildString {
            append("标题: ${schedule.title}\n\n")
            
            if (!schedule.description.isNullOrEmpty()) {
                append("描述: ${schedule.description}\n\n")
            }
            
            append("时间: ${dateFormat.format(Date(schedule.startTime))}\n")
            
            if (schedule.endTime != null) {
                append("结束: ${dateFormat.format(Date(schedule.endTime))}\n")
            }
            
            append("\n")
            
            if (!schedule.location.isNullOrEmpty()) {
                append("地点: ${schedule.location}\n\n")
            }
            
            append("提醒: 提前${schedule.reminderMinutes}分钟\n\n")
            
            val typeText = when (schedule.type) {
                com.wechat.schedule.model.ScheduleType.MEETING -> "会议"
                com.wechat.schedule.model.ScheduleType.WORK -> "工作任务"
                com.wechat.schedule.model.ScheduleType.PERSONAL -> "个人事务"
                com.wechat.schedule.model.ScheduleType.DEADLINE -> "截止日期"
                com.wechat.schedule.model.ScheduleType.REMINDER -> "提醒事项"
                else -> "其他"
            }
            append("类型: $typeText\n\n")
            
            append("来源: ${schedule.sourceChat}\n")
            
            if (schedule.isAddedToCalendar) {
                append("\n✓ 已添加到系统日历")
            }
            
            if (schedule.hasAlarm) {
                append("\n✓ 已设置闹钟提醒")
            }
        }
        
        MaterialAlertDialogBuilder(context)
            .setTitle("日程详情")
            .setMessage(message)
            .setPositiveButton("确定", null)
            .show()
    }
}

