# 企业级智能工单与知识库管理平台

面向企业内部 IT 支持与业务咨询场景的工单系统：用户先查知识库自助问答，解决不了再提工单，系统按**技能标签 + 当前负载**自动分派给客服，工单全生命周期状态机流转，SLA 分级时限与超时自动扫描提醒，全程操作日志可审计，统计看板真实聚合。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2、Spring Security + JWT、MyBatis-Plus |
| 数据库 | MySQL 8（Docker Compose 提供；测试用 H2） |
| 缓存/限流 | Redis（统计缓存 60s + 登录限流，可降级） |
| 消息队列 | RabbitMQ（SLA 提醒异步投递，可降级开关） |
| 前端 | Vue 3 单页（本地 vendored，无构建依赖，后端静态托管） |
| 部署 | Docker 多阶段构建 + docker-compose 一键起全栈 |

## 架构

```mermaid
flowchart LR
    U[用户/客服/管理员] --> FE[Vue3 单页]
    FE -->|JWT| API[Spring Boot API]
    API --> SEC[Spring Security 角色权限]
    API --> SVC[工单服务: 自动分派/状态机]
    SVC --> DB[(MySQL)]
    API --> REDIS[(Redis 缓存/限流)]
    JOB[SLA 定时扫描] --> SVC
    SVC --> MQ[RabbitMQ 提醒队列]
    SVC --> KB[知识库检索问答]
```

## 核心功能

- **认证授权**：注册/登录，BCrypt 密码存储，JWT 无状态鉴权；三级角色 ADMIN / AGENT（客服）/ USER，方法级 `@PreAuthorize` + 数据级可见范围（用户只看自己的、客服看分派给自己的、管理员看全部）
- **自动分派**：先按客服技能标签匹配工单分类，再选未结工单最少的客服实现负载均衡；无匹配时退化为全体客服负载最低者
- **状态机流转**：PENDING → ASSIGNED → PROCESSING → RESOLVED → CLOSED，非法迁移直接拒绝，普通用户只能关闭自己的工单
- **SLA 管理**：按优先级分级时限（URGENT 4h / HIGH 8h / MEDIUM 24h / LOW 72h），定时扫描超时工单、标记违约、落库通知 + RabbitMQ 投递，扫描幂等不重复提醒
- **知识库**：文章 CRUD（客服/管理员可写、仅管理员可删）+ 关键词检索问答（中文二元组分词，标题/关键词/正文加权打分，附来源）
- **统计看板**：工单总量、解决率、SLA 超时数、平均处理时长、按状态/分类/优先级分布，真实聚合 + Redis 缓存，工单变更主动失效
- **工程规范**：统一响应体、全局异常处理、参数校验、分页、操作日志审计

## 快速启动

```bash
docker compose up --build
# 打开 http://localhost:8080
```

示例账号（首次启动自动写入）：

| 账号 | 密码 | 角色 |
|---|---|---|
| admin | admin123 | 管理员 |
| agent1 | agent123 | 客服（技能：network, account） |
| agent2 | agent123 | 客服（技能：software, hardware） |
| user1 | user123 | 普通用户 |

本地开发（需自备 MySQL/Redis/RabbitMQ，或关掉降级开关）：

```bash
export JAVA_HOME=<jdk17路径>
mvn spring-boot:run
# 无 Redis/RabbitMQ 时：REDIS_ENABLED=false RABBIT_ENABLED=false mvn spring-boot:run
```

运行测试（H2 内存库，无需外部服务）：

```bash
mvn test
```

## API 一览

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | /api/auth/register | 注册（默认 USER 角色） | 公开 |
| POST | /api/auth/login | 登录返回 JWT（Redis 限流） | 公开 |
| POST | /api/tickets | 创建工单（自动分派） | 登录 |
| GET | /api/tickets?page&size&status&category | 工单分页列表（按角色过滤） | 登录 |
| GET | /api/tickets/{id} | 工单详情 | 登录 |
| POST | /api/tickets/{id}/transition | 状态流转 | 登录（状态机校验） |
| GET | /api/tickets/{id}/logs | 操作日志 | 登录 |
| GET | /api/knowledge?category | 知识文章列表 | 登录 |
| POST/PUT | /api/knowledge[/{id}] | 新增/修改文章 | ADMIN/AGENT |
| DELETE | /api/knowledge/{id} | 删除文章 | ADMIN |
| GET | /api/knowledge/ask?q= | 知识库问答（附来源） | 登录 |
| GET | /api/stats/overview | 统计看板（Redis 缓存） | 登录 |
| GET | /api/notifications | 我的通知 | 登录 |

## 表结构

- `sys_user`：用户（username 唯一、BCrypt 密码、role、skills 技能标签）
- `ticket`：工单（分类/优先级/状态、创建人/处理人、SLA 截止与违约标记、解决时间）
- `ticket_log`：操作日志（创建/自动分派/流转/SLA 违约全记录）
- `knowledge_article`：知识文章（标题/正文/分类/关键词/浏览量）
- `notification`：通知（分派提醒、SLA 超时提醒）

## 设计取舍

- **Redis/RabbitMQ 可降级**：开关关闭或服务不可用时核心链路（登录、建单、流转）照常工作，缓存退化为直查、通知只落库。面试可讲可用性优先与降级策略。
- **自动分派不用复杂算法**：技能匹配 + 负载最小，规则可解释、易扩展（可加权重：技能熟练度、历史解决率）。
- **知识库问答是检索版**：与 RAG 项目（混合检索+引用溯源）思路一致的轻量实现，生产可替换为向量检索 + 大模型生成。
- **JWT 无状态**：不存服务端会话，水平扩展友好；代价是注销/封禁需黑名单（可放 Redis）。

面试讲解见 [docs/面试讲解.md](docs/面试讲解.md)。
