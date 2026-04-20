# 本地联调（Docker Compose）

## 包含服务

| 服务 | 容器名 | 端口 | 说明 |
|------|--------|------|------|
| Nacos | novel-nacos | 8848（HTTP）、9848（gRPC） | 注册中心 + 配置中心；当前使用 2.3.2，控制台 `http://127.0.0.1:8848/nacos` |
| Seata TC | novel-seata | 8091 | 事务协调器，`STORE_MODE=file`，适合本机开发 |
| Sentinel Dashboard | novel-sentinel | 8858 | 控制台 `http://127.0.0.1:8858`，默认账号密码均为 `sentinel`（以镜像说明为准） |
| Redis | novel-redis | 6379 | compressor 缓存依赖 |
| Ollama（GPU） | novel-ollama | 11434 | 模型推理服务；compose 已声明 NVIDIA GPU 资源，模型文件落在持久化卷 |
| Compressor | novel-compressor | 8098 | 文本摘要服务；容器内通过服务名访问 nacos/redis/ollama |
| Reader | novel-reader | 8100 | 阅读服务；依赖 Nacos/Redis/Ollama/MySQL/Seata |
| Writer | novel-writer | 8099 | 写作服务；依赖 Nacos/Redis/MySQL/Seata |
| Gateway | novel-gateway | 8080 | 网关服务；路由到 reader/writer/compressor |

## 启动顺序

1. （仅首次）在仓库根目录复制环境变量模板：
   - PowerShell：`Copy-Item .env.example .env`
   - 按需修改 `.env` 中 `GHCR_OWNER` 与各服务 `*_TAG`
2. （可选，若 Nacos 鉴权开启）先在当前终端设置账号密码：
   - PowerShell：`$env:NACOS_USERNAME="nacos"; $env:NACOS_PASSWORD="nacos"`
3. 拉取并启动 Compose：`docker compose -f deploy/docker-compose.yml pull && docker compose -f deploy/docker-compose.yml up -d`
4. 手工一次性拉取 Ollama 模型（仅首次）：
   - `docker exec -it novel-ollama ollama pull qwen3:8b`
   - 可用 `docker exec -it novel-ollama nvidia-smi` 验证容器内 GPU 可见
5. 等待 Nacos 就绪后，在 Nacos 控制台「配置管理」中按需创建各服务 DataId（模板见 [nacos/README.md](nacos/README.md)）。
6. 若使用 Seata AT：在业务库执行 [sql/mysql_undo_log.sql](sql/mysql_undo_log.sql)（`novel_reader`、`novel_writer` 各执行一次）。

## 环境变量（与各服务 `application.yml` 默认值对应）

- `NACOS_SERVER`：容器内默认使用 `nacos:8848`；宿主机进程仍可用 `127.0.0.1:8848`。
- `NACOS_NAMESPACE` / `NACOS_GROUP`：与 Nacos 控制台命名空间、Group 一致；空字符串表示 public。
- `NACOS_USERNAME` / `NACOS_PASSWORD`：开启 Nacos 鉴权时必须设置；compose 会透传同名环境变量给 `compressor`。
- `SENTINEL_DASHBOARD`：容器内使用 `sentinel-dashboard:8858`；宿主机进程默认 `127.0.0.1:8858`。
- Seata：默认通过 **直连 TC** `127.0.0.1:8091`（`seata.service.grouplist`）；若 TC 不在本机，设置 `SEATA_SERVER`（见各服务 `application.yml` 注释）。
- `APP_OLLAMA_BASE_URL`：容器内 `compressor` 已在 compose 固定为 `http://ollama:11434`。
- `GHCR_OWNER`：GHCR 命名空间（通常是你的 GitHub 用户名或组织名）。
- `COMPRESSOR_TAG`：`novel-compressor` 镜像标签（默认 `latest`，也可设为某次 commit sha）。
- `READER_TAG` / `WRITER_TAG` / `GATEWAY_TAG`：对应服务镜像标签（默认 `latest`）。
- `MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_USERNAME` / `MYSQL_PASSWORD`：reader/writer 容器连接 MySQL（默认 `host.docker.internal:3306` + `root/root`）。

## Seata（novel-reader / novel-writer）

- 默认 **直连 TC**：`SEATA_SERVER` 未设置时为 `127.0.0.1:8091`（与 compose 中 `seata-server` 端口映射一致）。
- 在 **novel_reader**、**novel_writer** 库各执行一次 [sql/mysql_undo_log.sql](sql/mysql_undo_log.sql)。
- 业务上需要跨服务/跨库强一致时，在入口方法使用 `@GlobalTransactional`；当前仓库仅完成客户端与 TC 联通所需配置。

