# emai-online

网页版邮件系统：多用户注册 / 登录，每个用户使用自己的 Resend API Key 通过 HTTP API 发送和接收邮件，并通过 Resend Webhook + 钉钉机器人接收「收到新邮件」等事件提醒。服务端不实现 SMTP / IMAP / POP3 协议层收发，邮件正文不落库。本文同时是项目说明文档和服务器安装部署文档。

## 1. 项目原理

### 1.1 分层与职责

| 层 | 技术 / 职责 |
|---|---|
| 前端 | Vue3 + Vite + Vue Router + Pinia + Axios，源码在 `vue3/`，构建产物输出到 `src/main/resources/static/` |
| 后端 | Spring Boot 2.7 + MyBatis + MySQL（Java 8），负责鉴权、配置管理与 Resend HTTP 调用编排 |
| 邮件服务 | Resend HTTP API（`https://api.resend.com`，`Authorization: Bearer {用户 API Key}`），不使用 Resend Java SDK |
| 数据存储 | MySQL 只存用户、收件箱配置、通知配置、Webhook 配置；邮件正文与收件列表实时从 Resend 拉取 |
| 通知 | 钉钉群机器人 Webhook（HTTP POST，`actionCard` 卡片）；Webhook 回调使用 Svix 风格 HMAC-SHA256 验签 |
| 日志 | Log4j2，写入运行目录 `log/`，按天滚动并保留 30 天 |

### 1.2 核心设计

- **自带密钥的多租户模式**：注册时用户提供自己的 Resend API Key，密码以 BCrypt 存储，API Key、Webhook `signing_secret`、钉钉地址与加签密钥均以 AES 加密后入库，不回显明文。
- **无邮件协议层**：发信调用 Resend `POST /emails`，收信调用 `GET /emails/receiving`，收件箱管理调用 `/inboxes`，全部由后端以用户解密后的 API Key 代理调用。
- **事件驱动通知**：用户在 Resend 创建独立 Webhook，事件回调到 `/api/webhook/resend/{userId}`；后端验签后按事件类型推送到用户配置的钉钉机器人。
- **安全边界**：业务接口使用 JWT 鉴权；Webhook 回调不依赖 JWT，依靠签名校验；配置中的密钥在接口返回时统一掩码为 `******`；钉钉卡片「查看详情」链接指向需要登录的邮件查看页，邮件按当前登录用户的 API Key 实时拉取，链接转发给其他用户通常无法查看。

## 2. 业务流程

### 2.1 注册与登录

`POST /api/auth/register`（username / password / resendApiKey）→ 密码 BCrypt 哈希、API Key AES 加密入库 → `POST /api/auth/login` 返回 JWT → 后续请求携带 `Authorization: Bearer {JWT}`。`GET /api/user/profile` 获取当前用户。除 `/api/auth/**` 与 `/api/webhook/resend/**` 外均需登录；JWT 过期或失效时前端拦截并跳转 `/login`。

### 2.2 收件箱与发信

`POST /api/inbox` 调用 Resend 创建收件箱，保存 `resend_inbox_id` 与邮箱地址；`GET /api/inbox` 列出，`DELETE /api/inbox/{id}` 删除。发信流程：

`POST /api/mail/send` → 解析 `from`（默认取当前用户的收件箱地址）→ 解密该用户的 Resend API Key → Resend `POST /emails` → 返回 Resend 消息 ID。邮件正文不落库。

### 2.3 收信与查看

`GET /api/mail/received` 以当前用户的收件箱地址调用 Resend `GET /emails/receiving` 拉取列表；`GET /api/mail/received/{id}` 实时拉取正文。钉钉卡片中的「查看详情」跳转到独立页面 `/mail/view/{email_id}`：未登录时先跳 `/login?redirect=/mail/view/{email_id}`，登录成功再跳回；页面展示主题、发件人、收件人、时间与正文（HTML / 纯文本切换）及附件元信息，适配钉钉内置浏览器窄屏，不套后台侧边栏。

### 2.4 Webhook 与通知

