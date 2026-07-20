# AuditKit

AuditKit 是面向 **Spring Boot 单机部署系统** 的轻量审计与可观测性组件。它将操作审计、登录与权限事件、业务错误码、Trace ID、慢接口统计、数据变更前后对比、导出与留存策略整合为一个可复用 Starter，不要求部署 Elasticsearch、Prometheus、Tempo 等额外服务。

## 功能

| 能力 | 实现 |
|---|---|
| 操作审计 | `@AuditOperation` AOP，记录操作者、IP、路径、资源、结果、耗时与 Trace ID |
| 登录与权限事件 | 自动监听 Spring Security 登录成功、失败、退出和拒绝授权事件 |
| 业务错误码 | `ErrorCode` + `AuditKitBusinessException` + RFC 9457 Problem Detail 响应 |
| Trace ID | Servlet Filter 注入/透传 `X-Trace-Id`，写入 MDC 与响应头 |
| 慢接口统计 | 路由级内存聚合、Micrometer Timer、慢请求审计事件 |
| 数据变更对比 | `@AuditDataChange` + SpEL 选择 before/after 数据，自动脱敏并生成字段级 changed path |
| 导出 | 可选查询 API 与 UTF-8 CSV 导出，默认关闭以避免未授权暴露 |
| 留存 | 定时分批归档为 gzip JSONL，归档成功后删除过期数据库记录 |
| 存储 | JDBC；内置 H2、PostgreSQL、MySQL/MariaDB 建表脚本 |
| 运行状态 | Actuator `/actuator/auditkit` 返回事件总量与慢路由排行 |

## 模块

- `auditkit-core`：无 Spring 依赖的事件、错误码与存储接口。
- `auditkit-spring-boot-starter`：自动配置、AOP、Filter、JDBC、Actuator、归档。
- `auditkit-demo`：可直接运行的 H2 示例。

## 快速开始

技术基线为 Java 21、Spring Boot 4.1 和 Jackson 3。

当前仓库版本：

```xml
<dependency>
  <groupId>io.github.weepwood</groupId>
  <artifactId>auditkit-spring-boot-starter</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

本地安装并运行示例：

```bash
mvn verify
mvn -pl auditkit-demo spring-boot:run
```

调用示例：

```bash
curl http://localhost:8080/orders/1001
curl -X PUT http://localhost:8080/orders/1001 \
  -H 'Content-Type: application/json' \
  -d '{"status":"approved","remark":"reviewed"}'
curl http://localhost:8080/orders/slow
curl http://localhost:8080/auditkit/api/events
curl http://localhost:8080/actuator/auditkit
```

## 注解使用

```java
@AuditOperation(
    value = "View patient archive",
    resourceType = "archive",
    resourceId = "#archiveId"
)
public Archive getArchive(String archiveId) { ... }
```

```java
@AuditDataChange(
    value = "Update order",
    resourceType = "order",
    resourceId = "#id",
    before = "#target.snapshot(#id)",
    after = "#result"
)
public Order update(String id, UpdateOrder command) { ... }
```

`before` 会在方法执行前求值，`after` 在成功返回后求值。建议 before 表达式返回不可变快照，避免实体对象在事务中被原地修改后导致前后值相同。

## 业务错误码

```java
public enum OrderError implements ErrorCode {
    NOT_FOUND("ORDER-404-001", "Order not found", 404);
    // implement code(), message(), httpStatus()
}

throw new AuditKitBusinessException(OrderError.NOT_FOUND, "Order 1001 does not exist");
```

响应中包含稳定错误码和 Trace ID：

```json
{
  "title": "Order not found",
  "status": 404,
  "detail": "Order 1001 does not exist",
  "code": "ORDER-404-001",
  "traceId": "73af..."
}
```

## 配置

```yaml
auditkit:
  enabled: true
  trace:
    enabled: true
    header-name: X-Trace-Id
    accept-incoming: true
  storage:
    initialize-schema: true
    table-name: audit_event
  dispatch:
    async: true
    queue-capacity: 2000
  slow-request:
    enabled: true
    threshold: 1s
    max-routes: 500
  api:
    enabled: false       # 开启前必须在业务系统中配置访问权限
    base-path: /auditkit/api
    max-export-rows: 50000
  retention:
    enabled: true
    days: 180
    cron: "0 30 2 * * *"
    batch-size: 5000
    archive-before-delete: true
    archive-directory: audit-archive
  masking:
    max-payload-length: 16384
    sensitive-keys: [password, token, authorization, idCard, phone]
```

## 接入建议

1. 生产环境优先使用业务系统已有的 PostgreSQL/MySQL 数据源，不增加独立数据库。
2. 查询和导出 API 默认关闭。开启后，应通过 Spring Security 只授权审计管理员访问。
3. 对医疗、金融等数据，扩充 `sensitive-keys`，不要记录文件内容、完整请求体、Cookie 或认证令牌。
4. `X-Trace-Id` 用于关联日志与审计事件，不是身份凭证。来自外部的值会做字符与长度校验。
5. 单机模式下慢接口统计保存在内存中，重启后清空；慢请求事件仍保存在数据库。
6. 归档采用“先写 gzip JSONL，成功后删除数据库记录”。归档目录应纳入备份并限制操作系统权限。

## 数据表与索引

内置表 `audit_event`。重点索引：

- `occurred_at`：时间范围与留存清理；
- `trace_id`：从错误日志反查完整操作链；
- `(actor_id, occurred_at)`：用户操作审计；
- `(resource_type, resource_id)`：业务对象变更历史。

大型系统建议按月分区或按月归档。单表达到千万级前，应结合实际查询条件评估分区、冷热数据和专用只读导出任务。

## 安全边界

AuditKit 提供审计记录能力，但不能替代：数据库权限控制、防篡改存储、集中式日志平台、主机安全、备份演练或合规制度。若需要不可抵赖，应将归档文件写入具备 WORM/对象锁能力的外部存储，并对归档文件计算和保存独立校验值。

## License

Apache-2.0
