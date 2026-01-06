package com.wechat.schedule.ui

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.wechat.schedule.model.Schedule
import com.wechat.schedule.model.database.AppDatabase
import com.wechat.schedule.utils.AlarmUtils
import androidx.lifecycle.switchMap
import com.wechat.schedule.utils.CalendarUtils
import kotlinx.coroutines.launch

/**
 * 主界面ViewModel
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val TAG = "MainViewModel"
    
    private val database = AppDatabase.getDatabase(application)
    private val scheduleDao = database.scheduleDao()
    
    private val _scheduleType = MutableLiveData<ScheduleType>(ScheduleType.UPCOMING)
    
    val schedules: LiveData<List<Schedule>> = _scheduleType.switchMap { type ->
        Log.d(TAG, "切换日程类型: $type")
        when (type) {
            ScheduleType.UPCOMING -> {
                Log.d(TAG, "加载即将到来的日程")
                scheduleDao.getUpcomingSchedules()
            }
            ScheduleType.ALL -> {
                Log.d(TAG, "加载所有日程")
                scheduleDao.getAllSchedules()
            }
        }
    }
    
    init {
        Log.d(TAG, "========== MainViewModel 已创建 ==========")
    }
    
    private val _isAccessibilityEnabled = MutableLiveData<Boolean>()
    val isAccessibilityEnabled: LiveData<Boolean> = _isAccessibilityEnabled
    
    enum class ScheduleType {
        UPCOMING, ALL
    }
    
    /**
     * 加载即将到来的日程
     */
    fun loadUpcomingSchedules() {
        Log.d(TAG, "========== 请求加载即将到来的日程 ==========")
        _scheduleType.value = ScheduleType.UPCOMING
    }
    
    /**
     * 加载所有日程
     */
    fun loadAllSchedules() {
        Log.d(TAG, "========== 请求加载所有日程 ==========")
        _scheduleType.value = ScheduleType.ALL
    }
    
    /**
     * 删除日程
     */
    fun deleteSchedule(schedule: Schedule) {
        viewModelScope.launch {
            try {
                // 删除日历事件
                schedule.calendarEventId?.let {
                    CalendarUtils.deleteCalendarEvent(getApplication(), it)
                }
                
                // 取消闹钟
                schedule.alarmId?.let {
                    AlarmUtils.cancelAlarm(getApplication(), it)
                }
                
                // 从数据库删除
                scheduleDao.deleteSchedule(schedule)
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    /**
     * 清理重复日程
     */
    fun cleanDuplicateSchedules() {
        viewModelScope.launch {
            try {
                val deletedCount = scheduleDao.deleteDuplicateSchedules()
                Log.d(TAG, "✅ 已清理 $deletedCount 条重复日程")
            } catch (e: Exception) {
                Log.e(TAG, "清理重复日程失败", e)
            }
        }
    }
    
    /**
     * 检查无障碍服务状态
     */
    fun checkAccessibilityService(context: Context) {
        val enabled = isAccessibilityServiceEnabled(context)
        _isAccessibilityEnabled.value = enabled
    }
    
    /**
     * 判断无障碍服务是否已开启
     */
    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponentName = "${context.packageName}/com.wechat.schedule.service.WeChatAccessibilityService"
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        
        return enabledServicesSetting.split(":").any { componentName ->
            componentName.equals(expectedComponentName, ignoreCase = true)
        }
    }
}

