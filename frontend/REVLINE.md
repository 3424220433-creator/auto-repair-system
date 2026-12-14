# REVLINE · 驰修

## 启动与演示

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
- 验证中英文、手机导航、减少动态效果、弹窗键盘操作、注册回跳、越权拦截和管理员入口。
- 消息和状态由前端词典翻译。姓名、车辆、用户输入、维修记录、AI 输出和未知错误保留原文，结算始终使用人民币。

## 版本回退

原始工作目录保留在 main 的 `2fdf658`，可直接切回原目录运行。新版在单独的 `feat/revline-ui` 分支，备份标签是 `backup/before-revline-ui`。在新版工作目录、工作区干净时，可用以下方式临时查看备份，再切回新版。切换之前先停止预览。Git 标签只保存源代码，不包含数据库。

```sh
git switch --detach backup/before-revline-ui
git switch feat/revline-ui
```

[媒体、字体和生成提示词](./MEDIA.md)
