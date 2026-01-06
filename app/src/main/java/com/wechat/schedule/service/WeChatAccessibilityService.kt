package com.wechat.schedule.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.wechat.schedule.model.ChatMessage
import com.wechat.schedule.model.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 微信无障碍服务 - 监听微信消息
 */
class WeChatAccessibilityService : AccessibilityService() {
    
    private val TAG = "WeChatAccessibility"
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private lateinit var database: AppDatabase
    private var lastMessageContent = ""
    private var lastMessageTime = 0L
    
    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        Log.e(TAG, "========== 无障碍服务已创建 ==========")
    }
    
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) {
            Log.e(TAG, "收到空事件")
            return
        }
        
        // 记录所有事件用于调试
        Log.e(TAG, "收到事件: 包名=${event.packageName}, 类型=${event.eventType}, 类名=${event.className}")
        
        // 只处理微信的事件
        if (event.packageName != "com.tencent.mm") {
            Log.d(TAG, "忽略非微信事件: ${event.packageName}")
            return
        }
        
        Log.e(TAG, "========== 微信事件 ==========")
        
        when (event.eventType) {
            AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED -> {
                Log.e(TAG, "处理通知事件")
                // 处理通知栏消息
                handleNotification(event)
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                Log.e(TAG, "处理窗口事件")
                // 处理聊天窗口内容变化
                handleWindowContentChanged(event)
            }
            else -> {
                Log.d(TAG, "未处理的事件类型: ${event.eventType}")
            }
        }
    }
    
    /**
     * 处理通知栏消息
     */
    private fun handleNotification(event: AccessibilityEvent) {
        try {
            val notification = event.parcelableData as? android.app.Notification ?: return
            val extras = notification.extras
            
            // 获取消息标题（发送者）
            val title = extras.getCharSequence("android.title")?.toString() ?: return
            
            // 获取消息内容
            val text = extras.getCharSequence("android.text")?.toString() ?: return
            
            // 过滤掉系统消息
            if (title.contains("微信") || text.isEmpty()) return
            
            // 保存消息
            saveMessage(text, title, title, System.currentTimeMillis())
            
        } catch (e: Exception) {
            Log.e(TAG, "处理通知失败: ${e.message}", e)
        }
    }
    
    /**
     * 处理聊天窗口内容变化
     */
    private fun handleWindowContentChanged(event: AccessibilityEvent) {
        try {
            val rootNode = rootInActiveWindow ?: return
            
            // 获取当前聊天窗口标题
            val chatTitle = getChatTitle(rootNode) ?: "未知聊天"
            
            // 查找最新的消息
            val messages = findChatMessages(rootNode)
            
            messages.forEach { (sender, content) ->
                // 避免重复处理相同消息
                val currentTime = System.currentTimeMillis()
                if (content == lastMessageContent && currentTime - lastMessageTime < 1000) {
                    return@forEach
                }
                
                lastMessageContent = content
                lastMessageTime = currentTime
                
                // 保存消息
                saveMessage(content, sender, chatTitle, currentTime)
            }
            
            rootNode.recycle()
            
        } catch (e: Exception) {
            Log.e(TAG, "处理窗口内容失败: ${e.message}", e)
        }
    }
    
    /**
     * 获取聊天窗口标题
     */
    private fun getChatTitle(node: AccessibilityNodeInfo): String? {
        try {
            // 查找标题栏
            val titleNodes = node.findAccessibilityNodeInfosByViewId("com.tencent.mm:id/jh")
            if (titleNodes.isNotEmpty()) {
                val title = titleNodes[0].text?.toString()
                titleNodes.forEach { it.recycle() }
                return title
            }
            
            // 备选方案：查找其他可能的标题ID
            val alternativeTitleNodes = node.findAccessibilityNodeInfosByViewId("com.tencent.mm:id/ko7")
            if (alternativeTitleNodes.isNotEmpty()) {
                val title = alternativeTitleNodes[0].text?.toString()
                alternativeTitleNodes.forEach { it.recycle() }
                return title
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "获取聊天标题失败: ${e.message}")
        }
        return null
    }
    
    /**
     * 查找聊天消息
     */
    private fun findChatMessages(node: AccessibilityNodeInfo): List<Pair<String, String>> {
        val messages = mutableListOf<Pair<String, String>>()
        
        try {
            // 查找消息列表
            val messageNodes = findNodesByClassName(node, "android.widget.ListView")
            
            messageNodes.forEach { listView ->
                // 遍历消息项
                for (i in 0 until listView.childCount) {
                    val messageItem = listView.getChild(i) ?: continue
                    
                    // 提取发送者和内容
                    val (sender, content) = extractMessageContent(messageItem)
                    
                    if (content.isNotEmpty()) {
                        messages.add(Pair(sender, content))
                    }
                    
                    messageItem.recycle()
                }
                listView.recycle()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "查找聊天消息失败: ${e.message}")
        }
        
        return messages
    }
    
    /**
     * 提取消息内容
     */
    private fun extractMessageContent(node: AccessibilityNodeInfo): Pair<String, String> {
        var sender = "未知"
        var content = ""
        
        try {
            // 递归查找文本内容
            val textNodes = mutableListOf<String>()
            collectTextFromNode(node, textNodes)
            
            // 简单的启发式规则：第一个文本通常是发送者，后面是内容
            if (textNodes.size >= 2) {
                sender = textNodes[0]
                content = textNodes.drop(1).joinToString(" ")
            } else if (textNodes.size == 1) {
                content = textNodes[0]
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "提取消息内容失败: ${e.message}")
        }
        
        return Pair(sender, content)
    }
    
    /**
     * 从节点收集文本
     */
    private fun collectTextFromNode(node: AccessibilityNodeInfo, texts: MutableList<String>) {
        try {
            // 获取当前节点的文本
            val text = node.text?.toString()
            if (!text.isNullOrEmpty() && !texts.contains(text)) {
                texts.add(text)
            }
            
            // 递归处理子节点
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    collectTextFromNode(child, texts)
                    child.recycle()
                }
            }
        } catch (e: Exception) {
            // 忽略错误
        }
    }
    
    /**
     * 根据类名查找节点
     */
    private fun findNodesByClassName(node: AccessibilityNodeInfo, className: String): List<AccessibilityNodeInfo> {
        val result = mutableListOf<AccessibilityNodeInfo>()
        
        try {
            if (node.className?.toString() == className) {
                result.add(node)
            }
            
            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                if (child != null) {
                    result.addAll(findNodesByClassName(child, className))
                }
            }
        } catch (e: Exception) {
            // 忽略错误
        }
        
        return result
    }
    
    /**
     * 保存消息到数据库
     */
    private fun saveMessage(content: String, sender: String, chatTitle: String, timestamp: Long) {
        // 过滤太短的消息
        if (content.length < 5) return
        
        // 判断是否可能包含日程信息
        val mayContainSchedule = ChatMessage.mayContainSchedule(content)
        
        Log.d(TAG, "收到消息 - 来自: $sender, 聊天: $chatTitle, 内容: $content, 可能包含日程: $mayContainSchedule")
        
        val message = ChatMessage(
            content = content,
            senderName = sender,
            chatTitle = chatTitle,
            timestamp = timestamp,
            isProcessed = false,
            isSchedule = false
        )
        
        // 异步保存到数据库
        serviceScope.launch {
            try {
                val messageId = database.chatMessageDao().insertMessage(message)
                
                // 如果可能包含日程信息，启动日程处理服务
                if (mayContainSchedule) {
                    val intent = Intent(this@WeChatAccessibilityService, ScheduleService::class.java).apply {
                        action = ScheduleService.ACTION_PROCESS_MESSAGE
                        putExtra(ScheduleService.EXTRA_MESSAGE_ID, messageId)
                    }
                    startService(intent)
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "保存消息失败: ${e.message}", e)
            }
        }
    }
    
    override fun onInterrupt() {
        Log.d(TAG, "服务被中断")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        Log.d(TAG, "服务已销毁")
    }
    
    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.e(TAG, "========== 服务已连接，开始监听 ==========")
        Log.e(TAG, "Service Info: ${serviceInfo}")
    }
}

