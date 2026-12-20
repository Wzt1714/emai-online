# emai-online

网页版邮件系统。支持多用户注册登录，每个用户拿自己的 Resend API Key 走 HTTP API 收发邮件，靠 Resend Webhook 加钉钉机器人把"收到新邮件"这种事推给你。服务器不碰 SMTP / IMAP / POP3 协议层，邮件正文也不落库。这份文档既是项目说明，也是服务器安装部署手册。

## 1. 项目原理

### 1.1 分层与职责

| 层 | 技术 / 职责 |
|---|---|
| 前端 | Vue3 + Vite + Vue Router + Pinia + Axios，源码在 `vue3/`，构建产物输出到 `src/main/resources/static/` |
| 后端 | Spring Boot 2.7 + MyBatis + MySQL（Java 8），负责鉴权、配置管理与 Resend HTTP 调用编排 |
| 邮件服务 | Resend HTTP API（`https://api.resend.com`，`Authorization: Bearer {用户 API Key}`），不使用 Resend Java SDK |
| 数据存储 | MySQL 只存用户、收件箱配置、通知配置、Webhook 配置；邮件正文与收件列表实时从 Resend 拉取 |
| 通知 | 钉钉群机器人 Webhook（HTTP POST，`actionCard` 卡片）；Webhook 回调用 Svix 风格 HMAC-SHA256 验签 |
| 日志 | Log4j2，写入运行目录 `log/`，按天滚动并保留 30 天 |

### 1.2 核心设计

- **自带密钥的多租户**：注册时填你自己的 Resend API Key。密码用 BCrypt 存，API Key、Webhook 的 `signing_secret`、钉钉地址与加签密钥统统 AES 加密入库，接口里看不到明文。
- **没有邮件协议层**：发信走 Resend `POST /emails`，收信走 `GET /emails/receiving`，收件箱管理走 `/inboxes`，全由后端拿用户解密后的 API Key 代理调用。
- **事件驱动通知**：每个用户在 Resend 建独立 Webhook，事件回调打到 `/api/webhook/resend/{userId}`。后端验签通过后，按事件类型推到该用户配的钉钉机器人。
- **安全边界**：业务接口用 JWT 鉴权；Webhook 回调不靠 JWT，只认签名。配置里的密钥返回时一律掩码成 `******`。钉钉卡片里的「查看详情」指向需要登录的邮件页，邮件按当前登录用户的 API Key 实时拉，把链接转发给别人基本看不了。

## 2. 业务流程

### 2.1 注册与登录

`POST /api/auth/register`（username / password / resendApiKey）→ 密码 BCrypt 哈希、API Key AES 加密入库 → `POST /api/auth/login` 返回 JWT → 之后请求带 `Authorization: Bearer {JWT}`。`GET /api/user/profile` 拿当前用户。除 `/api/auth/**` 和 `/api/webhook/resend/**` 外都要登录；JWT 过期或失效，前端拦截后跳 `/login`。

### 2.2 收件箱与发信

`POST /api/inbox` 调 Resend 建收件箱，存 `resend_inbox_id` 和邮箱地址；`GET /api/inbox` 列出，`DELETE /api/inbox/{id}` 删除。发信流程：

`POST /api/mail/send` → 解析 `from`（默认取当前用户的收件箱地址）→ 解密该用户的 Resend API Key → Resend `POST /emails` → 返回 Resend 消息 ID。邮件正文不落库。

### 2.3 收信与查看

`GET /api/mail/received` 拿当前用户的收件箱地址调 Resend `GET /emails/receiving` 拉列表；`GET /api/mail/received/{id}` 实时拉正文。钉钉卡片里的「查看详情」跳到独立页 `/mail/view/{email_id}`：没登录就先跳 `/login?redirect=/mail/view/{email_id}`，登录成功再跳回来。这页展示主题、发件人、收件人、时间和正文（HTML / 纯文本切换）加附件元信息，按钉钉内置浏览器的窄屏适配，不套后台侧边栏。

