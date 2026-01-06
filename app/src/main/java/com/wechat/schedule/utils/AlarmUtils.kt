package com.wechat.schedule.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.wechat.schedule.model.Schedule
import com.wechat.schedule.receiver.AlarmReceiver

/**
 * 闹钟工具类 - 管理系统闹钟
 */
object AlarmUtils {
    
    private const val TAG = "AlarmUtils"
    
    /**
     * 检查是否可以设置精确闹钟
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            return alarmManager.canScheduleExactAlarms()
        }
        return true
    }
    
    /**
     * 为日程设置闹钟
     */
    fun setAlarm(context: Context, schedule: Schedule): Int? {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            
            // 生成唯一的闹钟ID
            val alarmId = schedule.id.toInt()
            
            // 创建Intent
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_ALARM
                putExtra(AlarmReceiver.EXTRA_SCHEDULE_ID, schedule.id)
                putExtra(AlarmReceiver.EXTRA_SCHEDULE_TITLE, schedule.title)
                putExtra(AlarmReceiver.EXTRA_SCHEDULE_DESCRIPTION, schedule.description)
                putExtra(AlarmReceiver.EXTRA_SCHEDULE_TIME, schedule.startTime)
            }
            
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            // 计算闹钟触发时间
            val triggerTime = schedule.getReminderTimestamp()
            
            // 检查时间是否已过
            if (triggerTime <= System.currentTimeMillis()) {
                Log.w(TAG, "闹钟时间已过: ${schedule.getFormattedStartTime()}")
                return null
            }
            
            // 设置闹钟
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                } else {
                    // 如果无法设置精确闹钟，使用普通闹钟
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
            
            Log.d(TAG, "闹钟已设置: ID=$alarmId, 时间=${schedule.getFormattedStartTime()}, 提前${schedule.reminderMinutes}分钟")
            return alarmId
            
        } catch (e: Exception) {
            Log.e(TAG, "设置闹钟失败", e)
            return null
        }
    }
    
    /**
     * 取消闹钟
     */
    fun cancelAlarm(context: Context, alarmId: Int): Boolean {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            
            val intent = Intent(context, AlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            
            Log.d(TAG, "闹钟已取消: ID=$alarmId")
            return true
            
        } catch (e: Exception) {
            Log.e(TAG, "取消闹钟失败", e)
            return false
        }
    }
    
    /**
     * 更新闹钟
     */
    fun updateAlarm(context: Context, schedule: Schedule): Int? {
        // 先取消旧闹钟
        schedule.alarmId?.let { cancelAlarm(context, it) }
        
        // 设置新闹钟
        return setAlarm(context, schedule)
    }
}

