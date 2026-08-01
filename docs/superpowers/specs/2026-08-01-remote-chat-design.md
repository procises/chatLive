# 远程聊天软件设计规格

日期：2026-08-01
状态：已评审，进入实现

## 1. 目标与范围

做一个可运行的远程聊天软件，实现：

- 账号注册、登录、登出，消息按用户区分来源。
- 文本消息远程发送、接收、解析、历史查询。
- 语音消息录音、上传、远端解析、接收、播放。
- 服务端使用本机 Docker 部署，MySQL 保存历史，Redis 保存在线状态。
- 第一版为单一公共聊天室，不做好友、群、私聊、已读回执、语音转文字。

## 2. 技术选型

| 层 | 选型 | 理由 |
| --- | --- | --- |
| Android 客户端 | Kotlin + XML + Material Components | 结构直观、构建稳定，适合学习与后续扩展 |
| 网络库 | OkHttp | HTTP 上传 + WebSocket 统一使用 |
| 语音录制/播放 | MediaRecorder / MediaPlayer | Android 原生能力，无需额外 SDK |
| 服务端 | Java 21 + Spring Boot 3.3 + Spring Cloud 2023 | 用户指定的 Java 技术栈，生态成熟 |
| 注册中心 | Spring Cloud Netflix Eureka | 服务发现，微服务骨架的一部分 |
| 网关 | Spring Cloud Gateway | 统一 REST/WebSocket 入口和路由 |
| 数据库 | MySQL 8 | 保存用户和消息历史 |
| 缓存/在线状态 | Redis 7 | 在线用户集合、短会话心跳 |
| 文件存储 | 后端 Docker 卷 + 静态文件服务 | 无外部云，语音文件先存本机 |
| 编排 | Docker Compose | 一键启动 gateway/chat-service/eureka/mysql/redis |

## 3. 总体架构

```mermaid
flowchart LR
    A[Android App] -->|HTTP/WebSocket :8080| G[Spring Cloud Gateway]
    G -->|lb://chat-service| B[chat-service :8080]
    B --> C[(MySQL)]
    B --> D[(Redis)]
    B --> E[uploads 卷]
    B -->|注册| F[Eureka :8761]
    G -->|注册| F
```

数据流：

1. 客户端注册/登录，服务端签发 JWT。
2. 客户端通过 WebSocket 建立长连接，携带 JWT。
3. 文本消息直接通过 WebSocket 发送 JSON。
4. 语音消息先通过 HTTP multipart 上传到服务端，得到 `/files/xxx` URL，再把 URL 作为语音消息通过 WebSocket 发送。
5. 服务端解析、校验、落库，向发送方回 `ack`，向其他在线客户端广播 `message`。
6. 新进入的客户端通过 REST 拉取历史消息。

## 4. 数据库设计

数据库名：`chat`

### users

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT AUTO_INCREMENT PK | 用户 ID |
| username | VARCHAR(64) UNIQUE NOT NULL | 登录名 |
| password_hash | VARCHAR(255) NOT NULL | bcrypt 哈希 |
| nickname | VARCHAR(64) NOT NULL | 显示昵称 |
| created_at | DATETIME(3) DEFAULT CURRENT_TIMESTAMP(3) | 创建时间 |

### messages

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT AUTO_INCREMENT PK | 消息 ID |
| type | VARCHAR(16) NOT NULL | `text` 或 `voice` |
| sender_id | BIGINT NOT NULL | 发送用户 ID |
| content | TEXT NULL | 文本内容 |
| voice_url | VARCHAR(512) NULL | 语音文件 URL |
| voice_duration_ms | INT NULL | 语音时长 |
| voice_mime | VARCHAR(100) NULL | 语音 MIME 类型 |
| voice_size | BIGINT NULL | 语音文件大小 |
| created_at | DATETIME(3) DEFAULT CURRENT_TIMESTAMP(3) | 发送时间 |

索引：`idx_messages_created_at(created_at)`、`idx_messages_sender(sender_id)`。

## 5. 认证与 REST API

认证方式：JWT，Header `Authorization: Bearer <token>`，有效期 7 天。
Redis 在登出时写入黑名单；WebSocket 连接时校验 token。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/auth/register | 注册，body `{username, password, nickname}` |
| POST | /api/auth/login | 登录，body `{username, password}` |
| POST | /api/auth/logout | 登出，使当前 token 失效 |
| GET | /api/users/me | 当前用户信息 |
| GET | /api/messages?limit=50&beforeId=0 | 历史消息，按时间倒序 |
| POST | /api/files | 上传语音，multipart 字段 `file` |
| GET | /files/:filename | 读取语音文件 |

注册/登录返回：

```json
{
  "token": "eyJ...",
  "user": { "id": 1, "username": "alice", "nickname": "Alice" }
}
```

历史消息返回：

```json
{
  "messages": [
    {
      "id": 1,
      "type": "voice",
      "sender": { "id": 1, "nickname": "Alice" },
      "content": null,
      "voice": { "url": "/files/abc.m4a", "durationMs": 3500, "mime": "audio/mp4", "size": 12345 },
      "createdAt": "2026-08-01T12:00:00.000Z"
    }
  ]
}
```

## 6. WebSocket 协议

连接地址：`ws://<host>:3000/ws?token=<jwt>`

### 客户端 -> 服务端

```json
{ "type": "text", "clientId": "c1", "content": "你好" }
```

```json
{ "type": "voice", "clientId": "c2", "url": "/files/abc.m4a", "durationMs": 3500, "mime": "audio/mp4", "size": 12345 }
```

```json
{ "type": "ping" }
```

### 服务端 -> 客户端

