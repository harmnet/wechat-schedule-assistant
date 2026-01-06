package com.wechat.schedule.ai

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.wechat.schedule.model.AIParseResult
import com.wechat.schedule.model.ScheduleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * AI解析器 - 使用大模型识别日程信息
 */
class AIParser {
    
    private val TAG = "AIParser"
    private val gson = Gson()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    
    /**
     * 解析消息内容，提取日程信息
     */
    suspend fun parseMessage(content: String): AIParseResult = withContext(Dispatchers.IO) {
        try {
            // 检查配置
            if (!AIConfig.isConfigured()) {
                Log.w(TAG, "AI配置未完成")
                return@withContext AIParseResult(
                    success = false,
                    error = "AI配置未完成，请在设置中配置API信息"
                )
            }
            
            if (!AIConfig.enabled) {
                Log.w(TAG, "AI功能未启用")
                return@withContext AIParseResult(
                    success = false,
                    error = "AI功能未启用"
                )
            }
            
            Log.d(TAG, "开始解析消息: $content")
            
            // 构建请求
            val requestBody = buildRequestBody(content)
            val request = buildRequest(requestBody)
            
            // 发送请求
            val response = client.newCall(request).execute()
            
            if (!response.isSuccessful) {
                val errorMsg = "API请求失败: ${response.code} ${response.message}"
                Log.e(TAG, errorMsg)
                return@withContext AIParseResult(
                    success = false,
                    error = errorMsg
                )
            }
            
            // 解析响应
            val responseBody = response.body?.string()
            if (responseBody.isNullOrEmpty()) {
                Log.e(TAG, "响应内容为空")
                return@withContext AIParseResult(
                    success = false,
                    error = "响应内容为空"
                )
            }
            
            Log.d(TAG, "AI响应: $responseBody")
            
            // 提取AI返回的内容
            val aiContent = extractAIContent(responseBody)
            if (aiContent.isEmpty()) {
                Log.e(TAG, "无法提取AI返回内容")
                return@withContext AIParseResult(
                    success = false,
                    error = "无法提取AI返回内容"
                )
            }
            
            // 解析JSON结果
            parseAIResult(aiContent)
            
        } catch (e: Exception) {
            Log.e(TAG, "解析消息失败", e)
            AIParseResult(
                success = false,
                error = "解析失败: ${e.message}"
            )
        }
    }
    
    /**
     * 构建请求体
     */
    private fun buildRequestBody(content: String): String {
        val requestJson = JSONObject().apply {
            put("model", AIConfig.model)
            put("messages", JSONArray().apply {
                // 系统提示词
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", AIConfig.getSystemPrompt())
                })
                // 用户消息
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", content)
                })
            })
            put("temperature", 0.3)  // 降低随机性，提高准确度
            put("max_tokens", 500)
        }
        
        return requestJson.toString()
    }
    
    /**
     * 构建HTTP请求
     */
    private fun buildRequest(requestBody: String): Request {
        return Request.Builder()
            .url("${AIConfig.apiUrl}/chat/completions")
            .addHeader("Authorization", "Bearer ${AIConfig.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(requestBody.toRequestBody("application/json".toMediaType()))
            .build()
    }
    
    /**
     * 从响应中提取AI返回的内容
     */
    private fun extractAIContent(responseBody: String): String {
        try {
            val jsonObject = JSONObject(responseBody)
            
            // 标准OpenAI格式
            if (jsonObject.has("choices")) {
                val choices = jsonObject.getJSONArray("choices")
                if (choices.length() > 0) {
                    val firstChoice = choices.getJSONObject(0)
                    val message = firstChoice.getJSONObject("message")
                    return message.getString("content").trim()
                }
            }
            
            // 其他可能的格式
            if (jsonObject.has("result")) {
                return jsonObject.getString("result").trim()
            }
            
            if (jsonObject.has("data")) {
                val data = jsonObject.getJSONObject("data")
                if (data.has("content")) {
                    return data.getString("content").trim()
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "提取AI内容失败", e)
        }
        
        return ""
    }
    
    /**
     * 解析AI返回的JSON结果
     */
    private fun parseAIResult(aiContent: String): AIParseResult {
        try {
            // 清理可能的markdown代码块标记
            val cleanContent = aiContent
                .replace("```json", "")
                .replace("```", "")
                .trim()
            
            val jsonObject = JSONObject(cleanContent)
            
            val success = jsonObject.optBoolean("success", false)
            
            if (!success) {
                return AIParseResult(
                    success = false,
                    confidence = jsonObject.optDouble("confidence", 0.0).toFloat()
                )
            }
            
            // 解析时间
            val startTimeStr = jsonObject.optString("startTime", "")
            val endTimeStr = jsonObject.optString("endTime", "")
            
            val startTime = if (startTimeStr.isNotEmpty()) {
                try {
                    dateFormat.parse(startTimeStr)?.time
                } catch (e: Exception) {
                    Log.e(TAG, "解析开始时间失败: $startTimeStr", e)
                    null
                }
            } else null
            
            val endTime = if (endTimeStr.isNotEmpty()) {
                try {
                    dateFormat.parse(endTimeStr)?.time
                } catch (e: Exception) {
                    Log.e(TAG, "解析结束时间失败: $endTimeStr", e)
                    null
                }
            } else null
            
            // 解析类型
            val typeStr = jsonObject.optString("type", "OTHER")
            val type = try {
                ScheduleType.valueOf(typeStr)
            } catch (e: Exception) {
                ScheduleType.OTHER
            }
            
            return AIParseResult(
                success = true,
                title = jsonObject.optString("title", ""),
                description = jsonObject.optString("description", ""),
                startTime = startTime,
                endTime = endTime,
                location = jsonObject.optString("location", ""),
                type = type,
                confidence = jsonObject.optDouble("confidence", 0.0).toFloat()
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "解析AI结果失败: $aiContent", e)
            return AIParseResult(
                success = false,
                error = "解析AI结果失败: ${e.message}"
            )
        }
    }
}

