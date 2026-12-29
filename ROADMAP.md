# ROADMAP.md — 迷你 PBM Java 微服务渐进路线

> **当前状态**：`L1 已完成（l1-done），L2 已完成（l2-done），L3 进行中（已完成第 1 步多模块拆分与会员服务、第 2 步订单通过内部 HTTP 扣减权益、第 3 步订单服务接入 Nacos 配置中心、第 4 步会员服务通过 Dubbo 提供扣减接口并注册到 Nacos；已知缺口：关单不会退还已扣的权益；待做：第 5 步风险演示）`
> 配套规则见 [AGENTS.md](AGENTS.md)。每完成一层更新本文件状态，并打 git tag（`l1-done` ~ `l6-done`）。

---

## 一、迷你 PBM 领域蓝本

只保留最能练出核心功力的三条极简主线（随层级逐步落地，**不在 L1 提前建全**）：

1. **会员与权益卡（`member-service`）**：会员基础信息、权益卡余额/剩余次数、卡状态（有效 / 冻结 / 已用完）。
2. **特药核销下单（`order-service`）**：提交核销申请、校验会员权益、扣减额度、`BigDecimal` 金额计算、幂等防重（`requestId`）、订单状态流转（`INIT → DEDUCTED → COMPLETED / CLOSED`）。
3. **对账与超时关单（定时任务）**：扫描超时未终态订单关单、核对订单与权益扣减账实是否一致。

### 统一接口契约（仿真实 PBM 后台）
- 统一响应体：
  ```json
  { "code": "200000", "message": "消息处理成功", "subMessage": "", "result": {}, "success": true }
  ```
- 透传请求头：`X-Pbm-Operator-PhoneNo`（操作人）、`X-Pbm-Sso-Type`（平台类型）。
- 服务间内部接口前缀：`/api/v1/inner/...`。
- K8s Service 命名：`pbm-order`、`pbm-member`。

---

## 二、L1 → L6 逐层演进计划

### L1：极简单体骨架（Java 基础 + Spring Boot 3 + Maven）
- **本层只加**：
  - 单模块 Maven 工程 + Spring Boot 3.x；
  - 内存 `Map` 模拟存储，只做 `order` 下单与查询 2 个接口；
  - 统一五字段响应体、业务错误码、全局异常处理（`@RestControllerAdvice`）、参数校验（`@Valid`）、请求头解析拦截器；
  - 业务规则测试（JUnit）与接口测试（`@SpringBootTest` + `MockMvc`）。
- **严禁提前引入**：数据库、MyBatis、Redis、Nacos、Dubbo、Docker/K8s。
- **看懂目标**：把 NestJS / FastAPI 概念完整映射到 Spring Boot 3；熟悉 Maven `pom.xml` 和 `dependency:tree`；熟悉 Java 基础类型、集合、`Optional`、`java.time`、`BigDecimal`、受检异常 vs `RuntimeException`、Lombok 基础用法。
- **风险清单**：
  - `BigDecimal` 用 `double` 构造与 `equals` 比较坑；
  - 异常被吞或受检异常处理不当；
  - Lombok `@Data` 隐藏坑。
- **过关标准**：能跑起服务；能说清一个请求从进入拦截器到抛异常被全局捕获的完整流程；知道上面几个坑会出什么事故、怎么让 AI 检查。

---

### L2：数据层与事务（MySQL + MyBatis XML + `@Transactional`）
- **本层只加**：
  - 接入 MySQL（本地 Docker 启动）；
  - 接入 **MyBatis（原生 XML 风格，贴近 MyBatis Generator 习惯：`ResultMap`、动态 SQL、Selective 更新）**；
  - 下单落库 + 唯一索引防重提交 + `@Transactional` 事务控制 + SQL 执行日志。
- **严禁提前引入**：多模块拆分、Nacos、Dubbo、XXL-Job。
- **看懂目标**：看懂 Java 项目 70% 日常业务代码（Controller → Service → Mapper Interface ↔ XML → MySQL）；彻底理解 Spring 动态代理和事务边界。
- **风险清单**：
  - `@Transactional` 失效（同类 `this.` 自调用、抛受检异常未配 `rollbackFor = Exception.class`、事务内吞异常）；
  - 长事务（事务内做耗时外部调用拖垮连接池）；
  - MyBatis `${}` SQL 注入风险、`<foreach>` 空集合报错、PageHelper 分页 `ThreadLocal` 污染坑。
- **过关标准**：看懂 Mapper XML 与数据库交互日志；知道 `@Transactional` 和动态 SQL 的主要生产隐患，能列出让 AI 检查的问题。

---

