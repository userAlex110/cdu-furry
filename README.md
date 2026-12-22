# 成大毛茸茸 · CDU Furry

在成都大学十陵校区遇见一只猫，拍下它，记住它常去的地方。

**Android 第一版 · 本机体验**　[编译安装](android-app/README.md) · [设计指南](docs/design.md) · [项目进度](https://github.com/userAlex110/cdu-furry/issues) · [反馈问题](https://github.com/userAlex110/cdu-furry/issues/new)

<p>
  <img src="docs/screens/campus.png" width="23%" alt="喵地图上的宿舍和教学楼">
  <img src="docs/screens/location.png" width="23%" alt="模拟定位在12栋附近">
  <img src="docs/screens/search.png" width="23%" alt="搜索20栋A">
  <img src="docs/screens/photo.png" width="23%" alt="选猫咪并确认地点">
</p>

以上为模拟器截图，使用示例猫咪与模拟定位。公开下载页正在筹备，目前可从源码构建体验版。

## 第一次使用

1. **认猫。** 在猫谱按名字、花色或常驻区域找猫，打开档案查看照片与互动记录。
2. **记一次偶遇。** 首页拍照或点底栏「相册」，选猫咪、确认地点后保存。也可以不标位置。第一次记录可领取纪念票根。
3. **找一栋楼。** 打开喵地图，输入「12栋」查宿舍，输入「12教」查教学楼。右下角定位按钮只获取一次手机位置。19、20 栋的 A/B 分区由你手选。
4. **保留回忆。** 在「我的」查看票夹。当前照片会更新本机档案封面，票根可以导出到系统相册。

### 使用前请留意

- 内置档案、时间与投喂状态含演示数据。记录只在本机生效，不能据此判断一只猫现在在哪里、是否需要投喂或能否触摸。
- 图片优先读取拍摄地点。相册可能隐藏 GPS，旧照片只有在主动点「用当前位置」后才会使用手机位置。地图有参考导览图补绘的部分，楼栋结果供确认。
- 分享前请隐藏精确地点、个人信息和猫咪的隐蔽栖息处。反馈地图问题时，写明楼号和附近地标即可。

## 下一版

| 方向 | 下一次交付 |
| --- | --- |
| [Android 下载网站 #6](https://github.com/userAlex110/cdu-furry/issues/6) | 手机下载页、正式签名包校验、版本说明 |
| [微信公众号 #7](https://github.com/userAlex110/cdu-furry/issues/7) | 欢迎语、首发稿、投稿与撤稿流程 |
| [微信小程序 #8](https://github.com/userAlex110/cdu-furry/issues/8) | 从现有工程跑通成大版浏览、选图与地点确认 |
| [关注与桌面小组件 #9](https://github.com/userAlex110/cdu-furry/issues/9) | 关注喜欢的猫，桌面点头像打开档案 |
| [徽章设计验证 #10](https://github.com/userAlex110/cdu-furry/issues/10) | 三枚样稿、解锁规则、尺寸与状态验证 |

## 参与开发

- [Android 工程](android-app/) 使用 Kotlin 与 Jetpack Compose。[构建和地图数据说明](android-app/README.md)包含真机测试方法。
- [微信小程序](miniprogram/) 保留上游功能与奶油风界面原型。成大版尚未上线，未与 Android 互通。[工程索引](奶油极简版设计及开发指南.md)列出入口。
- [云函数](functionsEMAS/) 为原有小程序后端。后续服务方案跟踪 [#3](https://github.com/userAlex110/cdu-furry/issues/3)。
- 新功能先读[设计指南](docs/design.md)。提交界面改动时，请附小屏截图、空状态、权限拒绝时的表现与验证步骤。不要提交密钥、私人照片或真实定位日志。

## 来源与许可

本项目基于 [中大猫谱（笃行猫谱）](https://github.com/sysucats/zhongdamaopu) 二次开发，感谢原作者、设计者与志愿者。[上游项目说明与完整致谢](UPSTREAM.md) · [MPL-2.0](LICENSE)

校区地图数据 © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright)，按 [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/) 提供。建筑补绘参考[仓库内的成大导览图](android-app/app/src/main/res/drawable-nodpi/cdu_campus_map.jpg)。