### 2.4 Webhook 与通知

1. `POST /api/webhook` 在 Resend 建 Webhook，`endpoint` 自动拼成 `{app.public-base-url}/api/webhook/resend/{当前用户ID}`，默认订阅 `email.received` 等事件；返回的 `signing_secret` 加密存进 `sys_webhook_config`，不回显。
2. Resend 推事件 → `POST /api/webhook/resend/{userId}` → 拿**原始请求体字节**（UTF-8 还原）配合 `svix-id` / `svix-timestamp` / `svix-signature` 做 HMAC-SHA256 验签，失败返回 401。
3. 验签过了 → 解析 `type` 和 `data` → 调钉钉机器人推 `actionCard`，按字段摆出事件类型、主题、发件人、收件人、接收邮箱、时间、附件数、邮件 ID、消息 ID，卡片里不放正文；`data` 带 `email_id` 时加「查看详情」按钮。
4. 钉钉机器人支持「加签」：通知配置存加密的 `SEC` 密钥，推之前生成毫秒级 `timestamp` 和 `sign` 查询参数；没配就不加签，兼容关键词 / IP 白名单模式。机器人 HTTP 200 但业务码 `errcode` 非 0，会记成推送被拒并打 WARN 日志。

### 2.5 主要接口

| 模块 | 方法 | 路径 |
|---|---|---|
| 认证 | POST | `/api/auth/register`、`/api/auth/login` |
| 用户 | GET | `/api/user/profile` |
| 收件箱 | POST / GET / DELETE | `/api/inbox`、`/api/inbox/{id}` |
| 邮件 | POST / GET | `/api/mail/send`、`/api/mail/received`、`/api/mail/received/{id}` |
| 通知 | POST / GET | `/api/notify/config` |
| Webhook | POST / GET / PATCH / DELETE | `/api/webhook`，另有事件查询 / 重放、signing_secret 轮换 |
| 回调 | POST | `/api/webhook/resend/{userId}` |

统一响应结构 `{"code":0,"msg":"ok","data":...}`，非 0 就是业务错误。服务默认端口 `8080`，业务接口前缀 `/api`。

## 3. 安装部署约定

| 项 | 值 | 说明 |
|---|---|---|
| 部署目录 | `/opt/emai-online` | 放 JAR、建表脚本、可选外部配置 |
| 运行用户 | `emai` | 禁止登录的系统用户 |
| 应用日志目录 | `${运行目录}/log`，systemd 默认 `/opt/emai-online/log` | Log4j2 应用日志，按天滚动 |
| systemd 标准输出/错误目录 | `/var/log/emai-online` | 控制台 / JVM 输出 |
| 服务名 | `emai-online.service` | systemd 单元名 |
| 部署包 | `target/emai-online-deploy.zip` | `mvn package` 自动生成，含 JAR / 脚本 / 服务文件 |
| 产物 | `target/emai-online.jar` | `pom.xml` 里 `finalName` 固定 |

> 下面这些路径可以按实际情况调，但调完要跟 `deploy/emai-online.service` 里的保持一致。

## 4. 环境要求

| 软件 | 版本 | 说明 |
|---|---|---|
| JDK | 8 | 跑可执行 JAR（`/usr/bin/java`） |
| MySQL | 5.7 / 8.0 | 存用户、收件箱、通知与 Webhook 配置 |
| systemd | — | CentOS 7+ / Ubuntu 16.04+ 默认自带 |
| Node.js | 16+ | 只有要重新构建前端时才需要 |

Ubuntu/Debian 装 JDK：

```bash
sudo apt update
sudo apt install -y openjdk-8-jdk
java -version
```

## 5. 数据库准备

1. 登录 MySQL：

```bash
mysql -u root -p
```

2. 建库（**名字要跟 `application.yml` 里 `spring.datasource.url` 对上**，默认 `mail_online`）：

