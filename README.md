# 远程聊天软件

一个端到端可运行的远程聊天示例：Android 客户端 + Spring Cloud 微服务 + Docker 部署，支持账号、文本消息、语音消息和历史记录。

## 技术栈

- Android：Kotlin + XML + OkHttp + MediaRecorder / MediaPlayer
- 服务端：Java 21 + Spring Boot 3.3 + Spring Cloud 2023
- 组件：Eureka 注册中心、Spring Cloud Gateway、chat-service
- 存储：MySQL 8（用户、消息历史）、Redis 7（在线状态、token 黑名单）
- 语音文件：保存到 Docker `uploads` 卷，通过 URL 访问

## 目录结构

```text
androidStudy/
  app/                  Android 客户端
  server/
    eureka-server/      Eureka 注册中心
    gateway/            Spring Cloud Gateway
    chat-service/       聊天业务服务
    maven-settings.xml  阿里云 Maven 镜像配置
  docker-compose.yml    一键部署编排
  docs/                 设计规格
```

## 服务端启动

```bash
docker compose up -d --build
```

启动后端口：

| 服务 | 地址 |
| --- | --- |
| Gateway | http://localhost:8080 |
| Eureka | http://localhost:8090 |
| MySQL | localhost:3307 |
| Redis | localhost:6379 |

验证：

```bash
curl http://localhost:8080/healthz
```

## 服务端测试

```bash
cd server
docker run --rm -v "$($PWD.Path):/workspace" -w /workspace \
  maven:3.9.9-eclipse-temurin-21 \
  mvn -B -s maven-settings.xml -pl chat-service -am test
```

## Android 客户端

编译：

```bash
.\gradlew.bat :app:assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

连接地址：

- Android 模拟器：`http://10.0.2.2:8080`
- 真机：使用电脑局域网 IP，例如 `http://192.168.x.x:8080`

App 内登录页可修改服务器地址。注册需要用户名、密码、昵称。

## 核心消息流程

1. 注册/登录后拿到 JWT。
2. WebSocket 连接 `ws://<server>:8080/ws?token=<jwt>`。
3. 文本消息直接通过 WebSocket 发送 JSON。
4. 语音先通过 `POST /api/files` 上传，拿到 `/files/xxx` URL，再把 URL 作为语音消息发送。
5. 服务端校验、落库，向发送方回 `ack`，向其他在线客户端广播。
6. 重进聊天室通过 `GET /api/messages` 拉取历史。

## 开发流程

1. 编写设计规格（`docs/superpowers/specs/`）。
2. 实现服务端：认证、消息、文件、WebSocket，接入 Eureka 与 Gateway。
3. Docker 编排并验证健康检查。
4. 实现 Android 客户端：登录、聊天、录音、播放。
5. 双账号联调：文本实时收发、语音实时收发、历史恢复。
6. 收尾：README、一键启动、后续扩展。

## 后续扩展

- 一对一私聊、群聊
- MinIO/S3 替换本地 uploads 卷
- 语音转文字（本地 Whisper 或云 ASR）
- 已读回执、消息删除、分页优化
