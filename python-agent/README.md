# ZHIPIN Python Agent Service

基于 Python + FastAPI + LangChain 的 AI Agent 服务，用于处理招聘平台的智能对话和工具调用。

## 功能特性

- **智能对话**：支持多轮对话，理解用户意图
- **工具调用**：自动调用相关工具完成任务
- **职位搜索**：根据条件搜索职位
- **职位发布**：帮助企业发布新职位
- **应聘管理**：查看、审核应聘申请
- **企业信息**：查询企业详细信息

## 支持的工具

| 工具名称 | 功能描述 |
|---------|---------|
| `search_jobs` | 搜索职位 |
| `apply_job` | 投递职位 |
| `get_current_user` | 获取用户信息 |
| `create_job` | 发布新职位 |
| `list_applications` | 查询应聘记录 |
| `review_application` | 审核应聘申请 |
| `get_current_time` | 获取当前时间 |
| `get_company_info` | 查询企业信息 |

## 安装依赖

```bash
cd python-agent
pip install -r requirements.txt
```

## 配置环境变量

复制 `.env.example` 为 `.env` 并填写配置：

```bash
cp .env.example .env
```

编辑 `.env` 文件：

```env
# DeepSeek API 配置
DEEPSEEK_API_KEY=your_api_key_here
DEEPSEEK_BASE_URL=https://api.deepseek.com

# 数据库配置
DB_HOST=localhost
DB_PORT=3306
DB_USER=root
DB_PASSWORD=your_password_here
DB_NAME=zhipin

# Agent 服务端口
AGENT_PORT=5000
```

## 启动服务

```bash
python main.py
```

服务将在 `http://localhost:5000` 启动。

## API 接口

### 聊天接口

**POST** `/api/agent/chat`

请求体：
```json
{
  "message": "帮我搜索北京的Java开发职位",
  "employer_id": 123,
  "jobseeker_id": null,
  "history": [
    {"role": "user", "content": "你好"},
    {"role": "assistant", "content": "你好！我是寻才助手，有什么可以帮您的吗？"}
  ]
}
```

响应：
```json
{
  "message": "为您找到以下Java开发职位：\n\n[1] 高级Java开发工程师 | XX公司 | 北京 | 20K-30K\n...",
  "jobs": [
    {
      "id": 1,
      "title": "高级Java开发工程师",
      "companyName": "XX公司",
      "location": "北京",
      "salaryMin": 20,
      "salaryMax": 30,
      "skills": "Java, Spring Boot, MySQL",
      "experience": "3-5年",
      "description": "..."
    }
  ],
  "applications": []
}
```

### 健康检查

**GET** `/api/agent/health`

响应：
```json
{
  "status": "ok",
  "service": "zhipin-agent"
}
```

## 项目结构

```
python-agent/
├── main.py          # FastAPI 主应用
├── agent.py         # Agent 核心逻辑
├── tools.py         # 工具函数实现
├── models.py        # 数据库模型
├── database.py      # 数据库连接
├── config.py        # 配置文件
├── requirements.txt # Python 依赖
├── .env.example     # 环境变量示例
└── README.md        # 项目说明
```

## 与 Java 后端集成

在 Java 后端中调用 Python Agent 服务：

```java
RestTemplate restTemplate = new RestTemplate();
String agentUrl = "http://localhost:5000/api/agent/chat";

Map<String, Object> request = new HashMap<>();
request.put("message", userMessage);
request.put("employerId", employerId);
request.put("history", history);

ResponseEntity<ChatResponse> response = restTemplate.postForEntity(
    agentUrl, request, ChatResponse.class
);
```

## 注意事项

1. 确保数据库已正确配置并创建了相应的表
2. 需要有效的 DeepSeek API Key
3. 生产环境建议使用 Gunicorn 或 uvicorn 的多进程模式
4. 建议使用 Nginx 进行反向代理