1. `POST /api/webhook` 在 Resend 创建 Webhook，`endpoint` 自动拼为 `{app.public-base-url}/api/webhook/resend/{当前用户ID}`，默认订阅 `email.received` 等事件；返回的 `signing_secret` 加密存入 `sys_webhook_config`，不回显。
2. Resend 推送事件 → `POST /api/webhook/resend/{userId}` → 使用**原始请求体字节**（UTF-8 还原）和 `svix-id` / `svix-timestamp` / `svix-signature` 做 HMAC-SHA256 验签，失败返回 401。
3. 验签通过 → 解析 `type` 与 `data` → 调用钉钉机器人推送 `actionCard`，按字段展示事件类型、主题、发件人、收件人、接收邮箱、时间、附件数、邮件 ID、消息 ID，不在卡片内展示正文；`data` 含 `email_id` 时附「查看详情」按钮。
4. 钉钉机器人支持「加签」：通知配置保存加密的 `SEC` 密钥，推送前生成毫秒级 `timestamp` 与 `sign` 查询参数；未配置时兼容关键词 / IP 白名单模式。机器人 HTTP 200 但业务码 `errcode` 非 0 会被记为推送被拒绝并记录 WARN 日志。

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

统一响应结构为 `{"code":0,"msg":"ok","data":...}`，非 0 表示业务错误。服务默认端口 `8080`，业务接口前缀 `/api`。

## 3. 安装部署约定

| 项 | 值 | 说明 |
|---|---|---|
| 部署目录 | `/opt/emai-online` | 放置 JAR、建表脚本、可选外部配置 |
| 运行用户 | `emai` | 禁止登录的系统用户 |
| 应用日志目录 | `${运行目录}/log`，systemd 默认 `/opt/emai-online/log` | Log4j2 应用日志，按天滚动 |
| systemd 标准输出/错误目录 | `/var/log/emai-online` | 控制台 / JVM 输出 |
| 服务名 | `emai-online.service` | systemd 单元名 |
| 部署包 | `target/emai-online-deploy.zip` | `mvn package` 自动生成，含 JAR / 脚本 / 服务文件 |
| 产物 | `target/emai-online.jar` | `pom.xml` 中 `finalName` 固定 |

> 下面路径可按实际情况调整，但需与 `deploy/emai-online.service` 中的路径保持一致。

## 4. 环境要求

| 软件 | 版本 | 说明 |
|---|---|---|
| JDK | 8 | 运行可执行 JAR（`/usr/bin/java`） |
| MySQL | 5.7 / 8.0 | 存储用户、收件箱、通知与 Webhook 配置 |
| systemd | — | CentOS 7+ / Ubuntu 16.04+ 默认自带 |
| Node.js | 16+ | 仅当需要重新构建前端时 |

以 Ubuntu/Debian 为例安装 JDK：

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

2. 创建数据库（**名称需与 `application.yml` 中 `spring.datasource.url` 一致**，默认为 `mail_online`）：

```sql
CREATE DATABASE mail_online DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> 注意：早期文档中曾出现 `emai_online`，当前 `application.yml` 实际使用 `mail_online`，请以 `application.yml` 为准。

3. 导入建表脚本：

```bash
mysql -u root -p mail_online < /opt/emai-online/schema.sql
```

> 建表脚本源文件为 `src/main/resources/schema.sql`。配置为 `spring.sql.init.mode=never`，应用启动时**不会**自动建表，必须手动导入。
>
> 从旧版本升级：若数据库已存在 `sys_notify_config` 表，需手动新增加签密钥列，否则更新通知配置会报 `Unknown column 'secret'`：
> `ALTER TABLE sys_notify_config ADD COLUMN secret VARCHAR(512) DEFAULT NULL COMMENT 'AES 加密后的钉钉加签密钥' AFTER webhook_url;`

## 6. 配置修改

打包前编辑 `src/main/resources/application.yml`，重点项：

- `spring.datasource.url/username`：数据库连接地址、账号；密码通过环境变量 `DB_PASSWORD` 注入（占位默认值 `change-me`）。
- `app.jwt.secret`：JWT 签名密钥，通过环境变量 `JWT_SECRET` 注入，至少 32 字符随机字符串。
- `app.crypto.aes-key`：AES 密钥，通过环境变量 `AES_KEY` 注入，长度严格为 16 / 24 / 32 字符。
- `app.public-base-url`：系统对外可访问的公网地址（如 `https://mail.example.com`），用于 Resend Webhook 回调，Resend 需能从公网访问。
- `app.allowed-origins`：允许的前端域名，多个用逗号分隔。
- `resend.base-url` / `resend.user-agent`：一般保持默认。

> 开源版本 `application.yml` 中的密码与密钥均为占位符，不含真实凭证。生产环境务必通过环境变量（`DB_PASSWORD` / `JWT_SECRET` / `AES_KEY`）注入真实值，或使用下方外部配置覆盖，禁止使用占位默认值上生产。每个用户应在注册时提供自己的 Resend API Key。

