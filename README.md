# 微信日程助手 (WeChat Schedule Assistant)

## 项目简介

这是一个基于微信聊天记录的智能日程管理应用，可以自动识别聊天中的工作安排、会议计划等信息，并自动添加到手机待办事项和闹钟提醒中。

## 主要功能

- ✅ 实时监听微信聊天消息（通过无障碍服务）
- ✅ AI智能识别工作安排、会议、待办事项
- ✅ 自动提取时间、地点、任务描述
- ✅ 自动添加到系统日历和待办事项
- ✅ 智能设置闹钟提醒
- ✅ 消息历史查看和管理

## 技术栈

- **开发语言**: Kotlin
- **最低Android版本**: Android 8.0 (API 26)
- **目标设备**: 小米14 Pro
- **核心技术**:
  - Android无障碍服务 (AccessibilityService)
  - AI大模型API（智能识别）
  - Android Calendar Provider
  - AlarmManager
  - Room数据库

## 项目结构

```
wechat-schedule/
├── app/                          # Android应用主模块
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/wechat/schedule/
│   │   │   │   ├── MainActivity.kt           # 主界面
│   │   │   │   ├── service/
│   │   │   │   │   ├── WeChatAccessibilityService.kt  # 微信消息监听服务
│   │   │   │   │   └── ScheduleService.kt             # 日程处理服务
│   │   │   │   ├── ai/
│   │   │   │   │   ├── AIParser.kt                    # AI解析接口
│   │   │   │   │   └── AIConfig.kt                    # AI配置（需要填写）
│   │   │   │   ├── model/
│   │   │   │   │   ├── ChatMessage.kt                 # 聊天消息模型
│   │   │   │   │   ├── Schedule.kt                    # 日程模型
│   │   │   │   │   └── database/                      # 数据库相关
│   │   │   │   ├── utils/
│   │   │   │   │   ├── CalendarUtils.kt               # 日历工具
│   │   │   │   │   └── AlarmUtils.kt                  # 闹钟工具
│   │   │   │   └── ui/                                # UI相关
│   │   │   ├── res/                                    # 资源文件
│   │   │   └── AndroidManifest.xml
│   │   └── test/
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 使用说明

### 1. AI API已配置 ✅

**已配置硅基流动 DeepSeek V3.2**
- API地址: `https://api.siliconflow.cn/v1`
- 模型: `deepseek-ai/DeepSeek-V3.2`
- API密钥: 已填写

如需修改，编辑 `app/src/main/java/com/wechat/schedule/ai/AIConfig.kt` 文件

### 2. 开启无障碍服务

1. 安装应用后，打开应用
2. 点击"开启无障碍服务"
3. 在系统设置中找到"微信日程助手"并开启
4. 授予日历和闹钟权限

### 3. 开始使用

- 应用会自动监听微信消息
- 识别到日程信息后会自动添加到待办
- 可以在应用中查看和管理所有识别的日程

## 权限说明

- **无障碍服务**: 用于监听微信消息
- **日历权限**: 添加日程到系统日历
- **闹钟权限**: 设置提醒闹钟
- **通知权限**: 显示识别结果通知
- **后台运行权限**: 保持服务持续运行

## 注意事项

1. 首次使用需要手动开启无障碍服务
2. 小米手机需要在"省电策略"中设置为"无限制"
3. 建议在"自启动管理"中允许应用自启动
4. AI识别准确率取决于聊天内容的清晰程度

## 隐私说明

- 所有聊天记录仅在本地处理
- 仅将必要的文本发送到AI服务器进行识别
- 不会上传完整的聊天记录
- 不会收集或存储用户的个人隐私信息

## 开发者

开发者: duanxiaofei
项目日期: 2026年1月

