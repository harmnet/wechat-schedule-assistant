package com.wechat.schedule.ai

import android.content.Context
import android.content.SharedPreferences

/**
 * AI配置管理
 * 
 * 使用说明：
 * 1. 支持的AI服务商：
 *    - 通义千问（阿里云）
 *    - 文心一言（百度）
 *    - 智谱AI（清言）
 *    - OpenAI（需要VPN）
 *    - 其他兼容OpenAI API的服务
 * 
 * 2. 配置方法：
 *    方法一：在应用设置界面填写
 *    方法二：直接修改下面的默认值
 */
object AIConfig {
    
    // ==================== 需要配置的部分 ====================
    
    // API密钥（在设置中填写，或者直接填写在这里）
    private const val DEFAULT_API_KEY = "sk-cnecrxllknqmleogrmwbbmwpxdhbypnurkxhsmhvzrquohrw"
    
    // API地址（根据你使用的服务商填写）
    // 硅基流动: https://api.siliconflow.cn/v1
    // 通义千问: https://dashscope.aliyuncs.com/compatible-mode/v1
    // 文心一言: https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop
    // 智谱AI: https://open.bigmodel.cn/api/paas/v4
    // OpenAI: https://api.openai.com/v1
    private const val DEFAULT_API_URL = "https://api.siliconflow.cn/v1"
    
    // 模型名称
    // 硅基流动 DeepSeek: deepseek-ai/DeepSeek-V3.2
    // 通义千问: qwen-plus, qwen-turbo, qwen-max
    // 文心一言: ernie-bot-4, ernie-bot-turbo
    // 智谱AI: glm-4, glm-4-flash
    // OpenAI: gpt-4, gpt-3.5-turbo
    private const val DEFAULT_MODEL = "deepseek-ai/DeepSeek-V3.2"
    
    // ========================================================
    
    private const val PREF_NAME = "ai_config"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_API_URL = "api_url"
    private const val KEY_MODEL = "model"
    private const val KEY_ENABLED = "enabled"
    
    private lateinit var prefs: SharedPreferences
    
    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }
    
    var apiKey: String
        get() = if (::prefs.isInitialized) {
            prefs.getString(KEY_API_KEY, DEFAULT_API_KEY) ?: DEFAULT_API_KEY
        } else {
            DEFAULT_API_KEY
        }
        set(value) {
            if (::prefs.isInitialized) {
                prefs.edit().putString(KEY_API_KEY, value).apply()
            }
        }
    
    var apiUrl: String
        get() = if (::prefs.isInitialized) {
            prefs.getString(KEY_API_URL, DEFAULT_API_URL) ?: DEFAULT_API_URL
        } else {
            DEFAULT_API_URL
        }
        set(value) {
            if (::prefs.isInitialized) {
                prefs.edit().putString(KEY_API_URL, value).apply()
            }
        }
    
    var model: String
        get() = if (::prefs.isInitialized) {
            prefs.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        } else {
            DEFAULT_MODEL
        }
        set(value) {
            if (::prefs.isInitialized) {
                prefs.edit().putString(KEY_MODEL, value).apply()
            }
        }
    
    var enabled: Boolean
        get() = if (::prefs.isInitialized) {
            prefs.getBoolean(KEY_ENABLED, true)
        } else {
            true
        }
        set(value) {
            if (::prefs.isInitialized) {
                prefs.edit().putBoolean(KEY_ENABLED, value).apply()
            }
        }
    
    /**
     * 检查配置是否完整
     */
    fun isConfigured(): Boolean {
        return apiKey.isNotEmpty() && apiUrl.isNotEmpty() && model.isNotEmpty()
    }
    
    /**
     * 获取系统提示词 - 用于指导AI识别日程信息
     */
    fun getSystemPrompt(): String {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(java.util.Date())
        return """你是一个专业的日程识别助手。你的任务是从聊天消息中提取日程安排信息。

请分析用户提供的聊天消息，识别其中的时间、地点、事件等信息。

如果消息包含日程信息，请返回JSON格式：
{
  "success": true,
  "title": "会议标题或事件名称",
  "description": "详细描述",
  "startTime": "2026-01-05 14:00",
  "endTime": "2026-01-05 16:00",
  "location": "地点",
  "type": "MEETING|WORK|PERSONAL|DEADLINE|REMINDER|OTHER",
  "confidence": 0.95
}

如果消息不包含日程信息，请返回：
{
  "success": false,
  "confidence": 0.0
}

注意事项：
1. 时间格式必须是 "yyyy-MM-dd HH:mm"
2. 如果只提到日期没有具体时间，默认使用 09:00
3. 如果没有结束时间，可以不填 endTime 字段
4. type字段必须是以下之一：MEETING（会议）、WORK（工作任务）、PERSONAL（个人事务）、DEADLINE（截止日期）、REMINDER（提醒事项）、OTHER（其他）
5. confidence是置信度，范围0-1，表示你对识别结果的把握程度
6. 相对时间（如"明天"、"下周"）需要转换为具体日期
7. 今天的日期是：$today

只返回JSON，不要有其他内容。"""
    }
}