**外部配置（推荐，避免改代码重新打包）**：把 `application.yml` 放到 `/opt/emai-online/config/`，并在服务文件 `ExecStart` 末尾追加：

```
--spring.config.additional-location=optional:file:/opt/emai-online/config/
```

日志配置位于 `src/main/resources/log4j2.xml`，随 JAR 一起打包；默认写入 JVM 运行目录下的 `log/`，无需在 `application.yml` 中额外配置。当天活动日志文件为 `emai-online.log`，跨天归档为 `emai-online-yyyy-MM-dd-*.log`，超过 30 天自动清理。

## 7. 构建前端

仅在需要更新前端时执行（首次部署若已有构建产物可跳过）：

```bash
cd vue3
npm install
npm run build
```

产物写入 `../src/main/resources/static`（构建时自动清空该目录）。Spring Boot 从 `classpath:/static/` 提供页面，后端对非 API 路由执行 `forward:/index.html`，刷新 `/mail/inbox` 等地址不会出现 404。修改前端源码后必须重新执行 `npm run build` 并重新打包。

## 8. 打包后端（由开发者执行）

```bash
mvn clean package
```

`package` 阶段会依次产出：

- `target/emai-online.jar`：可执行 JAR（文件名由 `pom.xml` 的 `finalName` 固定，包含 `BOOT-INF/classes/static` 前端资源）。
- `target/emai-online-deploy.zip`：**部署包**，由 `maven-assembly-plugin` 按 `src/assembly/deploy.xml` 自动生成，解压后结构如下：

```
emai-online-deploy/
├── emai-online.jar          # 可执行 JAR
├── start.sh                 # 启动脚本（已设可执行权限，java -jar 启动）
├── emai-online.service      # systemd 服务文件
├── application.yml          # 配置模板（请按环境修改后再用）
├── schema.sql               # 建表脚本
└── README.MD                # 本说明与安装部署文档
```

> 只需把 `emai-online-deploy.zip` 上传到服务器，解压即可获得全部部署文件，无需逐个 `scp`。

本地也可直接运行 `java -jar target/emai-online.jar`，浏览器访问 `http://localhost:8080/`，登录页为 `/login`。

## 9. 上传与部署目录

在服务器上创建运行用户与目录（禁止登录）：

```bash
sudo useradd -r -s /sbin/nologin emai
sudo mkdir -p /opt/emai-online /opt/emai-online/log /var/log/emai-online /opt/emai-online/config
sudo chown -R emai:emai /opt/emai-online /var/log/emai-online
```

将部署包上传到服务器并解压（以下在本地执行 `scp`、在服务器解压）：

```bash
# 本地上传部署包
scp target/emai-online-deploy.zip user@server:/tmp/

# 服务器解压到部署目录，保留 zip 内的 emai-online-deploy/ 顶层目录
cd /tmp
unzip emai-online-deploy.zip
sudo cp -r emai-online-deploy/. /opt/emai-online/
```

> 若未使用部署包，也可手动放置 `target/emai-online.jar`、`src/main/resources/schema.sql` 等文件，效果相同。

按需修改配置：将解压出的 `application.yml` 放到 `/opt/emai-online/config/` 作为外部配置，或按第 6 节直接改 JAR 内置配置。

在服务器上校正属主：

```bash
sudo chown -R emai:emai /opt/emai-online
```

## 10. 安装 systemd 服务

1. 复制服务文件（来自部署包解压目录）：

```bash
sudo cp /opt/emai-online/emai-online.service /etc/systemd/system/emai-online.service
```

> 若不使用 systemd，也可直接运行启动脚本：`/opt/emai-online/start.sh`（前台）或 `nohup /opt/emai-online/start.sh > /var/log/emai-online/console.log 2>&1 &`（后台）。脚本支持 `JAVA_OPTS` 环境变量覆盖 JVM 参数，剩余参数会透传给 Spring Boot；应用业务日志仍写入运行目录下的 `log/`。

2. 确认 Java 路径（默认 `/usr/bin/java`）：

```bash
which java
sudo vi /etc/systemd/system/emai-online.service
```

若不同，修改 `ExecStart` 中的 java 路径。**若系统 systemd 版本低于 240**，注释掉 `StandardOutput` / `StandardError` 两行，改用 journal 日志（见第 11 节）。

3. 重载 systemd 并启动：

```bash
sudo systemctl daemon-reload
sudo systemctl enable emai-online    # 开机自启
sudo systemctl start emai-online
sudo systemctl status emai-online
```

