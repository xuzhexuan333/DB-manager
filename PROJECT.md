# Mini DBMind 项目介绍

> 一个面向 MySQL 的轻量级数据库管理平台，提供数据源配置管理、密码安全存储与连接测试能力。

## 一、项目简介

Mini DBMind 是一个基于 Spring Boot 的后端服务，目标是帮助开发者集中管理多个 MySQL 数据源，并快速排查数据源连通性问题。

当前已完成**数据源管理模块**的完整闭环：

```text
新增数据源
→ 密码加密存储
→ 查询列表/详情
→ 测试连接
→ 更新配置（支持保留原密码）
→ 再次测试连接
→ 记录连接状态
→ 删除数据源
```

项目采用前后端分离思路设计，后端提供 REST API，可通过 Postman 或 Swagger UI 直接调试。

## 二、功能特性

- **数据源 CRUD**：支持新增、查询列表、查询详情、更新、删除。
- **密码加密存储**：数据源密码使用 AES-256-GCM 加密后入库，接口不返回密码及密文。
- **连接测试**：
  - 临时连接测试：传入连接参数直接测试，不落库。
  - 已保存数据源测试：解密已保存密码后测试，并更新连接状态、最近测试时间与错误信息。
- **配置校验**：对主机、端口、数据库名等做格式校验，防止非法 JDBC URL。
- **统一响应结构**：所有接口统一返回 `Result` 结构。
- **全局异常处理**：参数校验失败、资源不存在、重名冲突、请求体错误等均映射为合适的 HTTP 状态码。
- **接口文档**：集成 springdoc-openapi，提供 Swagger UI。
- **健康检查**：提供应用健康检查与数据库连通性检查接口。

## 三、技术栈

| 类别 | 技术 |
|---|---|
| 语言 | Java 17 |
| 框架 | Spring Boot 4.0.10（Spring MVC） |
| 持久层 | MyBatis 4.0.0 |
| 数据库 | MySQL 8.0 |
| 参数校验 | Jakarta Bean Validation |
| 接口文档 | springdoc-openapi 3.0.3 |
| 加密 | JDK 原生 AES/GCM/NoPadding |
| 构建 | Maven Wrapper |
| 容器 | Docker Compose |
| 测试 | JUnit 5、Mockito |

## 四、系统架构

### 4.1 分层结构

```text
Controller  → 接收请求、参数校验、返回统一 Result
Service     → 业务编排、事务边界、密码加解密、异常转换
Mapper      → MyBatis 注解 SQL，操作 datasource_config 表
Support     → JDBC URL 构造、连接测试等通用能力
Security    → 数据源密码加密/解密服务
```

### 4.2 包结构

```text
com.example.mini_db_mind
├── common          # Result 统一响应
├── controller      # DataSourceController、HealthController
├── dto             # DatasourceRequest 请求入参
├── entity          # DatasourceConfig 数据库实体
├── exception       # BusinessException、GlobalExceptionHandler
├── mapper          # DatasourceMapper
├── security        # PasswordCryptoService
├── service         # DataSourceService 及实现
├── support         # JdbcUrlBuilder、DatasourceConnectionTester
└── vo              # DatasourceVO、ConnectionTestResult
```

### 4.3 数据模型

表 `datasource_config`：

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT | 主键，自增 |
| datasource_name | VARCHAR(100) | 数据源名称，唯一 |
| db_type | VARCHAR(30) | 数据库类型，当前支持 MYSQL |
| host | VARCHAR(255) | 主机地址 |
| port | INT | 端口 |
| database_name | VARCHAR(100) | 数据库名 |
| username | VARCHAR(100) | 用户名 |
| password_cipher | VARCHAR(512) | AES-GCM 加密后的密码 |
| test_status | TINYINT | 0-未测试，1-连接成功，2-连接失败 |
| last_test_time | DATETIME | 最近测试时间 |
| last_error | VARCHAR(500) | 最近一次失败原因 |
| created_at | DATETIME | 创建时间 |
| updated_at | DATETIME | 更新时间 |

