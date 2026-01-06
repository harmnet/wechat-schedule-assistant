package com.wechat.schedule.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.wechat.schedule.R
import com.wechat.schedule.ai.AIParser
import com.wechat.schedule.model.Schedule
import com.wechat.schedule.model.database.AppDatabase
import com.wechat.schedule.utils.AlarmUtils
import com.wechat.schedule.utils.CalendarUtils
import com.wechat.schedule.utils.NotificationUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 日程处理服务 - 使用AI解析消息并添加到日历
 */
class ScheduleService : Service() {
    
    private val TAG = "ScheduleService"
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private lateinit var database: AppDatabase
    private lateinit var aiParser: AIParser
    private val gson = Gson()
    
    companion object {
        const val ACTION_PROCESS_MESSAGE = "com.wechat.schedule.action.PROCESS_MESSAGE"
        const val EXTRA_MESSAGE_ID = "message_id"
        
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "schedule_service"
    }
    
    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        aiParser = AIParser()
        
        // 创建前台服务通知
        startForeground(NOTIFICATION_ID, createNotification())
        
        // 启动时清理重复日程
        serviceScope.launch {
            try {
                val deletedCount = database.scheduleDao().deleteDuplicateSchedules()
                if (deletedCount > 0) {
                    Log.d(TAG, "✅ 已清理 $deletedCount 条重复日程")
                }
            } catch (e: Exception) {
                Log.e(TAG, "清理重复日程失败", e)
            }
        }
        
        Log.d(TAG, "日程服务已创建")
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PROCESS_MESSAGE -> {
                val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, -1)
                if (messageId != -1L) {
                    processMessage(messageId)
                }
            }
        }
        
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    /**
     * 处理消息
     */
    private fun processMessage(messageId: Long) {
        serviceScope.launch {
            try {
                Log.d(TAG, "开始处理消息: $messageId")
                
                // 获取消息
                val message = database.chatMessageDao().getMessageById(messageId)
                if (message == null) {
                    Log.e(TAG, "❌ 消息不存在: $messageId")
                    return@launch
                }
                
                Log.d(TAG, "消息内容: ${message.content}, 已处理: ${message.isProcessed}")
                
                // 检查是否已处理
                if (message.isProcessed) {
                    Log.e(TAG, "========== 消息已处理过，跳过: $messageId ==========")
                    return@launch
                }
                
                // 使用AI解析消息
                val aiResult = aiParser.parseMessage(message.content)
                
                // 保存AI结果
                val updatedMessage = message.copy(
                    isProcessed = true,
                    isSchedule = aiResult.success,
                    aiResult = gson.toJson(aiResult)
                )
                database.chatMessageDao().updateMessage(updatedMessage)
                
                // 如果识别为日程，创建日程并添加到日历
                if (aiResult.success && aiResult.startTime != null) {
                    createSchedule(messageId, message.chatTitle, aiResult)
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "处理消息失败: $messageId", e)
            }
        }
    }
    
    /**
     * 创建日程
     */
    private suspend fun createSchedule(
        messageId: Long,
        sourceChat: String,
        aiResult: com.wechat.schedule.model.AIParseResult
    ) {
        try {
            // 检查是否已经为此消息创建过日程
            val existingSchedule = database.scheduleDao().getScheduleByMessageId(messageId)
            if (existingSchedule != null) {
                Log.w(TAG, "========== 消息已经创建过日程，跳过: messageId=$messageId, scheduleId=${existingSchedule.id} ==========")
                return
            }
            
            // 创建日程对象
            val schedule = Schedule(
                title = aiResult.title ?: "未命名日程",
                description = aiResult.description,
                startTime = aiResult.startTime!!,
                endTime = aiResult.endTime,
                location = aiResult.location,
                sourceMessageId = messageId,
                sourceChat = sourceChat,
                type = aiResult.type
            )
            
            Log.d(TAG, "准备创建日程: ${schedule.title}, 时间: ${schedule.getFormattedStartTime()}")
            
            // 保存到数据库
            val scheduleId = database.scheduleDao().insertSchedule(schedule)
            val savedSchedule = schedule.copy(id = scheduleId)
            
            Log.d(TAG, "✅ 日程已创建: $scheduleId - ${schedule.title}")
            
            // 添加到系统日历
            val eventId = CalendarUtils.addScheduleToCalendar(this, savedSchedule)
            if (eventId != null) {
                // 更新日程，记录日历事件ID
                val updatedSchedule = savedSchedule.copy(
                    isAddedToCalendar = true,
                    calendarEventId = eventId
                )
                database.scheduleDao().updateSchedule(updatedSchedule)
                
                Log.d(TAG, "日程已添加到日历: $eventId")
                
                // 检查精确闹钟权限
                if (!AlarmUtils.canScheduleExactAlarms(this)) {
                    Log.w(TAG, "⚠️ 没有精确闹钟权限，闹钟可能无法准时触发")
                }
                
                // 设置闹钟
                Log.d(TAG, "准备设置闹钟，日程时间: ${updatedSchedule.getFormattedStartTime()}, 提前${updatedSchedule.reminderMinutes}分钟")
                val alarmId = AlarmUtils.setAlarm(this, updatedSchedule)
                if (alarmId != null) {
                    val finalSchedule = updatedSchedule.copy(
                        hasAlarm = true,
                        alarmId = alarmId
                    )
                    database.scheduleDao().updateSchedule(finalSchedule)
                    Log.d(TAG, "✅ 闹钟已设置成功: ID=$alarmId, 触发时间戳=${updatedSchedule.getReminderTimestamp()}")
                } else {
                    Log.e(TAG, "❌ 闹钟设置失败！")
                }
            } else {
                Log.e(TAG, "⚠️ 日程未添加到系统日历")
            }
            
            // 无论日历是否添加成功，都显示通知告知用户
            Log.d(TAG, "准备显示新日程通知...")
            NotificationUtils.showNewScheduleNotification(
                this,
                scheduleId,
                schedule.title,
                schedule.description,
                schedule.getFormattedStartTime(),
                schedule.location
            )
            
            // 更新消息，关联日程ID
            val message = database.chatMessageDao().getMessageById(messageId)
            message?.let {
                val updatedMessage = it.copy(scheduleId = scheduleId)
                database.chatMessageDao().updateMessage(updatedMessage)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "创建日程失败", e)
        }
    }
    
    /**
     * 创建前台服务通知
     */
    private fun createNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "日程服务",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "后台处理日程信息"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("微信日程助手")
            .setContentText("正在监听微信消息...")
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        Log.d(TAG, "日程服务已销毁")
    }
}

