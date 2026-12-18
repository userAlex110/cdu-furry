# 成大 Furry 移动端原型

独立于旧版小程序。在 mobile 目录运行 npm ci，推荐使用 Node 22 或 24。

- npm run dev:h5 启动手机网页开发服务
- npm run build:h5 生成 dist/build/h5，用静态 HTTP 服务访问
- npm run build:mp-weixin 生成 dist/build/mp-weixin。在微信开发者工具导入这个目录，选择测试号或使用自己的小程序 AppID。仓库根目录指向旧版。
- npm run dev:mp-weixin 持续编译到 dist/dev/mp-weixin

首页、发现、收藏、我的共用 pages/home。可按名字、地点、毛色搜索，组合筛选，查看档案，随机切换和收藏。收藏仅保存在本机。尚未连接登录、投稿、审核或云数据库。

8 个虚构档案位于 src/pages/home.vue。演示照片来自 Unsplash，来源见 photos.txt，上线前换成已授权的校园照片与核实后的档案。图标使用 Lucide，许可见 lucide-LICENSE。

微信端验收时检查胶囊避让、底部安全区、插画显示、收藏持久化和弹层关闭。H5 测试不能代替微信真机测试。