```json
{ "type": "ack", "clientId": "c1", "messageId": 100, "createdAt": "2026-08-01T12:00:00.000Z" }
```

```json
{
  "type": "message",
  "data": {
    "id": 100,
    "type": "voice",
    "sender": { "id": 1, "nickname": "Alice" },
    "content": null,
    "voice": { "url": "/files/abc.m4a", "durationMs": 3500, "mime": "audio/mp4", "size": 12345 },
    "createdAt": "2026-08-01T12:00:00.000Z"
  }
}
```

```json
{ "type": "presence", "data": { "onlineUsers": [{ "id": 1, "nickname": "Alice" }] } }
```

```json
{ "type": "error", "data": { "code": "INVALID_MESSAGE", "message": "..." } }
```

```json
{ "type": "pong" }
```

### 解析与校验规则

- 服务端只接受合法 JSON，单条消息大小限制 64 KB。
- `type` 必须是 `text` 或 `voice`。
- 文本：非空、trim 后长度 1-2000 字符。
- 语音：`url` 必须以 `/files/` 开头，`durationMs` 为 500-600000 之间的整数。
- 校验失败回 `error`，不落库、不广播。
- 服务端处理完成后向发送方回 `ack`，并只向其他在线客户端广播 `message`，避免发送方重复渲染。

## 7. 语音消息方案

- Android 使用 `MediaRecorder`，输出 `MPEG_4 / AAC`，扩展名 `.m4a`。
- 录音文件先写到应用缓存目录，松开录音按钮后通过 OkHttp multipart 上传。
- 上传接口限制单个文件 20 MB，只接受 `audio/*`。
- 服务端保存到 `uploads` 卷，文件名使用 UUID，防止冲突，返回 `/files/<uuid>.<ext>`。
- 客户端收到语音消息后用 `MediaPlayer` 播放 `baseUrl + voiceUrl`。
- 不做语音转文字，保留后续接入本地 Whisper 或云 ASR 的扩展点。

## 8. 错误处理

| 场景 | 处理 |
| --- | --- |
| 用户名重复 | 返回 409 `USERNAME_EXISTS` |
| 登录失败 | 返回 401 `BAD_CREDENTIALS` |
| token 无效/过期 | 返回 401 `UNAUTHORIZED` |
| 上传文件过大/类型不对 | 返回 413/415 |
| WebSocket 消息格式错误 | 回 `error` 帧，不断开连接 |
| MySQL 不可用 | 服务端启动失败并由 Docker healthcheck 暴露 |

## 9. 测试策略

- 服务端：JUnit 覆盖消息解析校验，Docker 联调覆盖认证、上传、历史查询。
- 接口验证：Docker 启动后用 HTTP 请求注册、登录、上传、拉历史。
- Android：先保证编译通过、真机/模拟器手动联调；后续补 instrumented test。
- 联调用例：
  1. 两个账号分别登录，互发文本。
  2. A 发语音，B 收到并播放。
  3. B 重进聊天室，历史包含之前的文本和语音。

## 10. Docker 部署

目录结构：

```text
server/
  eureka-server/
  gateway/
  chat-service/
  maven-settings.xml
docker-compose.yml
```

`docker-compose.yml` 服务：

| 服务 | 镜像 | 对外端口 | 卷 |
| --- | --- | --- | --- |
| mysql | mysql:8.4 | 3307 | mysql_data |
| redis | redis:7-alpine | 6379 | redis_data |
| eureka-server | 本地构建 | 8090 | 无 |
| chat-service | 本地构建 | 内部 8080 | uploads:/app/uploads |
| gateway | 本地构建 | 8080 | 无 |

启动方式：

```bash
docker compose up -d --build
```

健康检查：mysql 使用 `mysqladmin ping`，chat-service/gateway 使用 HTTP `/healthz`。

## 11. Android 客户端设计

包名：`com.example.remotechats`（可在实现时按学习项目命名调整）。

界面：

| 界面 | 功能 |
| --- | --- |
| LoginActivity | 服务器地址、注册/登录切换 |
| ChatActivity | 消息列表、文本输入、按住说话、点击播放语音、在线人数、登出 |

关键组件：

- `ChatApi`：封装 OkHttp REST 调用。
- `ChatSocket`：封装 OkHttp WebSocket 与 JSON 协议。
- `MessageAdapter`：文本/语音气泡。
- `VoiceRecorder`：MediaRecorder 封装。
- `VoicePlayer`：MediaPlayer 封装，同一时间只播一条。

连接地址约定：

- Android 模拟器访问本机 Docker：`http://10.0.2.2:8080`
- 真机访问：使用电脑局域网 IP，例如 `http://192.168.x.x:8080`

## 12. 开发流程

阶段：

1. 规格设计：本文件。
2. 服务端实现：Java/Spring Boot 的 auth、message、file、WebSocket 模块，接入 Eureka 与 Gateway。
3. Docker 编排：compose 启动 gateway/chat-service/eureka/mysql/redis 并验证 healthcheck。
4. Android 客户端实现：登录、聊天、文本、录音、播放。
5. 联调验证：双账号文本/语音/历史三条链路。
6. 收尾：补文档、建 README、整理一键启动脚本。

验收标准：

- `docker compose up -d --build` 后服务健康。
- 两个客户端可实时收发文本和语音。
- 重启客户端后历史消息可恢复。
- 服务端对非法消息返回明确的 error，且不会崩溃。

## 13. 后续扩展

- 一对一私聊、群聊。
- 外部对象存储（MinIO/S3）替换本地 uploads 卷。
- 语音转文字（本地 Whisper 或云 ASR）。
- 已读回执、消息删除、分页优化、文件清理任务。
