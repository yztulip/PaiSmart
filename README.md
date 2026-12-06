# PaiSmart 企业知识库

PaiSmart 将文档上传、解析索引和带引用问答串成一条工作流。后端使用 Java 17、Spring Boot、MySQL、Redis、Kafka、MinIO 和 Elasticsearch，前端使用 Vue 3、TypeScript 和 Vite。

本仓库以 [javabetter/PaiSmart](https://gitcode.com/javabetter/PaiSmart) 为基础，保留 [Apache 2.0 许可证](LICENSE)。

## 核心能力

- **文档入库**：支持分片上传、MinIO 合并、异步解析和向量化。MySQL 事务 Outbox 持久化 Kafka 投递意图，消费端通过条件更新认领任务，支持重复投递跳过及心跳超时重投。
- **混合检索**：BM25 与 KNN 独立召回，使用 RRF 融合和可配置的重排模型。权限过滤覆盖两路召回，文档可见性由所有者、公开状态和有效组织标签决定。
- **流式问答**：WebSocket 推送回答，Redis 保存生成快照，MySQL 保存问答和文档、页码、分块映射。历史回答可以定位原文。
- **索引与检索验证**：本地隔离环境验证 Kafka 投递失败补发、重复投递幂等和心跳超时接管，并核对恢复后的 Elasticsearch 分块可检索性。

## 本地启动

准备 Java 17、Maven、Docker Compose、Node.js 和支持仓库锁文件及 allowBuilds 配置的 pnpm。

1. 将根目录的 `.env.example` 复制为 `.env`，配置本地 MySQL、Redis、Elasticsearch、MinIO、JWT 及所需模型服务。开发前端默认访问后端 8081 端口。
2. 在仓库根目录启动基础服务。

   ```bash
   docker compose --env-file .env -f docs/docker-compose.yaml up -d
   ```

3. 确认依赖就绪后，在仓库根目录启动后端。

   ```bash
   mvn spring-boot:run
   ```

4. 在另一个终端启动前端，访问 http://localhost:9527。

   ```bash
   cd frontend
   pnpm install --frozen-lockfile
   pnpm dev
   ```

| 服务 | 本地端口 |
| --- | --- |
| 后端 / 前端 | 8081 / 9527 |
| MySQL / Redis | 13306 / 6379 |
| Kafka / Elasticsearch | 9092 / 9200 |
| MinIO API / 控制台 | 19000 / 19001 |

## 模型服务配置

在根目录未跟踪的 `.env` 配置模型密钥。公开的 `.env.example` 只提供配置项名称和空白密钥示例。

- `DEEPSEEK_API_KEY` 用于回答生成。
- `EMBEDDING_API_KEY` 用于文档与查询向量化。
- `SEARCH_RERANK_API_KEY` 可单独配置重排服务凭据。

模型服务可使用对应的 URL、模型名和重排开关配置。部署地址与 SSH 凭据同样由本机环境提供。

## 检索评测

[评测说明](docs/eval/paismart-evaluation.md)记录了 45 题对照的题集、指标口径和复现方式。手动上传本 README 后，可以使用 [最小评测题集](src/main/resources/eval/sample-eval.jsonl) 验证评测入口。

## 项目结构

| 路径 | 内容 |
| --- | --- |
| `src/main/java` | 后端服务、Kafka 消费与 WebSocket 问答 |
| `src/test/java` | 后端单元及集成测试 |
| `frontend/` | Vue 应用和前端工作区 |
| `docs/databases/` | 数据库结构与迁移 |
| `docs/eval/` | 检索评测题集与说明 |
| `scripts/` | 评测复算、验收及部署工具 |
