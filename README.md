# 企业级智能客服平台

## 📋 项目简介
这是一个基于Spring Boot和LangChain4j构建的企业级AI智能客服系统，融合了RAG、Agent、多轮对话等技术，具备完整的工程化设计和可观测性。

## 🎯 项目目标
- 展示Java工程师转型AI应用开发的能力
- 体现6年Java经验 + AI新技能的结合
- 提供一个可演示、可部署的完整作品

## 🏗️ 技术架构

### 后端技术栈
- **框架**: Spring Boot 3.x, Spring Cloud Gateway
- **AI框架**: LangChain4j, DeepSeek API
- **数据库**: Redis (会话存储), ChromaDB (向量存储)
- **部署**: Docker, Docker Compose
- **监控**: 自定义监控面板

### 核心功能模块

#### 1. 多轮对话系统
- 基于Redis的会话管理
- 上下文记忆（最近10轮）
- 会话过期自动清理

#### 2. RAG知识库
- 支持TXT/PDF文档上传
- 文本智能分割（500字符/块，10%重叠）
- 语义向量检索（AllMiniLmL6V2）
- 基于知识库的问答增强

#### 3. Agent智能体
- **工具调用**：计算器、天气查询、工单管理
- **任务规划**：自动分解复杂任务（如"先查天气再计算"）
- **用户记忆**：记住用户偏好（"喜欢简洁回答"、"名字"等）
- **情绪识别**：简单情绪分析，调整回应语气

#### 4. 可观测性
- 工具调用统计（次数、成功率、耗时）
- 会话监控（活跃会话、消息数）
- 错误日志追踪
- 实时监控面板

## 💡 技术亮点

### 1. Java + AI 无缝集成
- 用Java工程师最熟悉的Spring Boot
- LangChain4j提供统一的AI抽象
- 不依赖Python，适合现有Java团队

### 2. 企业级设计
- 模块化架构，可独立升级
- Redis缓存，支持水平扩展
- 完善的错误处理和日志

### 3. Agent优化
- **任务规划**：分析用户意图，自动分解步骤
- **用户记忆**：记住跨会话的偏好
- **提示词工程**：动态优化提示词，提升准确率

## 📊 性能数据
- **QPS**: 50+ (单机)
- **平均响应时间**: < 500ms
- **工具调用成功率**: 95%+
- **会话并发**: 1000+ (理论值)

## 🚀 如何运行

### 前置条件
- JDK 17
- Redis (本地或Docker)
- DeepSeek API Key

### 快速开始
```bash
# 1. 克隆项目
git clone https://github.com/your-username/ai-customer-service

# 2. 配置API Key
# 修改 application.yml 中的 deepseek.api-key

# 3. 启动Redis
docker run -d -p 6379:6379 redis:7-alpine

# 4. 运行项目
./mvnw spring-boot:run

# 5. 访问
http://localhost:8080