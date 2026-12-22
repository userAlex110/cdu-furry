# 笃行猫谱 Android 原生客户端（`android-app`）

与微信小程序端保持 **1:1 一致视觉与三大核心体验** 的原生 Android 应用，采用现代 **Kotlin + Jetpack Compose + Material 3** 构建，并针对安卓真机做了深度体验优化。

---

## 技术栈与安卓端专属优化

* **UI 框架**：Jetpack Compose + Material 3（奶油治愈极简风定制 `DuxingMaopuTheme`）
* **安卓原生优化**：
  * **Edge-to-Edge 全面屏沉浸式体验**：浅色状态栏与底部悬浮奶油胶囊导航栏无缝融合；
  * **触觉震动反馈（Haptic Feedback）**：偶遇打卡、投喂、热力图投票、解锁票根均有细腻震动手感；
  * **丝滑微动效**：30 分钟呼吸光圈、饱腹进度条平滑增长、热区缩放弹性反馈、标签页柔和渐隐切换；
  * **真实相机与相册集成**：调用安卓原生相机拍照识猫、调用系统相册选择器上传照片；
  * **高清票根直存系统相册**：通过 `MediaStore` 将 1080×1620 高清奶油票根直接保存至 `Pictures/DuxingMaopu`；
  * **本地持久化**：打卡状态、热力图投票与收集到的初见票根持久化在 `SharedPreferences` 中，关闭应用不丢失。

---

## 目录结构

```text
android-app/app/src/main/kotlin/com/example/duxingmaopu/
├── MainActivity.kt                     # 入口 Activity（Edge-to-Edge 沉浸式状态栏）
├── MainNavigation.kt                   # 四大核心页面导航 + 悬浮奶油胶囊底栏 + 票根弹窗
├── data/
│   ├── CatModels.kt                    # 猫咪、实时偶遇、热力图、初见票根数据模型
│   └── CatRepository.kt                # 本地持久化仓库 + 高清票根 Bitmap 导出至相册
└── ui/
    ├── theme/Theme.kt                  # 奶油治愈极简风设计系统（与小程序 1:1 对齐）
    ├── components/
    │   └── CoreExperienceComponents.kt # 三大核心体验组件（偶遇饱腹卡/手绘猫热力图/电影票根）
    └── screens/
        ├── CatGenealogyScreen.kt       # 猫谱首页（小红书风双列不裁切原比例高清瀑布流、搜索、花色筛选）
        ├── CatDetailScreen.kt          # 猫猫档案详情页（原比例大图、偶遇饱腹卡、撸猫热力图、相册原比例上传）
        ├── CampusMapScreen.kt          # 成都大学高清实景喵地图（2000×1508 实景图、双指缩放、地标一键飞转、不失真定位图钉）
        ├── RecognizeScreen.kt          # 拍照识猫（原生相机/相册选图 + 候选匹配 + 一键领票根）
        └── ProfileScreen.kt            # 我的（数据卡 + 横滑初见票夹）
```

---

## 编译与安装到真机

### 环境要求
* JDK 17+
* Android SDK（`compileSdk 36`，`minSdk 24`，支持 Android 7.0 及以上所有手机）
* 手机开启「开发者选项 -> USB 调试」并连接电脑

### 常用命令（Windows PowerShell）

```powershell
# 1. 进入安卓工程目录并编译 Debug APK
cd android-app
.\gradlew.bat assembleDebug

# 2. 查看已连接的手机
adb devices -l

# 3. 安装并启动到手机
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.cdufurry.maopu/com.example.duxingmaopu.MainActivity
```

> APK 输出路径：`android-app/app/build/outputs/apk/debug/app-debug.apk`
