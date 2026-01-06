package com.wechat.schedule.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.wechat.schedule.service.ScheduleService

/**
 * 开机自启动接收器
 */
class BootReceiver : BroadcastReceiver() {
    
    private val TAG = "BootReceiver"
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "系统启动完成，启动日程服务")
            
            try {
                val serviceIntent = Intent(context, ScheduleService::class.java)
                context.startService(serviceIntent)
            } catch (e: Exception) {
                Log.e(TAG, "启动服务失败", e)
            }
        }
    }
}