## 验证要点

- `docker compose -f deploy/docker-compose.yml ps` 可见 `novel-compressor`、`novel-ollama`、`novel-redis`、`novel-nacos`、`novel-seata`、`novel-sentinel` 均为 Up。
- `docker exec -it novel-ollama ollama list` 可见 `qwen3:8b`。
- `docker exec -it novel-ollama nvidia-smi` 可正常显示 NVIDIA GPU 信息。
- `POST http://127.0.0.1:8098/api/text-summary` 可正常返回。
- Nacos「服务管理」可见 `novel-reader`、`novel-writer`、`novel-compressor`、`novel-gateway` 实例。
- 网关 `http://127.0.0.1:8080/api/chat/model` 与直连 reader 一致。
- Writer 联调：`GET http://127.0.0.1:8099/api/writer/demo/reader-model`（经 OpenFeign 调 reader）。

## 常见问题

- `novel-nacos` 启动后秒退：检查 `NACOS_AUTH_TOKEN` 是否为合法 Base64 且解码后长度 >= 32 字节。
- `compressor` 报 Nacos 401/403：确认已传入正确 `NACOS_USERNAME/NACOS_PASSWORD`。
- `compressor` 报 Ollama 连接失败：先执行 `docker exec -it novel-ollama ollama list` 确认模型存在，再看 `novel-ollama` 是否 Up。

## GitHub Actions 镜像流水线

- 已提供 4 个独立工作流（更清晰）：
  - `.github/workflows/compressor-image.yml`
  - `.github/workflows/reader-image.yml`
  - `.github/workflows/writer-image.yml`
  - `.github/workflows/gateway-image.yml`
- 触发分支：`main` + `dev`（以及手动触发）
- 产物镜像：
  - `ghcr.io/<owner>/novel-compressor:<tag>`
  - `ghcr.io/<owner>/novel-reader:<tag>`
  - `ghcr.io/<owner>/novel-writer:<tag>`
  - `ghcr.io/<owner>/novel-gateway:<tag>`
- `compressor` 工作流包含发布后 smoke test（拉取 `sha-<commit>` 镜像并做启动与 HTTP 检查）。

## IDEA 配置（建议）

### 1. 连接 GitHub 与 Git

- `Settings -> Version Control -> GitHub`：使用浏览器授权登录 GitHub 账号。
- `Settings -> Version Control -> Git`：确认 `Path to Git executable` 并点击 `Test`，显示成功后再使用 IDE 推送。

### 2. 本地兜底 Run Configuration

- 新建 Spring Boot 运行项，主类选择 `novel-compressor-service`。
- 环境变量建议（按你的本机环境调整）：
  - `NACOS_SERVER=127.0.0.1:8848`
  - `NACOS_USERNAME=nacos`（仅 Nacos 开启鉴权时需要）
  - `NACOS_PASSWORD=nacos`（仅 Nacos 开启鉴权时需要）
  - `SENTINEL_DASHBOARD=127.0.0.1:8858`

### 3. IDE 内常用命令（Terminal）

- `docker compose -f deploy/docker-compose.yml pull compressor`
- `docker compose -f deploy/docker-compose.yml up -d compressor`
- `docker logs -f novel-compressor`
- `.\deploy\deploy-compressor.ps1`
- `.\deploy\deploy-reader.ps1`
- `.\deploy\deploy-writer.ps1`
- `.\deploy\deploy-gateway.ps1`

### 4. 发布与回滚（镜像标签）

- 发布：将 `COMPRESSOR_TAG` 设为 `latest` 或某个 `sha-*` 标签后执行 pull + up。
- 回滚：将 `COMPRESSOR_TAG` 改为历史标签，再执行 pull + up：
  - `docker compose -f deploy/docker-compose.yml pull compressor`
  - `docker compose -f deploy/docker-compose.yml up -d compressor`
- 其余服务同理：
  - `READER_TAG` -> `.\deploy\deploy-reader.ps1 -Tag <tag>`
  - `WRITER_TAG` -> `.\deploy\deploy-writer.ps1 -Tag <tag>`
  - `GATEWAY_TAG` -> `.\deploy\deploy-gateway.ps1 -Tag <tag>`

## 敏感信息

数据库密码、云厂商密钥等**不要**提交到 Git；请放在 Nacos 配置或本机环境变量中。
