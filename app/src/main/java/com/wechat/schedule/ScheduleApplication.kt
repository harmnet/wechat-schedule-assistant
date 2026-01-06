package com.wechat.schedule

import android.app.Application
import com.wechat.schedule.ai.AIConfig
import com.wechat.schedule.utils.NotificationUtils

/**
 * 应用Application类
 */
class ScheduleApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // 初始化AI配置
        AIConfig.init(this)
        
        // 创建通知渠道
        NotificationUtils.createNotificationChannels(this)
    }
}

