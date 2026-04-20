# Nacos 配置（DataId 模板）

在 Nacos 控制台创建配置（**Group** 默认 `DEFAULT_GROUP`，与 `application.yml` 中 `NACOS_GROUP` 一致）。

## 命名约定

- **DataId**：`{spring.application.name}.yaml`
- 内容可为空或仅覆盖部分键；本地 `application.yml` 已含路由与主要默认值，Nacos 用于环境差异与敏感项外置。

## 各服务 DataId 列表

| DataId | 说明 |
|--------|------|
| `novel-gateway.yaml` | 网关：可覆盖 Sentinel、日志级别等 |
| `novel-reader.yaml` | Reader：可覆盖 `spring.datasource.password`、`spring.ai.openai.api-key` 等 |
| `novel-writer.yaml` | Writer：同上 |
| `novel-compressor.yaml` | Compressor：Redis、Ollama 等 |

## 示例片段（勿含真实密码）

### novel-reader.yaml

```yaml
spring:
  datasource:
    password: ${MYSQL_PASSWORD}
```

### novel-writer.yaml

```yaml
spring:
  datasource:
    password: ${MYSQL_PASSWORD}
```

应用侧已使用 `optional:nacos:${spring.application.name}.yaml`：未创建该 DataId 时仍可启动；创建后刷新即可生效（`refreshEnabled` 默认行为以客户端版本为准）。
