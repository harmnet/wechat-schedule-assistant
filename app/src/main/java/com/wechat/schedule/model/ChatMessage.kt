package com.wechat.schedule.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 聊天消息数据模型
 */
@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 消息内容
    val content: String,
    
    // 发送者名称
    val senderName: String,
    
    // 发送者ID（可选）
    val senderId: String? = null,
    
    // 聊天窗口标题（群名或好友名）
    val chatTitle: String,
    
    // 消息时间戳
    val timestamp: Long = System.currentTimeMillis(),
    
    // 是否已处理
    val isProcessed: Boolean = false,
    
    // 是否识别为日程
    val isSchedule: Boolean = false,
    
    // 关联的日程ID（如果有）
    val scheduleId: Long? = null,
    
    // AI解析结果（JSON格式）
    val aiResult: String? = null
) {
    companion object {
        /**
         * 判断消息是否可能包含日程信息
         */
        fun mayContainSchedule(content: String): Boolean {
            val keywords = listOf(
                "明天", "后天", "下周", "下个月",
                "几点", "点钟", "时间",
                "会议", "开会", "讨论",
                "提醒", "记得", "别忘了",
                "安排", "计划", "约",
                "上午", "下午", "晚上",
                "周一", "周二", "周三", "周四", "周五", "周六", "周日",
                "今天", "今晚", "今日"
            )
            
            return keywords.any { content.contains(it) }
        }
    }
}