## 五、核心设计说明

### 5.1 DTO / Entity / VO 分离

- **DTO（DatasourceRequest）**：接收客户端请求，负责参数校验；新增、更新、临时测试共用。
- **Entity（DatasourceConfig）**：与数据库表一一对应，包含 `password_cipher` 等内部字段。
- **VO（DatasourceVO / ConnectionTestResult）**：返回给前端的视图对象，避免暴露密码密文等内部字段。

### 5.2 密码加密与解密

普通用户登录密码可以只存哈希，但数据源密码在连接数据库时必须还原为明文，因此采用可逆加密方案：

```text
新增数据源
客户端提交明文密码
  → PasswordCryptoService.encrypt()
  → 得到密文 v1:<base64(iv)>:<base64(ciphertext)>
  → 存入 datasource_config.password_cipher

测试已保存数据源
读取 password_cipher
  → PasswordCryptoService.decrypt()
  → 得到明文密码
  → JDBC 建立临时连接
```

实现要点：

- 算法：`AES/GCM/NoPadding`，密钥长度 32 字节（AES-256）。
- 每次加密生成随机 IV，相同明文两次加密结果不同。
- GCM 自带完整性校验，密文被篡改或密钥错误时解密失败。
- 密文带 `v1:` 版本前缀，为后续密钥轮换预留空间。
- 密钥通过环境变量 `DBMIND_AES_KEY` 注入，启动时校验 Base64 与长度。
- 更新数据源时密码为空表示保留原密码。

### 5.3 JDBC URL 构造与安全校验

`JdbcUrlBuilder` 负责将配置拼接为 JDBC URL，并在拼接前做白名单校验：

- 仅支持 `MYSQL` 类型。
- 主机地址仅允许字母、数字、`.`、`_`、`-`，并支持 IPv6 地址自动加方括号。
- 数据库名仅允许字母、数字、`_`、`$`、`-`。
- 端口范围 1 ~ 65535。
- 目的：防止通过 `host`、`databaseName` 注入额外 JDBC 参数。

### 5.4 连接测试

`DatasourceConnectionTester` 使用 `DriverManager` 获取临时连接，通过 `connection.isValid(3)` 判断连接是否有效，并返回：

- 是否成功
- 耗时（毫秒）
- 失败原因（单行化并截断至 500 字符）

连接参数中设置 `connectTimeout=3000` 与 `socketTimeout=5000`，避免长时间阻塞。

连接测试涉及外部网络请求，不放入数据库事务中；连接结果通过独立 SQL 更新。

### 5.5 事务边界

- 新增、更新、删除数据源使用 `@Transactional`。
- 密码加密、数据库写入属于同一业务操作，任一步失败整体回滚。
- 连接测试不开启事务，避免长事务占用数据库连接。

### 5.6 统一响应与异常处理

响应结构：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

异常映射：

| 场景 | HTTP 状态码 |
|---|---|
| `@Valid` 参数校验失败、请求体缺失或 JSON 非法 | 400 |
| 业务校验失败（如密码为空） | 400 |
| 数据源不存在 | 404 |
| 请求路由不存在 | 404 |
| 请求方法不支持 | 405 |
| 重名 / 唯一键冲突 / 数据库约束冲突 | 409 |
| Content-Type 不支持 | 415 |
| 未预期异常 | 500（不返回内部细节） |

参数校验失败时，`data` 字段返回 `字段名 → 错误提示` 的映射，便于前端定位。

## 六、接口列表

基础路径：`http://localhost:8080`