看到 `active (running)` 即启动成功，浏览器访问 `http://服务器IP:8080/`，登录页为 `/login`。服务文件使用 `WorkingDirectory=/opt/emai-online`，因此 Log4j2 应用日志位于 `/opt/emai-online/log/`。

## 11. 常用运维命令

```bash
sudo systemctl stop emai-online        # 停止
sudo systemctl restart emai-online     # 重启
sudo systemctl disable emai-online     # 取消开机自启
sudo systemctl status emai-online      # 查看状态

# 应用业务日志（Log4j2，按天滚动）
tail -f /opt/emai-online/log/emai-online.log
ls -lt /opt/emai-online/log | head

# 控制台 / JVM 输出（服务文件使用 append 输出时）
tail -f /var/log/emai-online/app.log
tail -f /var/log/emai-online/error.log

# 控制台输出（注释了 append 输出、使用 journal 时）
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
| 端口被占用 | `ss -lntp \| grep 8080`，或调整 `application.yml` 的 `server.port` |
| 数据库连接失败 | 确认 MySQL 运行、账号密码正确、`mail_online` 库存在、JAR 内配置正确 |
| 前端页面 404 | 确认已执行 `npm run build` 且静态资源已打入 JAR |
| 刷新 `/mail/inbox` 404 | 后端已配置 `forward:/index.html`，确认请求的域名/端口正确 |
| Webhook 收不到回调 | 确认 `app.public-base-url` 公网可达、已订阅 `email.received` 事件、`enabled=true` |
| 收信无机器人通知 | 查看后端 WARN 日志（验签失败、机器人业务码非 0 等）；钉钉启用「加签」时确认通知设置中的 `SEC` 密钥与机器人安全设置一致，详见第 2.4 节 |
| 通知配置无法保存 | 若为旧库缺少 `secret` 列，按第 5 节执行 `ALTER TABLE` 升级 |

> 收信通知完全依赖 Resend 回调链路：`Resend 推送事件 → POST /api/webhook/resend/{userId} → Svix 验签 → 分发通知 → 调用机器人 Webhook`。`app.public-base-url` 默认 `http://localhost:8080` 仅本机可用，Resend 无法回调，生产必须配置为公网可访问地址。

## 14. 开源仓库与持续集成

- 仓库地址：`https://github.com/Wzt1714/emai-online.git`
- 远端仓库仅包含可运行代码：`pom.xml`、`src/`、`vue3/`、`deploy/`、`scripts/`、`.github/` 与本文档。`LLM/`、`blog/`、`.codebuddy/`、`.idea/`、`doc/` 为本地设计 / 教程 / 工具目录，不推送到远端。
- `.github/workflows/build.yml` 在**每次推送**时触发：分别编译 Vue 前端与 Spring Boot 后端；**打包前执行 `scripts/desensitize.sh` 脱敏**，并校验无真实凭证残留。普通提交仅做构建校验，产物不刻意存储。
- 推送标签（如 `git tag v1.0.0 && git push origin v1.0.0`）时，额外把该版本产物上传到对应的 GitHub Release（自动创建并生成发布说明），文件名带标签：
  - `emai-online-frontend-${TAG}.zip`：前端静态资源
  - `emai-online-backend-${TAG}.tar.gz`：后端部署包（JAR + 启动脚本 + systemd 服务 + 配置模板）
  - `emai-online-deploy-${TAG}.zip`：`mvn package` 由 assembly 生成的部署包
- 脱敏规则覆盖 `re_`、`whsec_`、`sk-` 开头的密钥以及钉钉 `access_token=`，命中后统一替换为 `*_REDACTED_*` 占位符；`application.yml` 中的数据库密码、JWT secret、AES key 始终使用环境变量占位符，不含真实值。

## 15. 相关文档

- 项目框架与目录约定：本地开发文档 `LLM/FRAME.MD`（不随开源仓库发布）
- 前端设计规范：本地开发文档 `LLM/DESIGN.MD`
- Resend API 参考文档：本地开发文档 `LLM/api/**`
- 从零搭建教程：本地开发文档 `blog/README.md`（不随开源仓库发布；按国内服务器限制说明备案与邮件端口，并采用 `8080` 直连、不引入 Nginx 反向代理；图片清单见 `blog/img_list.txt`）

> 本文档同时替代原 `doc/INSTALL.md` 与原 `README.MD`；部署包内携带的文件名统一为 `README.MD`，与 systemd 服务文件中的 `Documentation=file:///opt/emai-online/README.MD` 保持一致。
