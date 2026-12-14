# REVLINE · 驰修

## 第三版工作台

- 点击 REVLINE 字标返回官网。工作台和四个业务分类都在顶部。鼠标悬停、点击分类或按向下键可展开子菜单。按 Esc 收起。窄屏从右侧菜单展开分类。
- 右上角的铃铛保留消息和工单跳转。点击头像查看姓名、角色，进入个人中心或退出登录。
- 工作台首屏根据已有权限显示运营数据或常用入口。车主可直接预约，技师可直接申请领料。手机端列表按记录排列，字段标题跟随所选语言。
- 登录后 15 个页面各有一张独立的本地照片或影片截图。页面只加载当前场景，切换语言、筛选记录和打开弹窗不会重新播放转场。

## 启动与演示

- 第三版保留 18 秒的 911 GT3 RS 静音循环影片，移除首屏播放进度条。桌面和竖屏设备各有独立的本地视频和封面，系统开启减少动态效果后可手动播放。
- 这是原项目的前端改版，保留原有 Java 服务和数据库格式。首次打开官网默认使用英文。点击顶部的 EN / 中文可即时切换，选择保存在当前浏览器。
- 新版首页在 `/`。登录和注册在官网内打开，`/login` 和 `/register` 仍可直达。原工作台已移到 `/dashboard`。原有业务地址保持不变。
- 车主可从页面底部预约。演示账号和密码请看项目根目录 README 的初始化账号表。用户名快捷入口位于登录面板底部。右下角可暂停影片，系统开启“减少动态效果”时会改为静态画面和连续图文。
- 运行环境使用 JDK 17 和 Node.js 22 或 24。媒体和字体已随前端打包，首次安装软件依赖需联网或使用本地缓存。

在项目根目录打开终端，启动独立演示服务。以下命令用于 macOS 和 Linux。

```sh
cd backend
mkdir -p data
./mvnw -DskipTests package
SERVER_ADDRESS=127.0.0.1 SERVER_PORT=18081 AUTO_REPAIR_DB_PATH=./data/revline-demo.db \
JWT_SECRET="$(openssl rand -hex 32)" REDIS_ENABLED=false CORS_ALLOWED_ORIGINS=http://127.0.0.1:15174 \
java -jar target/auto-repair-backend-1.0.0.jar
```

另开终端，从根目录启动前端。

```sh
cd frontend
npm ci
VITE_API_TARGET=http://127.0.0.1:18081 VITE_WS_TARGET=ws://127.0.0.1:18081 \
./node_modules/.bin/vite --host 127.0.0.1 --port 15174 --strictPort
```

浏览器打开 [REVLINE 本机预览](http://127.0.0.1:15174)。此启动方式每次生成临时登录密钥，重启后重新登录即可。预约、车辆与工单保存在独立的 SQLite 数据库。

## 构建和验证

在 frontend 下运行 `npm run build` 和 `npm run test:e2e`。浏览器测试依赖上面打包的 JAR、JDK 17 和 Chrome 或 Playwright Chromium。测试创建独立的临时数据库，使用 15173 和 18080 端口。

- 用真实接口验证七个角色的登录，车主预约、智能预检、接车报价、实时消息、维修领料、检查、结算和交车。
- 验证中英文、七种角色的菜单与首屏操作、桌面悬停与键盘、手机折叠导航、列表标签、空数据、减少动态效果、影片循环、横竖屏切换、本地图片解码、弹窗键盘操作、注册回跳及越权拦截。
- 消息和状态由前端词典翻译。姓名、车辆、用户输入、维修记录、AI 输出和未知错误保留原文，结算始终使用人民币。

## 版本回退

第三版位于独立的 `feat/revline-ui` 分支。原始工作目录仍在 `main`。本地标签保存各版本的代码和媒体。数据库独立于版本切换，源码压缩包不包含 Git 历史和数据库。

| 版本 | 本地标签 | 提交 |
| --- | --- | --- |
| 初始课设 | `backup/before-revline-ui` | `2fdf658` |
| 第一版红色跑车 | `backup/revline-v1` | `0f798e7` |
| 第二版 GT3 RS 与左侧导航 | `backup/revline-v2` | `a0a3951` |

在新版工作区停止预览，确认 `git status --short` 没有未提交改动后，以下命令可以临时切换到第二版。

```sh
git switch --detach backup/revline-v2
```

使用以下命令回到第三版。切换后重新启动预览。

```sh
git switch feat/revline-ui
```

[媒体来源、调色与图片处理说明](./MEDIA.md)