```sql
CREATE DATABASE mail_online DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> 早期文档里出现过 `emai_online`，当前 `application.yml` 实际用 `mail_online`，以 `application.yml` 为准。

3. 导入建表脚本：

```bash
mysql -u root -p mail_online < /opt/emai-online/schema.sql
```

> 建表脚本源文件是 `src/main/resources/schema.sql`。配置里 `spring.sql.init.mode=never`，应用启动**不会**自动建表，必须手动导。
>
> 旧版本升级：要是库里已经有 `sys_notify_config` 表，得手动加上签密钥列，不然更新通知配置会报 `Unknown column 'secret'`：
> `ALTER TABLE sys_notify_config ADD COLUMN secret VARCHAR(512) DEFAULT NULL COMMENT 'AES 加密后的钉钉加签密钥' AFTER webhook_url;`

## 6. 配置修改

打包前编辑 `src/main/resources/application.yml`，几个重点：

- `spring.datasource.url/username`：数据库连接地址、账号；密码走环境变量 `DB_PASSWORD` 注入（占位默认值 `change-me`）。
- `app.jwt.secret`：JWT 签名密钥，走环境变量 `JWT_SECRET` 注入，至少 32 字符的随机串。
- `app.crypto.aes-key`：AES 密钥，走环境变量 `AES_KEY` 注入，长度必须 16 / 24 / 32 字符。
- `app.public-base-url`：系统对外能访问的公网地址（比如 `https://mail.example.com`），给 Resend Webhook 回调用，Resend 得从公网能访问到。
- `app.allowed-origins`：允许的前端域名，多个用逗号隔开。
- `resend.base-url` / `resend.user-agent`：一般不用动。

> 开源版 `application.yml` 里的密码和密钥都是占位符，没真实凭证。生产环境一定通过环境变量（`DB_PASSWORD` / `JWT_SECRET` / `AES_KEY`）注入真值，或者用下面的外部配置覆盖，别拿占位默认值上生产。每个用户注册时填自己的 Resend API Key。

**外部配置（推荐，省得改代码重新打包）**：把 `application.yml` 放到 `/opt/emai-online/config/`，在服务文件 `ExecStart` 末尾加：

```
--spring.config.additional-location=optional:file:/opt/emai-online/config/
```

日志配置在 `src/main/resources/log4j2.xml`，跟 JAR 一起打包；默认写到 JVM 运行目录下的 `log/`，`application.yml` 里不用再配。当天活动日志叫 `emai-online.log`，跨天归档成 `emai-online-yyyy-MM-dd-*.log`，超过 30 天自动清。

## 7. 构建前端

只有要更新前端时才做（首次部署如果已有构建产物可以跳过）：

```bash
cd vue3
npm install
npm run build
```

产物写到 `../src/main/resources/static`（构建时会自动清空这个目录）。Spring Boot 从 `classpath:/static/` 提供页面，后端对非 API 路由做 `forward:/index.html`，刷新 `/mail/inbox` 这种地址不会 404。改了前端源码必须重新 `npm run build` 再重新打包。

## 8. 打包后端（开发者执行）

```bash
mvn clean package
```

`package` 阶段依次产出：

- `target/emai-online.jar`：可执行 JAR（文件名由 `pom.xml` 的 `finalName` 固定，含 `BOOT-INF/classes/static` 前端资源）。
- `target/emai-online-deploy.zip`：**部署包**，由 `maven-assembly-plugin` 按 `src/assembly/deploy.xml` 自动生成，解压后是这样：

```
emai-online-deploy/
├── emai-online.jar          # 可执行 JAR
├── start.sh                 # 启动脚本（已设可执行权限，java -jar 启动）
├── emai-online.service      # systemd 服务文件
├── application.yml          # 配置模板（请按环境修改后再用）
├── schema.sql               # 建表脚本
└── README.MD                # 本说明与安装部署文档
```

