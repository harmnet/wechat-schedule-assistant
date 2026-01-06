package com.wechat.schedule.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout
import com.wechat.schedule.R
import com.wechat.schedule.databinding.ActivityMainBinding
import com.wechat.schedule.service.WeChatAccessibilityService
import com.wechat.schedule.utils.AlarmUtils

/**
 * 主界面
 */
class MainActivity : AppCompatActivity() {
    
    private val TAG = "MainActivity"
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var scheduleAdapter: ScheduleAdapter
    
    // 权限请求
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            Toast.makeText(this, "权限已授予", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "部分权限被拒绝，功能可能受限", Toast.LENGTH_LONG).show()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "========== MainActivity onCreate ==========")
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        Log.d(TAG, "ViewModel已创建")
        
        setupViews()
        setupRecyclerView()
        setupObservers()
        checkPermissions()
        
        // 加载初始数据
        Log.d(TAG, "准备加载初始数据")
        viewModel.loadUpcomingSchedules()
    }
    
    private fun setupViews() {
        // 工具栏
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "微信日程助手"
        
        // Tab布局
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> viewModel.loadUpcomingSchedules()
                    1 -> viewModel.loadAllSchedules()
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
        
        // 设置按钮
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        
        // 刷新按钮 - 长按清理重复
        binding.btnRefresh.setOnClickListener {
            viewModel.loadUpcomingSchedules()
        }
        
        binding.btnRefresh.setOnLongClickListener {
            viewModel.cleanDuplicateSchedules()
            Toast.makeText(this, "正在清理重复日程...", Toast.LENGTH_SHORT).show()
            true
        }
        
        // 无障碍服务状态卡片
        binding.accessibilityCard.setOnClickListener {
            openAccessibilitySettings()
        }
        
        // 权限卡片
        binding.permissionCard.setOnClickListener {
            requestPermissions()
        }
        
        // 下拉刷新
        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel.loadUpcomingSchedules()
            binding.swipeRefreshLayout.isRefreshing = false
        }
    }
    
    private fun setupRecyclerView() {
        scheduleAdapter = ScheduleAdapter(
            onItemClick = { schedule ->
                // 显示日程详情
                ScheduleDetailDialog.show(this, schedule)
            },
            onDeleteClick = { schedule ->
                // 删除日程
                MaterialAlertDialogBuilder(this)
                    .setTitle("删除日程")
                    .setMessage("确定要删除这个日程吗?")
                    .setPositiveButton("删除") { _, _ ->
                        viewModel.deleteSchedule(schedule)
                    }
                    .setNegativeButton("取消", null)
                    .show()
            }
        )
        
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = scheduleAdapter
        }
    }
    
    private fun setupObservers() {
        Log.d(TAG, "设置观察者")
        // 观察日程列表
        viewModel.schedules.observe(this) { schedules ->
            Log.d(TAG, "========== 收到日程更新: ${schedules.size} 条 ==========")
            schedules.forEachIndexed { index, schedule ->
                Log.d(TAG, "日程${index + 1}: ${schedule.title} - ${schedule.getFormattedStartTime()}")
            }
            scheduleAdapter.submitList(schedules)
            
            // 更新空状态
            if (schedules.isEmpty()) {
                Log.d(TAG, "日程列表为空，显示空视图")
                binding.emptyView.visibility = android.view.View.VISIBLE
                binding.recyclerView.visibility = android.view.View.GONE
            } else {
                Log.d(TAG, "日程列表有数据，显示RecyclerView")
                binding.emptyView.visibility = android.view.View.GONE
                binding.recyclerView.visibility = android.view.View.VISIBLE
            }
        }
        
        // 观察无障碍服务状态
        viewModel.isAccessibilityEnabled.observe(this) { enabled ->
            updateAccessibilityStatus(enabled)
        }
    }
    
    private fun updateAccessibilityStatus(enabled: Boolean) {
        if (enabled) {
            binding.accessibilityStatusText.text = "✓ 无障碍服务已开启"
            binding.accessibilityStatusText.setTextColor(getColor(R.color.success))
            binding.accessibilityCard.isEnabled = false
        } else {
            binding.accessibilityStatusText.text = "⚠ 请开启无障碍服务"
            binding.accessibilityStatusText.setTextColor(getColor(R.color.warning))
            binding.accessibilityCard.isEnabled = true
        }
    }
    
    private fun checkPermissions() {
        val needPermissions = mutableListOf<String>()
        
        // 日历权限
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != 
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            needPermissions.add(Manifest.permission.READ_CALENDAR)
        }
        if (checkSelfPermission(Manifest.permission.WRITE_CALENDAR) != 
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            needPermissions.add(Manifest.permission.WRITE_CALENDAR)
        }
        
        // 通知权限 (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != 
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                needPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        // 更新权限状态
        updatePermissionStatus(needPermissions.isEmpty())
        
        // 检查闹钟权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!AlarmUtils.canScheduleExactAlarms(this)) {
                showAlarmPermissionDialog()
            }
        }
    }
    
    private fun updatePermissionStatus(allGranted: Boolean) {
        if (allGranted) {
            binding.permissionStatusText.text = "✓ 所有权限已授予"
            binding.permissionStatusText.setTextColor(getColor(R.color.success))
            binding.permissionCard.isEnabled = false
        } else {
            binding.permissionStatusText.text = "⚠ 需要授予权限"
            binding.permissionStatusText.setTextColor(getColor(R.color.warning))
            binding.permissionCard.isEnabled = true
        }
    }
    
    private fun requestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR
        )
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        
        permissionLauncher.launch(permissions.toTypedArray())
    }
    
    private fun openAccessibilitySettings() {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
            Toast.makeText(
                this,
                "请找到并开启「微信日程助手」",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            Toast.makeText(this, "无法打开设置", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showAlarmPermissionDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("需要闹钟权限")
            .setMessage("为了准时提醒您，需要授予精确闹钟权限")
            .setPositiveButton("去设置") { _, _ ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    startActivity(intent)
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    override fun onResume() {
        super.onResume()
        // 检查无障碍服务状态
        viewModel.checkAccessibilityService(this)
        // 重新加载数据
        viewModel.loadUpcomingSchedules()
    }
}