### L3：拆成微服务（Maven 多模块 + Nacos + Dubbo / 内部 HTTP）
- **本层只加**：
  - 拆成 Maven 多模块：`pbm-parent` + `pbm-common-api`（二方契约包）+ `pbm-order-service` + `pbm-member-service`；
  - 接入 **Nacos**：先配配置中心（多环境配置 + 动态刷新 `@RefreshScope` / `@ConfigurationProperties`），再配注册中心；
  - `order` 调 `member` 扣减权益：同时实现一条 **Dubbo** 调用和一条 **内部 HTTP 调用（`/api/v1/inner/...`）** 做对照。
- **严禁提前引入**：定时任务、K8s。
- **看懂目标**：看懂父子 POM 依赖继承与二方包引用；看懂 Nacos `Namespace / Group / Data ID` 与热更新机制；搞清 Dubbo Provider/Consumer 与 HTTP/Feign 的配置、超时和重试语义。
- **风险清单**：
  - Dubbo 写接口配了 `retries > 0` 导致超时重复扣减权益；
  - 接口 DTO 字段变更引发序列化/版本兼容问题；
  - 跨服务调用失败后本地事务与远端状态不一致的处理思路。
- **过关标准**：在 IDEA 里能从一个服务一路追到另一个服务的实现；能用 Nacos 实时改一个业务开关并看到生效；能审出 RPC 超时与重试红线。

---

### L4：并发与后台调度（线程池 + `CompletableFuture` + XXL-Job + Redis 锁）
- **本层只加**：
  - 一个订单详情聚合接口：用自定义 `ThreadPoolExecutor` + `CompletableFuture` 并发查多方数据（带超时兜底与上下文传递）；
  - 接入 **XXL-Job**（本地 Docker 跑调度中心）+ Redis 分布式锁：实现超时未终态订单自动关单与简易对账任务。
- **看懂目标**：看懂自定义线程池参数（核心线程/队列/拒绝策略）、异步编排、定时任务 Handler 写法与防重入。
- **风险清单**：
  - 用 `Executors.newFixedThreadPool` 无界队列埋下 OOM 雷；
  - `ThreadLocal`（如操作人手机号）在线程池复用时串号或内存泄漏；
  - 定时任务未做幂等/锁导致双实例重复跑、锁过期任务未完。
- **过关标准**：能审出 AI 生成的并发与定时任务代码中的常见缺陷；能看懂 XXL-Job 日志并手动触发一次对账/关单。

---

### L5：容器化与交付闭环（Dockerfile + K8s + CI/CD）
- **本层只加**：
  - 标准多阶段 `Dockerfile` + 容器化 JVM 参数（`-XX:MaxRAMPercentage=75.0`、OOM Dump、GC 日志）；
  - Spring Boot Actuator 暴露 `/actuator/health/liveness` 与 `/readiness`；
  - K8s 部署清单：`Deployment` + `Service`（`pbm-order`、`pbm-member`，验证 K8s DNS 解析）+ `ConfigMap/Secret` + `Startup / Readiness / Liveness` 探针；
  - 最小 CI/CD 流程（构建 JAR → 打镜像 → 滚动更新 → 一键回滚）。
- **看懂目标**：彻底打通 Java 进程和 K8s 资源限制、探针、DNS 路由、发版回滚之间的关系。
- **风险清单**：
  - 没配 `startupProbe` 导致 Java 启动慢被 `livenessProbe` 循环杀 Pod；
  - 未限制 JVM 堆占比导致容器频繁被 Linux OOMKiller 干掉。
- **过关标准**：两个服务在 K8s 里稳定跑通完整下单链路，并成功演练一次滚动发布与回滚。

---

### L6：线上排障实战（在 K8s 里主动埋雷并排查）
- **本层只加**：在跑起来的 K8s 集群里，主动注入 3 个经典 Java 生产故障并完成定位：
  1. **OOMKilled（Exit Code 137）**：调小 Pod 内存限制并制造大对象堆积，用 `kubectl describe` + HeapDump / `jmap` 定位；
  2. **线程池 / 连接池打满或死锁**：制造慢外部调用或锁竞争，进 Pod 用 `jstack` 抓线程栈定位卡点；
  3. **慢接口黑盒定位**：进 Pod 挂上 **Arthas**，实操 `trace`（查耗时分布）、`watch`（抓入参返回值）、`jad`（反编译线上类）、`thread`（查高 CPU 线程）。
- **过关标准**：面对不熟悉的 Java 线上告警，能按固定套路用 `kubectl` + `jstack` + Arthas 快速定位到具体代码行。

---

## 三、L4 之后的加餐：真实大仓阅读实战

完成 L1–L4 并看懂核心机制后，另拉一个国内真实企业级微服务开源大仓（如 `RuoYi-Cloud` 或 `yudao-cloud`），专门练 **“接手无文档历史庞大项目”**：
- 用 `pom.xml` → `application*.yml` → 网关/Controller 入口 → Mapper XML/表结构 → 定时任务 的顺序，结合 IDEA + AI 在 30 分钟内摸清一个陌生模块。
