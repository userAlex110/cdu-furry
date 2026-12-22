# 成大毛茸茸 Android 原生客户端（`android-app`）

面向成都大学十陵校区的离线猫咪图鉴，使用 Kotlin 和 Jetpack Compose。保留原 applicationId，兼容已有本机记录。

---

## 技术栈与安卓端专属优化

* **UI 框架**：Jetpack Compose + Material 3（奶油治愈极简风定制 `CDUFurryTheme`）
* **安卓原生优化**：
  * **Edge-to-Edge 全面屏沉浸式体验**：浅色状态栏与底部悬浮奶油胶囊导航栏无缝融合；
  * **触觉震动反馈（Haptic Feedback）**：偶遇打卡、投喂、热力图投票、解锁票根均有细腻震动手感；
  * **丝滑微动效**：30 分钟呼吸光圈、饱腹进度条平滑增长、热区缩放弹性反馈、标签页柔和渐隐切换；
  * **照片收录** 底栏直达系统相册，首页可拍照。由用户确认猫咪，保存到本机。
  * **高清票根直存系统相册**：通过 `MediaStore` 将 1080×1620 高清奶油票根直接保存至 `Pictures/CDUFurry`；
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
    ├── theme/Theme.kt                 # 颜色、字号和圆角
    ├── components/
    │   └── CoreExperienceComponents.kt # 三大核心体验组件（偶遇饱腹卡/手绘猫热力图/电影票根）
    └── screens/
        ├── CatGenealogyScreen.kt       # 猫谱首页（小红书风双列不裁切原比例高清瀑布流、搜索、花色筛选）
        ├── CatDetailScreen.kt          # 猫猫档案详情页（原比例大图、偶遇饱腹卡、撸猫热力图、相册原比例上传）
        ├── CampusMapScreen.kt          # 离线矢量地图、比例尺、图钉聚合
        ├── CreamAtlas.kt               # 建筑、道路和地标文字绘制
        ├── PlacePicker.kt              # 位置权限、楼栋搜索与手动选择
        ├── RecognizeScreen.kt          # 选图、相机、位置预览与猫咪确认
        └── ProfileScreen.kt            # 我的（数据卡 + 横滑初见票夹）
```

---

## 编译与安装到真机

### 环境要求
* JDK 17，推荐使用 Android Studio。Windows 建议使用纯英文工程路径。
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

这是 Android 第一版的调试构建，版本名为 `1.0.0-minimal`。请勿将调试包作为正式安装包分发。发布工作见 [#6](https://github.com/userAlex110/cdu-furry/issues/6)。视觉约定见[设计指南](../docs/design.md)。

## 校区地图与位置

离线数据 © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright)，按 [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/) 提供。下载 [校区 OSM XML](https://api.openstreetmap.org/api/0.6/map?bbox=104.175,30.648,104.201,30.665) 后，使用装有 Shapely 的 Python 运行 `python tools/campus.py map.osm` 可重新生成 campus.txt。边界取自 relation 13916992 和 way 972283394。建筑结合 OSM 轮廓和 tools/guide.py 中参考校方导览图补绘的轮廓。树木为装饰。宿舍 1–20 栋、教学楼 1–18 教可分别查询。19、20 栋 A/B 共享楼栋中心，仅保存手动选择的分区名称。补绘点位和默认猫咪位置未经实地测量。原校园导览图保留在 drawable-nodpi 供对照。

照片优先读取 EXIF WGS84。相机新拍可自动补定位，选相册旧图需主动点「用当前位置」。地图右下角定位按钮获取单次位置；手机定位结果限 90 秒内、报告精度不超过 80 米。手机定位会受室内信号和相邻楼距影响，请在保存前确认楼栋。系统可能隐藏 GPS，可从文件重新选原图或手动标记。校外坐标不入库。应用仅保留每只猫当前封面的定位关联，未定位时地图显示常驻区域。展示文件重编码为最长边不超过 2400 像素的 JPEG，不保存 EXIF。当前没有云端同步。

在专用模拟器运行 `.\gradlew.bat connectedDebugAndroidTest` 验证地标、边界、照片方向和 GPS 解析。
