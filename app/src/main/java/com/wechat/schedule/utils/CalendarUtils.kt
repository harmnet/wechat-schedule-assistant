package com.wechat.schedule.utils

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.wechat.schedule.model.Schedule
import java.util.*

/**
 * 日历工具类 - 管理系统日历
 */
object CalendarUtils {
    
    private const val TAG = "CalendarUtils"
    
    /**
     * 检查日历权限
     */
    fun hasCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CALENDAR
                ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * 获取系统默认日历
     * 注意：Android不允许普通应用创建日历账户，只能使用系统已有的日历
     */
    fun getOrCreateCalendar(context: Context): Long? {
        if (!hasCalendarPermission(context)) {
            Log.w(TAG, "没有日历权限")
            return null
        }
        
        try {
            val contentResolver = context.contentResolver
            
            // 查找所有可写的日历，按优先级排序
            val cursor = contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars._ID,
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.ACCOUNT_TYPE,
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
                ),
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ? AND ${CalendarContract.Calendars.VISIBLE} = ?",
                arrayOf(
                    CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString(),
                    "1"
                ),
                "${CalendarContract.Calendars.IS_PRIMARY} DESC"
            )
            
            cursor?.use {
                if (it.moveToFirst()) {
                    val calendarId = it.getLong(0)
                    val displayName = it.getString(1)
                    val accountName = it.getString(2)
                    val accountType = it.getString(3)
                    
                    Log.d(TAG, "使用系统日历: ID=$calendarId, 名称=$displayName, 账户=$accountName ($accountType)")
                    return calendarId
                }
            }
            
            Log.e(TAG, "未找到可用的系统日历，请在手机设置中添加日历账户")
            return null
            
        } catch (e: Exception) {
            Log.e(TAG, "获取系统日历失败", e)
            return null
        }
    }
    
    /**
     * 添加日程到系统日历
     */
    fun addScheduleToCalendar(context: Context, schedule: Schedule): Long? {
        if (!hasCalendarPermission(context)) {
            Log.w(TAG, "没有日历权限")
            return null
        }
        
        val calendarId = getOrCreateCalendar(context) ?: return null
        
        try {
            val contentResolver = context.contentResolver
            
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, schedule.title)
                put(CalendarContract.Events.DESCRIPTION, schedule.description ?: "")
                put(CalendarContract.Events.EVENT_LOCATION, schedule.location ?: "")
                put(CalendarContract.Events.DTSTART, schedule.startTime)
                put(CalendarContract.Events.DTEND, schedule.endTime ?: (schedule.startTime + 3600000)) // 默认1小时
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                put(CalendarContract.Events.HAS_ALARM, 1)
            }
            
            val uri = contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val eventId = uri?.lastPathSegment?.toLong()
            
            if (eventId != null) {
                // 添加提醒
                addReminder(context, eventId, schedule.reminderMinutes)
                Log.d(TAG, "日程已添加到日历: $eventId")
            }
            
            return eventId
            
        } catch (e: Exception) {
            Log.e(TAG, "添加日程到日历失败", e)
            return null
        }
    }
    
    /**
     * 添加提醒
     */
    private fun addReminder(context: Context, eventId: Long, minutes: Int) {
        try {
            val values = ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, minutes)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
            }
            
            context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, values)
            Log.d(TAG, "提醒已添加: 提前${minutes}分钟")
            
        } catch (e: Exception) {
            Log.e(TAG, "添加提醒失败", e)
        }
    }
    
    /**
     * 更新日历事件
     */
    fun updateCalendarEvent(context: Context, eventId: Long, schedule: Schedule): Boolean {
        if (!hasCalendarPermission(context)) {
            Log.w(TAG, "没有日历权限")
            return false
        }
        
        try {
            val values = ContentValues().apply {
                put(CalendarContract.Events.TITLE, schedule.title)
                put(CalendarContract.Events.DESCRIPTION, schedule.description ?: "")
                put(CalendarContract.Events.EVENT_LOCATION, schedule.location ?: "")
                put(CalendarContract.Events.DTSTART, schedule.startTime)
                put(CalendarContract.Events.DTEND, schedule.endTime ?: (schedule.startTime + 3600000))
            }
            
            val uri = CalendarContract.Events.CONTENT_URI
            val updateCount = context.contentResolver.update(
                uri,
                values,
                "${CalendarContract.Events._ID} = ?",
                arrayOf(eventId.toString())
            )
            
            Log.d(TAG, "日历事件已更新: $eventId")
            return updateCount > 0
            
        } catch (e: Exception) {
            Log.e(TAG, "更新日历事件失败", e)
            return false
        }
    }
    
    /**
     * 删除日历事件
     */
    fun deleteCalendarEvent(context: Context, eventId: Long): Boolean {
        if (!hasCalendarPermission(context)) {
            Log.w(TAG, "没有日历权限")
            return false
        }
        
        try {
            val uri = CalendarContract.Events.CONTENT_URI
            val deleteCount = context.contentResolver.delete(
                uri,
                "${CalendarContract.Events._ID} = ?",
                arrayOf(eventId.toString())
            )
            
            Log.d(TAG, "日历事件已删除: $eventId")
            return deleteCount > 0
            
        } catch (e: Exception) {
            Log.e(TAG, "删除日历事件失败", e)
            return false
        }
    }
}