> 把 `emai-online-deploy.zip` 传到服务器解压就拿到全部部署文件，不用一个个 `scp`。

本地也能直接跑 `java -jar target/emai-online.jar`，浏览器开 `http://localhost:8080/`，登录页在 `/login`。

## 9. 上传与部署目录

在服务器上建运行用户和目录（禁止登录）：

```bash
sudo useradd -r -s /sbin/nologin emai
sudo mkdir -p /opt/emai-online /opt/emai-online/log /var/log/emai-online /opt/emai-online/config
sudo chown -R emai:emai /opt/emai-online /var/log/emai-online
```

把部署包传上去解压（下面本地执行 `scp`、服务器解压）：

```bash
# 本地上传部署包
scp target/emai-online-deploy.zip user@server:/tmp/

# 服务器解压到部署目录，保留 zip 内 emai-online-deploy/ 顶层目录
cd /tmp
unzip emai-online-deploy.zip
sudo cp -r emai-online-deploy/. /opt/emai-online/
```

> 没用部署包也行，手动放 `target/emai-online.jar`、`src/main/resources/schema.sql` 这些文件，效果一样。

按需改配置：把解压出来的 `application.yml` 放到 `/opt/emai-online/config/` 当外部配置，或者按第 6 节直接改 JAR 内置配置。

服务器上校正属主：

```bash
sudo chown -R emai:emai /opt/emai-online
```

## 10. 安装 systemd 服务

1. 复制服务文件（来自部署包解压目录）：

```bash
sudo cp /opt/emai-online/emai-online.service /etc/systemd/system/emai-online.service
```

> 不用 systemd 也行，直接跑启动脚本：`/opt/emai-online/start.sh`（前台）或 `nohup /opt/emai-online/start.sh > /var/log/emai-online/console.log 2>&1 &`（后台）。脚本支持 `JAVA_OPTS` 环境变量覆盖 JVM 参数，剩下的参数会透传给 Spring Boot；应用业务日志还是写到运行目录下的 `log/`。

2. 确认 Java 路径（默认 `/usr/bin/java`）：

```bash
which java
sudo vi /etc/systemd/system/emai-online.service
```

不一样就改 `ExecStart` 里的 java 路径。**systemd 版本低于 240** 的话，注释掉 `StandardOutput` / `StandardError` 两行，改用 journal 日志（见第 11 节）。

3. 重载 systemd 并启动：

```bash
sudo systemctl daemon-reload
sudo systemctl enable emai-online    # 开机自启
sudo systemctl start emai-online
sudo systemctl status emai-online
```

看到 `active (running)` 就是起来了，浏览器开 `http://服务器IP:8080/`，登录页在 `/login`。服务文件用 `WorkingDirectory=/opt/emai-online`，所以 Log4j2 应用日志在 `/opt/emai-online/log/`。

## 11. 常用运维命令

```bash
sudo systemctl stop emai-online        # 停止
sudo systemctl restart emai-online     # 重启
sudo systemctl disable emai-online     # 取消开机自启
sudo systemctl status emai-online      # 看状态

# 应用业务日志（Log4j2，按天滚动）
tail -f /opt/emai-online/log/emai-online.log
ls -lt /opt/emai-online/log | head

# 控制台 / JVM 输出（服务文件用 append 输出时）
tail -f /var/log/emai-online/app.log
tail -f /var/log/emai-online/error.log

# 控制台输出（注释了 append 输出、用 journal 时）
journalctl -u emai-online -f
journalctl -u emai-online -e --no-pager
```

## 12. 升级步骤

```bash
sudo systemctl stop emai-online
sudo cp target/emai-online.jar /opt/emai-online/emai-online.jar
sudo mkdir -p /opt/emai-online/log
sudo chown -R emai:emai /opt/emai-online
sudo systemctl start emai-online
sudo systemctl status emai-online
```

