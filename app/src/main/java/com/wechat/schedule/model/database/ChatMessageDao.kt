package com.wechat.schedule.model.database

import androidx.lifecycle.LiveData
import androidx.room.*
import com.wechat.schedule.model.ChatMessage

/**
 * 聊天消息数据访问对象
 */
@Dao
interface ChatMessageDao {
    
    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC")
    fun getAllMessages(): LiveData<List<ChatMessage>>
    
    @Query("SELECT * FROM chat_messages WHERE isSchedule = 1 ORDER BY timestamp DESC")
    fun getScheduleMessages(): LiveData<List<ChatMessage>>
    
    @Query("SELECT * FROM chat_messages WHERE isProcessed = 0 ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getUnprocessedMessages(limit: Int = 50): List<ChatMessage>
    
    @Query("SELECT * FROM chat_messages WHERE id = :id")
    suspend fun getMessageById(id: Long): ChatMessage?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessage>)
    
    @Update
    suspend fun updateMessage(message: ChatMessage)
    
    @Delete
    suspend fun deleteMessage(message: ChatMessage)
    
    @Query("DELETE FROM chat_messages WHERE timestamp < :timestamp")
    suspend fun deleteOldMessages(timestamp: Long)
    
    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()
}

