package com.wechat.schedule.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.wechat.schedule.model.ChatMessage
import com.wechat.schedule.model.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 微信通知监听服务 - 专门监听微信通知栏消息
 * 这比无障碍服务更可靠，因为微信8.0+版本限制了无障碍访问
 */
class WeChatNotificationService : NotificationListenerService() {
    
    private val TAG = "WeChatNotification"
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private lateinit var database: AppDatabase
    private var lastMessageContent = ""
    private var lastMessageTime = 0L
    
    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        Log.e(TAG, "========== 通知监听服务已创建 ==========")
    }
    
    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.e(TAG, "========== 通知监听服务已连接 ==========")
    }
    
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        
        Log.e(TAG, "收到通知: 包名=${sbn.packageName}, ID=${sbn.id}, TAG=${sbn.tag}")
        
        // 只处理微信的通知
        if (sbn.packageName != "com.tencent.mm") {
            return
        }
        
        Log.e(TAG, "========== 微信通知 ==========")
        
        try {
            val notification = sbn.notification ?: return
            val extras = notification.extras ?: return
            
            // 获取通知标题（发送者）
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            Log.e(TAG, "标题: $title")
            
            // 获取通知内容（消息文本）
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            Log.e(TAG, "内容: $text")
            
            // 获取通知大文本（如果有）
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            Log.e(TAG, "大文本: $bigText")
            
            // 获取子文本（副标题）
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            Log.e(TAG, "子文本: $subText")
            
            // 尝试获取消息数组（用于汇总通知）
            val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            Log.e(TAG, "消息数组: ${messages?.size ?: 0} 条")
            
            // 记录所有extras的key
            Log.e(TAG, "所有extras键: ${extras.keySet().joinToString(", ")}")
            
            // 处理汇总通知（多条消息）
            if (messages != null && messages.isNotEmpty()) {
                Log.e(TAG, "检测到汇总通知，包含 ${messages.size} 条消息")
                for ((index, message) in messages.withIndex()) {
                    if (message is android.os.Bundle) {
                        val sender = message.getCharSequence("sender_person")?.toString() 
                            ?: message.getCharSequence("sender")?.toString()
                        val msgText = message.getCharSequence("text")?.toString()
                        Log.e(TAG, "消息[$index] 发送者: $sender, 内容: $msgText")
                        
                        if (!sender.isNullOrEmpty() && !msgText.isNullOrEmpty()) {
                            saveMessage(msgText, sender, sender, System.currentTimeMillis())
                        }
                    }
                }
                return
            }
            
            // 使用大文本或普通文本
            val content = bigText ?: text
            
            if (content.isNullOrEmpty() || title.isNullOrEmpty()) {
                Log.e(TAG, "内容或标题为空，忽略")
                return
            }
            
            // 过滤纯汇总消息（如"1个联系人发来4条消息"）
            if (title == "微信" || title == "WeChat") {
                if (content.contains("个联系人发来") || content.contains("条新消息")) {
                    Log.e(TAG, "纯汇总通知，已在上面处理消息数组")
                    return
                }
            }
            
            // 处理微信的汇总格式：[N条]发送者: 消息内容
            var actualContent = content
            val summaryPattern = Regex("""^\[(\d+)条\](.+?):\s*(.+)$""")
            val summaryMatch = summaryPattern.find(content)
            if (summaryMatch != null) {
                // 提取实际消息内容
                actualContent = summaryMatch.groupValues[3]
                Log.e(TAG, "检测到汇总格式，提取消息: $actualContent")
            }
            
            // 过滤图片、表情等特殊消息（但不包括汇总格式）
            if (actualContent.contains("[图片]") || 
                actualContent.contains("[表情]") || 
                actualContent.contains("[语音]") ||
                actualContent.contains("[视频]")) {
                Log.e(TAG, "特殊消息类型，忽略: $actualContent")
                return
            }
            
            // 防止重复处理 - 先检查再更新，避免并发问题
            val currentTime = System.currentTimeMillis()
            val timeSinceLastMessage = currentTime - lastMessageTime
            
            // 检查是否是重复消息（30秒内的相同内容）
            if (actualContent == lastMessageContent && timeSinceLastMessage < 30000) {
                Log.e(TAG, "========== 重复消息已拦截！距上次 ${timeSinceLastMessage/1000} 秒 ==========")
                return
            }
            
            // 立即更新（防止并发重复）
            lastMessageContent = actualContent
            lastMessageTime = currentTime
            
            Log.e(TAG, "========== 新消息，准备保存: $title - $actualContent ==========")
            
            // 保存消息到数据库
            saveMessage(actualContent, title, title, currentTime)
            
        } catch (e: Exception) {
            Log.e(TAG, "处理通知失败: ${e.message}", e)
        }
    }
    
    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // 可以在这里处理通知被移除的情况
    }
    
    /**
     * 保存消息到数据库并触发AI分析
     */
    private fun saveMessage(content: String, sender: String, chatName: String, timestamp: Long) {
        serviceScope.launch {
            try {
                // 创建消息记录
                val message = ChatMessage(
                    content = content,
                    senderName = sender,
                    chatTitle = chatName,
                    timestamp = timestamp,
                    isProcessed = false
                )
                
                // 保存到数据库
                val messageId = database.chatMessageDao().insertMessage(message)
                Log.e(TAG, "消息已保存到数据库: $content (ID: $messageId)")
                
                // 触发AI分析
                val intent = android.content.Intent(this@WeChatNotificationService, ScheduleService::class.java)
                intent.action = ScheduleService.ACTION_PROCESS_MESSAGE
                intent.putExtra(ScheduleService.EXTRA_MESSAGE_ID, messageId)
                startService(intent)
                
                Log.e(TAG, "已触发AI分析服务")
                
            } catch (e: Exception) {
                Log.e(TAG, "保存消息失败: ${e.message}", e)
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        Log.e(TAG, "通知监听服务已销毁")
    }
}

