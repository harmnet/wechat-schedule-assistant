package com.wechat.schedule.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.wechat.schedule.utils.NotificationUtils

/**
 * 闹钟接收器 - 处理闹钟触发
 */
class AlarmReceiver : BroadcastReceiver() {
    
    companion object {
        const val ACTION_ALARM = "com.wechat.schedule.action.ALARM"
        const val EXTRA_SCHEDULE_ID = "schedule_id"
        const val EXTRA_SCHEDULE_TITLE = "schedule_title"
        const val EXTRA_SCHEDULE_DESCRIPTION = "schedule_description"
        const val EXTRA_SCHEDULE_TIME = "schedule_time"
        
        private const val TAG = "AlarmReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ALARM) return
        
        try {
            val scheduleId = intent.getLongExtra(EXTRA_SCHEDULE_ID, -1)
            val title = intent.getStringExtra(EXTRA_SCHEDULE_TITLE) ?: "日程提醒"
            val description = intent.getStringExtra(EXTRA_SCHEDULE_DESCRIPTION)
            val time = intent.getLongExtra(EXTRA_SCHEDULE_TIME, System.currentTimeMillis())
            
            Log.d(TAG, "闹钟触发: $scheduleId - $title")
            
            // 显示提醒通知
            NotificationUtils.showReminderNotification(
                context,
                scheduleId,
                title,
                description,
                time
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "处理闹钟失败", e)
        }
    }
}

