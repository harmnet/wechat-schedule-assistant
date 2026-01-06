package com.wechat.schedule.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.wechat.schedule.ai.AIConfig
import com.wechat.schedule.databinding.ActivitySettingsBinding

/**
 * 设置界面
 */
class SettingsActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySettingsBinding
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupViews()
        loadSettings()
    }
    
    private fun setupViews() {
        // 设置工具栏
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "设置"
        
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
        
        // 保存按钮
        binding.btnSave.setOnClickListener {
            saveSettings()
        }
        
        // 测试连接按钮
        binding.btnTestConnection.setOnClickListener {
            testAIConnection()
        }
    }
    
    private fun loadSettings() {
        binding.apply {
            etApiKey.setText(AIConfig.apiKey)
            etApiUrl.setText(AIConfig.apiUrl)
            etModel.setText(AIConfig.model)
            switchEnabled.isChecked = AIConfig.enabled
        }
    }
    
    private fun saveSettings() {
        val apiKey = binding.etApiKey.text.toString().trim()
        val apiUrl = binding.etApiUrl.text.toString().trim()
        val model = binding.etModel.text.toString().trim()
        
        if (apiKey.isEmpty() || apiUrl.isEmpty() || model.isEmpty()) {
            Toast.makeText(this, "请填写完整的配置信息", Toast.LENGTH_SHORT).show()
            return
        }
        
        AIConfig.apiKey = apiKey
        AIConfig.apiUrl = apiUrl
        AIConfig.model = model
        AIConfig.enabled = binding.switchEnabled.isChecked
        
        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show()
        finish()
    }
    
    private fun testAIConnection() {
        val apiKey = binding.etApiKey.text.toString().trim()
        val apiUrl = binding.etApiUrl.text.toString().trim()
        
        if (apiKey.isEmpty() || apiUrl.isEmpty()) {
            Toast.makeText(this, "请先填写API信息", Toast.LENGTH_SHORT).show()
            return
        }
        
        Toast.makeText(this, "测试功能开发中...", Toast.LENGTH_SHORT).show()
        // TODO: 实现API连接测试
    }
}

