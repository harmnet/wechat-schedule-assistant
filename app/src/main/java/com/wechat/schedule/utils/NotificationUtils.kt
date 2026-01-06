package com.wechat.schedule.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.wechat.schedule.R
import com.wechat.schedule.ui.MainActivity

/**
 * 通知工具类
 */
object NotificationUtils {
    
    private const val CHANNEL_ID_SCHEDULE = "schedule_channel"
    private const val CHANNEL_ID_REMINDER = "reminder_channel"
    
    private const val TAG = "NotificationUtils"
    
    /**
     * 创建通知渠道
     */
    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // 默认通知音
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()
            
            // 日程识别通知渠道 - 提高重要性以确保显示
            val scheduleChannel = NotificationChannel(
                CHANNEL_ID_SCHEDULE,
                "日程识别",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "从微信消息中识别出新的日程安排时显示通知"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                enableLights(true)
                lightColor = android.graphics.Color.GREEN
                setSound(defaultSoundUri, audioAttributes)
                setShowBadge(true)
            }
            
            // 提醒通知渠道
            val reminderChannel = NotificationChannel(
                CHANNEL_ID_REMINDER,
                "日程提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "日程开始前的提醒通知"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                enableLights(true)
                lightColor = android.graphics.Color.BLUE
                setSound(defaultSoundUri, audioAttributes)
                setShowBadge(true)
            }
            
            notificationManager.createNotificationChannel(scheduleChannel)
            notificationManager.createNotificationChannel(reminderChannel)
        }
    }
    
    /**
     * 显示新日程通知（简化版，向后兼容）
     */
    fun showNewScheduleNotification(
        context: Context,
        scheduleId: Long,
        title: String,
        description: String?
    ) {
        showNewScheduleNotification(context, scheduleId, title, description, null, null)
    }
    
    /**
     * 显示新日程通知（增强版）
     */
    fun showNewScheduleNotification(
        context: Context,
        scheduleId: Long,
        title: String,
        description: String?,
        time: String?,
        location: String?
    ) {
        android.util.Log.d(TAG, "========== 显示新日程通知 ==========")
        android.util.Log.d(TAG, "日程ID: $scheduleId")
        android.util.Log.d(TAG, "标题: $title")
        android.util.Log.d(TAG, "描述: $description")
        android.util.Log.d(TAG, "时间: $time")
        android.util.Log.d(TAG, "地点: $location")
        
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("schedule_id", scheduleId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // 构建详细内容
        val contentText = buildString {
            if (time != null) append("⏰ $time")
            if (location != null) {
                if (isNotEmpty()) append("\n")
                append("📍 $location")
            }
            if (description != null && description != title) {
                if (isNotEmpty()) append("\n")
                append("📝 $description")
            }
        }
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SCHEDULE)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle("✅ 已识别新日程")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle()
                .setBigContentTitle("✅ 已识别新日程: $title")
                .bigText(contentText.ifEmpty { title }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setColor(0xFF1890FF.toInt()) // 科技蓝色
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .build()
        
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(scheduleId.toInt(), notification)
        
        android.util.Log.d(TAG, "✅ 通知已发送")
    }
    
    /**
     * 显示日程提醒通知（增强版）
     */
    fun showReminderNotification(
        context: Context,
        scheduleId: Long,
        title: String,
        description: String?,
        time: Long,
        location: String? = null
    ) {
        android.util.Log.d(TAG, "========== 显示日程提醒通知 ==========")
        android.util.Log.d(TAG, "日程ID: $scheduleId")
        android.util.Log.d(TAG, "标题: $title")
        
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("schedule_id", scheduleId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            10000 + scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val timeStr = android.text.format.DateFormat.format("HH:mm", time).toString()
        
        // 构建详细内容
        val contentText = buildString {
            append("⏰ $timeStr")
            if (location != null) {
                append("\n📍 $location")
            }
            if (description != null && description != title) {
                append("\n📝 $description")
            }
        }
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_REMINDER)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("🔔 日程提醒")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle()
                .setBigContentTitle("🔔 日程提醒: $title")
                .bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .setColor(0xFF1890FF.toInt()) // 科技蓝色
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setOngoing(false)
            .setFullScreenIntent(pendingIntent, true) // 全屏提醒
            .build()
        
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(10000 + scheduleId.toInt(), notification)
        
        android.util.Log.d(TAG, "✅ 提醒通知已发送")
    }
}

