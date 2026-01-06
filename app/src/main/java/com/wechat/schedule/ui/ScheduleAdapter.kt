package com.wechat.schedule.ui

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.wechat.schedule.databinding.ItemScheduleBinding
import com.wechat.schedule.model.Schedule
import java.text.SimpleDateFormat
import java.util.*

/**
 * 日程列表适配器
 */
class ScheduleAdapter(
    private val onItemClick: (Schedule) -> Unit,
    private val onDeleteClick: (Schedule) -> Unit
) : ListAdapter<Schedule, ScheduleAdapter.ScheduleViewHolder>(ScheduleDiffCallback()) {
    
    private val TAG = "ScheduleAdapter"
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleViewHolder {
        Log.d(TAG, "onCreateViewHolder 被调用")
        val binding = ItemScheduleBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ScheduleViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ScheduleViewHolder, position: Int) {
        val item = getItem(position)
        Log.d(TAG, "onBindViewHolder 被调用: position=$position, title=${item.title}")
        holder.bind(item)
    }
    
    override fun getItemCount(): Int {
        val count = super.getItemCount()
        Log.d(TAG, "getItemCount: $count")
        return count
    }
    
    inner class ScheduleViewHolder(
        private val binding: ItemScheduleBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        private val dateFormat = SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA)
        private val timeFormat = SimpleDateFormat("HH:mm", Locale.CHINA)
        
        fun bind(schedule: Schedule) {
            binding.apply {
                // 标题
                tvTitle.text = schedule.title
                
                // 时间
                tvTime.text = dateFormat.format(Date(schedule.startTime))
                
                // 地点
                if (schedule.location.isNullOrEmpty()) {
                    tvLocation.visibility = android.view.View.GONE
                } else {
                    tvLocation.visibility = android.view.View.VISIBLE
                    tvLocation.text = schedule.location
                }
                
                // 来源
                tvSource.text = "来自: ${schedule.sourceChat}"
                
                // 类型标签
                val typeText = when (schedule.type) {
                    com.wechat.schedule.model.ScheduleType.MEETING -> "会议"
                    com.wechat.schedule.model.ScheduleType.WORK -> "工作"
                    com.wechat.schedule.model.ScheduleType.PERSONAL -> "个人"
                    com.wechat.schedule.model.ScheduleType.DEADLINE -> "截止"
                    com.wechat.schedule.model.ScheduleType.REMINDER -> "提醒"
                    else -> "其他"
                }
                tvType.text = typeText
                
                // 点击事件
                root.setOnClickListener {
                    onItemClick(schedule)
                }
                
                // 删除按钮
                btnDelete.setOnClickListener {
                    onDeleteClick(schedule)
                }
            }
        }
    }
    
    private class ScheduleDiffCallback : DiffUtil.ItemCallback<Schedule>() {
        override fun areItemsTheSame(oldItem: Schedule, newItem: Schedule): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: Schedule, newItem: Schedule): Boolean {
            return oldItem == newItem
        }
    }
}