## 13. 故障排查

| 现象 | 排查方向 |
|---|---|
| 服务启动失败 | `systemctl status emai-online`、`journalctl -u emai-online -e`、`/opt/emai-online/log/emai-online.log` |
| 端口被占用 | `ss -lntp \| grep 8080`，或调 `application.yml` 的 `server.port` |
| 数据库连接失败 | 确认 MySQL 在跑、账号密码对、`mail_online` 库存在、JAR 内配置正确 |
| 前端页面 404 | 确认执行了 `npm run build` 且静态资源打进了 JAR |
| 刷新 `/mail/inbox` 404 | 后端已配 `forward:/index.html`，确认请求的域名/端口对 |
| Webhook 收不到回调 | 确认 `app.public-base-url` 公网可达、已订阅 `email.received` 事件、`enabled=true` |
| 收信没机器人通知 | 看后端 WARN 日志（验签失败、机器人业务码非 0 等）；钉钉开了「加签」的话，确认通知设置里的 `SEC` 密钥跟机器人安全设置一致，详见第 2.4 节 |
| 通知配置存不上 | 旧库缺 `secret` 列的话，按第 5 节执行 `ALTER TABLE` 升级 |

> 收信通知完全靠 Resend 回调链路：`Resend 推事件 → POST /api/webhook/resend/{userId} → Svix 验签 → 分发通知 → 调机器人 Webhook`。`app.public-base-url` 默认 `http://localhost:8080` 只本机能用，Resend 回调不进来，生产必须配成公网可达的地址。

## 14. 开源仓库与持续集成

- 仓库地址：`https://github.com/Wzt1714/emai-online.git`
- 远端仓库只放可运行代码：`pom.xml`、`src/`、`vue3/`、`deploy/`、`scripts/`、`.github/` 和本文档。`LLM/`、`blog/`、`.codebuddy/`、`.idea/`、`doc/` 是本地设计 / 教程 / 工具目录，不推到远端。
- `.github/workflows/build.yml` 每次**推送**都触发：分别编译 Vue 前端和 Spring Boot 后端；**打包前先跑 `scripts/desensitize.sh` 脱敏**，再校验没有真实凭证残留。普通提交只做构建校验，产物不刻意存。
- 推标签（比如 `git tag v1.0.0 && git push origin v1.0.0`）时，额外把该版本产物传到对应的 GitHub Release（自动创建并生成发布说明），文件名带标签：
  - `emai-online-frontend-${TAG}.zip`：前端静态资源
  - `emai-online-backend-${TAG}.tar.gz`：后端部署包（JAR + 启动脚本 + systemd 服务 + 配置模板）
  - `emai-online-deploy-${TAG}.zip`：`mvn package` 由 assembly 生成的部署包
- 脱敏规则覆盖 `re_`、`whsec_`、`sk-` 开头的密钥和钉钉 `access_token=`，命中后统一换成 `*_REDACTED_*` 占位符；`application.yml` 里的数据库密码、JWT secret、AES key 始终用环境变量占位符，不含真实值。

## 15. 相关文档

- 项目框架与目录约定：本地开发文档 `LLM/FRAME.MD`（不随开源仓库发布）
- 前端设计规范：本地开发文档 `LLM/DESIGN.MD`
- Resend API 参考文档：本地开发文档 `LLM/api/**`
- 从零搭建教程：本地开发文档 `blog/README.md`（不随开源仓库发布；按国内服务器限制说明备案与邮件端口，采用 `8080` 直连、不引入 Nginx 反向代理；也说明从 GitHub Release 直接下载现成部署包，图片已随附，清单见 `blog/img_list.txt`）

> 本文档同时替代原 `doc/INSTALL.md` 与原 `README.MD`；部署包内携带的文件名统一为 `README.MD`，跟 systemd 服务文件里的 `Documentation=file:///opt/emai-online/README.MD` 保持一致。
