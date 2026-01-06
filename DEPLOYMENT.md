# 微信日程助手 - 部署指南

## 开发环境要求

### 必需软件
- **Android Studio**: Hedgehog (2023.1.1) 或更高版本
- **JDK**: 17或更高版本
- **Android SDK**: 
  - Compile SDK: API 34
  - Min SDK: API 26 (Android 8.0)
  - Target SDK: API 34

### Gradle版本
- Gradle: 8.2
- Android Gradle Plugin: 8.2.0
- Kotlin: 1.9.20

## 构建步骤

### 1. 克隆/打开项目

```bash
# 如果是从Git克隆
git clone <repository-url>
cd wechat-schedule

# 使用Android Studio打开项目文件夹
```

### 2. 配置AI API（重要）

打开文件 `app/src/main/java/com/wechat/schedule/ai/AIConfig.kt`，填写你的AI服务配置：

```kotlin
// 方式一：直接在代码中配置（推荐用于个人使用）
private const val DEFAULT_API_KEY = "your_api_key_here"
private const val DEFAULT_API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1"
private const val DEFAULT_MODEL = "qwen-plus"
```

**支持的AI服务商：**

#### 通义千问（阿里云）- 推荐
```kotlin
API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1"
MODEL = "qwen-plus"  // 或 qwen-turbo, qwen-max
```
获取API密钥：https://dashscope.aliyun.com/

#### 文心一言（百度）
```kotlin
API_URL = "https://aip.baidubce.com/rpc/2.0/ai_custom/v1/wenxinworkshop"
MODEL = "ernie-bot-4"  // 或 ernie-bot-turbo
```
获取API密钥：https://cloud.baidu.com/

#### 智谱AI
```kotlin
API_URL = "https://open.bigmodel.cn/api/paas/v4"
MODEL = "glm-4"  // 或 glm-4-flash
```
获取API密钥：https://open.bigmodel.cn/

### 3. 同步Gradle

打开Android Studio后，点击 "Sync Project with Gradle Files" 或等待自动同步完成。

### 4. 构建APK

#### 调试版本（Debug）
```bash
# 命令行方式
./gradlew assembleDebug

# Android Studio方式
Build -> Build Bundle(s) / APK(s) -> Build APK(s)
```

生成的APK位置：`app/build/outputs/apk/debug/app-debug.apk`

#### 发布版本（Release）
```bash
./gradlew assembleRelease
```

生成的APK位置：`app/build/outputs/apk/release/app-release.apk`

## 安装到小米14 Pro

### 方式一：通过USB调试安装

1. **开启开发者选项**
   - 设置 -> 我的设备 -> 全部参数
   - 连续点击 "MIUI版本" 7次

2. **开启USB调试**
   - 设置 -> 更多设置 -> 开发者选项
   - 开启 "USB调试"
   - 开启 "USB安装" (如有)

3. **连接手机并安装**
```bash
# 检查设备连接
adb devices

# 安装APK
adb install app/build/outputs/apk/debug/app-debug.apk

# 或者在Android Studio中点击Run按钮
```

### 方式二：直接传输APK安装

1. 将生成的APK文件传输到手机（通过数据线、蓝牙或微信文件传输助手）
2. 在手机上找到APK文件
3. 点击安装（可能需要允许安装未知来源应用）

## 小米手机特殊配置

### 1. 允许后台运行
- 设置 -> 应用设置 -> 应用管理 -> 微信日程助手
- 省电策略 -> 选择 "无限制"
- 后台弹出界面 -> 允许
- 显示悬浮窗 -> 允许（可选）

### 2. 自启动权限
- 设置 -> 应用设置 -> 应用管理 -> 微信日程助手
- 自启动 -> 允许

### 3. 锁定应用（防止被清理）
- 打开多任务界面
- 找到微信日程助手
- 下拉应用卡片，点击锁定图标

### 4. 通知权限
- 设置 -> 通知与控制中心 -> 通知管理
- 找到微信日程助手 -> 允许通知

## 首次使用配置

### 1. 开启无障碍服务
1. 打开应用
2. 点击 "开启无障碍服务" 卡片
3. 在系统设置中找到 "微信日程助手"
4. 开启服务

### 2. 授予权限
应用需要以下权限：
- ✅ **日历读写权限** - 添加日程到系统日历
- ✅ **通知权限** - 显示日程提醒
- ✅ **精确闹钟权限** - 设置准时提醒
- ✅ **后台运行权限** - 持续监听微信消息

### 3. 配置AI API
1. 点击右上角设置按钮
2. 填写API密钥、API地址和模型名称
3. 开启 "启用AI识别" 开关
4. 点击 "保存"

### 4. 测试功能
1. 在微信中发送包含日程信息的消息，例如：
   - "明天下午2点开会"
   - "周五上午10点项目讨论"
   - "下周一提醒我交报告"

2. 打开微信日程助手查看是否识别成功
3. 检查系统日历是否添加了事件

## 常见问题

### Q1: 无法识别微信消息
**解决方案：**
- 确认无障碍服务已开启
- 检查应用是否有后台运行权限
- 在小米手机设置中关闭"省电模式"
- 重启应用或手机

### Q2: AI识别失败
**解决方案：**
- 确认AI API配置正确
- 检查网络连接
- 确认API密钥有效且有余额
- 查看日志确认错误信息

### Q3: 闹钟不响
**解决方案：**
- 设置 -> 应用设置 -> 权限管理 -> 闹钟和提醒 -> 微信日程助手 -> 允许
- 关闭小米的省电优化
- 确保应用未被系统清理

### Q4: 应用被系统杀掉
**解决方案：**
- 锁定应用（多任务界面下拉锁定）
- 省电策略设置为"无限制"
- 允许自启动
- 关闭"内存清理"对该应用的限制

### Q5: 无法安装APK
**解决方案：**
- 设置 -> 隐私保护 -> 特殊权限 -> 安装未知应用 -> 选择文件管理器 -> 允许
- 如果是MIUI 12+，需要在安装时手动允许

## 日志查看

如果遇到问题，可以通过以下方式查看日志：

```bash
# 查看应用日志
adb logcat | grep "WeChatSchedule"

# 查看无障碍服务日志
adb logcat | grep "WeChatAccessibility"

# 查看AI解析日志
adb logcat | grep "AIParser"

# 查看所有相关日志
adb logcat | grep -E "WeChatSchedule|WeChatAccessibility|AIParser|ScheduleService"
```

## 性能优化建议

1. **消息过滤**：只处理可能包含日程的消息，减少API调用
2. **批量处理**：积累多条消息后统一处理，避免频繁调用
3. **缓存结果**：对已处理的消息进行标记，避免重复处理
4. **定时清理**：定期清理历史记录，保持数据库性能

## 更新应用

如果需要更新应用：

1. 构建新版本APK
2. 直接安装新APK（会覆盖旧版本）
3. 数据会保留，但建议备份重要数据

## 卸载应用

如果需要完全卸载：

1. 在设置中关闭无障碍服务
2. 卸载应用
3. 如果需要，手动清理日历中的事件

## 技术支持

如遇到其他问题，请检查：
1. Android Studio的Build输出
2. Logcat日志信息
3. 手机系统版本和MIUI版本
4. 网络连接状态

## 隐私说明

- 应用仅在本地处理数据
- 仅将必要的消息文本发送到AI服务器进行识别
- 不会上传完整的聊天记录
- 不会收集用户隐私信息
- 所有数据仅存储在本地数据库

---

**祝使用愉快！如有问题欢迎反馈。**