| 方法 | 路径 | 说明 | 是否需要请求体 |
|---|---|---|---|
| GET | `/api/health` | 应用健康检查 | 否 |
| GET | `/api/db-health` | 数据库连通性检查 | 否 |
| GET | `/api/datasources` | 查询数据源列表 | 否 |
| GET | `/api/datasources/{id}` | 查询数据源详情 | 否 |
| POST | `/api/datasources` | 新增数据源 | 是 |
| PUT | `/api/datasources/{id}` | 更新数据源（密码可留空表示保留原密码） | 是 |
| DELETE | `/api/datasources/{id}` | 删除数据源 | 否 |
| POST | `/api/datasources/test` | 测试临时连接参数（不落库） | 是 |
| POST | `/api/datasources/{id}/save` | 测试已保存数据源并更新连接状态 | 否 |

### 请求体示例（新增/更新）

```json
{
  "datasourceName": "local-mysql",
  "dbType": "MYSQL",
  "host": "localhost",
  "port": 3307,
  "databaseName": "dbmind",
  "username": "root",
  "password": "root123456"
}
```

更新时不传 `password` 或传空字符串，表示保留原密码。

## 七、快速开始

### 7.1 环境要求

- JDK 17+
- Docker（用于本地 MySQL）
- Maven Wrapper 已包含在项目中，无需单独安装 Maven

### 7.2 启动数据库

```bash
docker compose up -d
docker exec -i mini-db-mind-mysql mysql -uroot -proot123456 < sql/init.sql
```

### 7.3 配置环境变量

Git Bash：

```bash
export MYSQL_ROOT_PASSWORD=root123456
export DBMIND_AES_KEY="$(openssl rand -base64 32)"
```

PowerShell：

```powershell
$env:MYSQL_ROOT_PASSWORD="root123456"
$env:DBMIND_AES_KEY="<32字节Base64密钥>"
```

> `DBMIND_AES_KEY` 生成后需固定保存；更换密钥后，历史密文将无法解密。

### 7.4 启动应用

```bash
./mvnw.cmd spring-boot:run
```

### 7.5 访问接口文档

- Swagger UI：http://localhost:8080/swagger-ui.html
- 健康检查：http://localhost:8080/api/health

## 八、测试

现有单元测试：

- `PasswordCryptoServiceTest`：验证加解密、随机 IV、密文篡改、错误密钥、密钥长度校验。
- `JdbcUrlBuilderTest`：验证 MySQL URL 构造、大小写兼容、非法类型/主机/库名/端口拒绝、IPv6 处理。
- `MiniDbMindApplicationTests`：Spring Boot 上下文加载测试（需启动 MySQL 并配置环境变量）。

运行指定单元测试：

```bash
./mvnw.cmd test -Dtest=PasswordCryptoServiceTest,JdbcUrlBuilderTest
```

运行全部测试：

```bash
./mvnw.cmd test
```

## 九、当前限制与后续规划

当前限制：

- 仅支持 MySQL 数据源。
- 尚未实现登录认证与权限控制。
- 连接测试目前只验证连通性，尚未提供慢查询、连接数、表空间等诊断能力。
- 列表接口暂未分页。
- 测试覆盖以加密、URL 构造和手动接口测试为主，尚未覆盖 Service 层的完整单元测试。

后续规划：

1. 补充 Service 层与 Controller 层自动化测试（Mockito / MockMvc）。
2. 增加认证鉴权与操作审计。
3. 增加主机访问限制，防止任意地址探测。
4. 扩展数据库诊断能力（进程列表、慢查询、连接数统计等）。
5. 支持更多数据库类型与分页查询。

## 十、项目亮点

- 对“必须可还原的密码”采用 AES-256-GCM 加密而非哈希，并实现随机 IV、完整性校验与版本前缀。
- 通过白名单校验构造 JDBC URL，避免 JDBC 参数注入。
- 明确区分 DTO、Entity、VO，接口不泄漏敏感字段。
- 合理划分事务边界：写操作事务内完成，外部连接测试放在事务外。
- 全局异常处理将不同错误映射为规范 HTTP 状态码与统一响应结构。
- 记录并验证了从新增数据源到删除数据源的完整 Postman 测试链路。
