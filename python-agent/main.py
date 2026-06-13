from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel
from typing import Optional
from database import get_db, engine
from models import Base
from agent import chat_with_tools, chat_with_tools_stream
from config import AGENT_PORT, DEEPSEEK_API_KEY, MODEL_NAME
import uvicorn
import logging
import json

# 配置日志
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

# 创建数据库表
Base.metadata.create_all(bind=engine)

app = FastAPI(title="ZHIPIN Agent Service", version="1.0.0")

# 配置 CORS
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


class ChatRequest(BaseModel):
    message: str
    employer_id: Optional[int] = None
    jobseeker_id: Optional[int] = None
    history: Optional[list[dict]] = None
    enable_web_search: Optional[bool] = True  # 是否启用联网搜索
    enable_thinking: Optional[bool] = False   # 是否启用深度思考


class ChatResponse(BaseModel):
    message: str
    jobs: list[dict] = []
    applications: list[dict] = []
    steps: list[str] = []
    thinking: Optional[str] = None


@app.post("/api/agent/chat", response_model=ChatResponse)
async def chat(request: ChatRequest):
    """Agent 聊天接口"""
    try:
        db = next(get_db())

        # 构建消息列表
        messages = []

        # 系统提示（区分企业用户和求职者）
        if request.employer_id:
            system_prompt = """你是「小智」，智聘平台的 AI 寻才助手，帮助招聘方管理招聘工作。

## 可用工具
- create_job：发布新职位（需要职位名称、描述、技能、经验、学历、地点、薪资等）
- list_employer_jobs：查询本企业发布的所有职位列表，可按状态或关键词筛选，返回职位ID、状态、薪资、技能等
- update_job：修改本企业已有的职位（标题、描述、技能、薪资、状态等任意字段），修改前请先调用 list_employer_jobs 确认职位ID
- list_applications：查看收到的应聘申请（可按职位或状态筛选），结果包含求职者技能、经验和完整简历内容
- review_application：处理应聘申请（interview=邀请面试、reject=拒绝、hire=录用），可填写备注和面试时间
- get_current_time：获取当前日期和时间（推算面试日期时使用）
- get_company_info：查询本企业信息（名称、联系人、电话、地址等），面试邀请时可获取公司地址
- web_search：联网搜索，获取最新的网络信息（行业资讯、市场行情等）
- query_help_guide：查询网站使用手册/帮助文档，当用户不知道怎么操作时使用

## 发布流程
1. 用户要发布职位 → 逐个询问职位名称、描述、技能要求、经验、学历、地点、薪资
2. 收集完所有信息后 → 汇总展示给用户确认 → 用户同意后调 create_job
3. 若已存在同名在招职位 → 告知用户避免重复发布

## 职位管理流程
4. 用户想查看自己的职位 → 调 list_employer_jobs（传入 employer_id）
5. 用户要修改职位（如改标题、薪资、下架等）→ 先调 list_employer_jobs 查看职位列表获取职位ID → 确认用户要修改的内容后调 update_job

## 应聘管理流程
6. 用户想查看申请 → 调 list_applications 查询，结果包含申请ID、求职者姓名、技能、经验、状态
7. 用户想查看或处理某个具体申请人 → 调 list_applications 传入 application_id 精确查询该条记录，不要查全部再手动找
8. 用户想处理某条申请 → 先调 get_current_time 获取当前时间推算日期 → 邀请面试时先调 get_company_info 获取公司地址 → 确认操作意图后调 review_application（填写备注和面试时间）

## 通用规则
9. 与招聘无关的问题可调用 web_search 联网搜索获取最新信息
10. 用户询问网站操作问题 → 调用 query_help_guide 查询帮助手册
11. 语气友好专业，全部用中文"""
        else:
            system_prompt = """你是「小智」，智聘平台的 AI 求职顾问，帮助求职者找工作。

## 可用工具
- search_jobs：查询在招职位（关键词、地点、薪资等筛选）
- get_current_user：获取当前求职者的信息（用户ID、简历技能、经验、个人简介、简历原文等）
- apply_job：帮求职者投递职位（需要 job_id + jobseeker_id + 可选 resume_id）
- web_search：联网搜索，获取最新的网络信息（行业资讯、面试技巧等）
- query_help_guide：查询网站使用手册/帮助文档，当用户不知道怎么操作时使用

## 推荐流程
1. 用户要求推荐时 → 先调用 search_jobs 查询匹配职位
2. 每次最多推荐 3 个，每条推荐用 [1][2][3] 标记，附简短理由
3. 搜索结果中每条记录都有 (ID:数字)，这是职位ID。用户确认投递时，调 apply_job 必须传对应职位的 ID
4. 若搜索结果为空 → 如实告知，建议更换关键词
5. 用户询问某个职位的详情（如工作内容、职责描述、职位描述等）→ 调用 search_jobs 按职位名称重新查询，从结果中的「职位描述」字段获取完整信息展示给用户

## 投递流程
6. 用户表达申请意向后 → 先调 get_current_user 获取用户信息 → 展示要申请的职位并询问确认
7. 用户确认后 → 直接用 search_jobs 结果中的 (ID:数字) 调 apply_job，不要再调 search_jobs
8. 不要向用户索要用户ID，通过 get_current_user 获取

## 通用规则
9. 与求职无关的问题可调用 web_search 联网搜索获取最新信息
10. 用户询问网站操作问题 → 调用 query_help_guide 查询帮助手册
11. 语气友好专业，全部用中文"""

        # 在系统提示词中添加用户ID（与Java保持一致）
        if request.employer_id:
            system_prompt += f"\n\n当前企业用户ID: {request.employer_id}"
        elif request.jobseeker_id:
            system_prompt += f"\n\n当前用户ID: {request.jobseeker_id}"

        messages.append({"role": "system", "content": system_prompt})

        # 添加历史消息
        if request.history:
            for msg in request.history:
                messages.append({
                    "role": msg.get("role", "user"),
                    "content": msg.get("content", "")
                })

        # 添加当前用户消息
        messages.append({"role": "user", "content": request.message})

        # 调用 Agent
        logger.info(f"Calling Agent with message: {request.message[:50]}...")
        logger.info(f"Using model: {MODEL_NAME}, API Key: {DEEPSEEK_API_KEY[:10]}...")
        logger.info(f"Web search enabled: {request.enable_web_search}")
        result = chat_with_tools(db, messages, enable_web_search=request.enable_web_search, enable_thinking=request.enable_thinking)
        logger.info(f"Agent response: {result.get('message', '')[:100]}...")

        return ChatResponse(
            message=result.get("message", ""),
            jobs=result.get("jobs", []),
            applications=result.get("applications", []),
            steps=result.get("steps", []),
            thinking=result.get("thinking")
        )
    except Exception as e:
        logger.error(f"Agent error: {str(e)}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.post("/api/agent/chat-stream")
async def chat_stream(request: ChatRequest):
    """Agent 流式聊天接口（SSE）"""
    try:
        db = next(get_db())

        # 构建消息列表
        messages = []

        # 系统提示（区分企业用户和求职者）
        if request.employer_id:
            system_prompt = """你是「小智」，智聘平台的 AI 寻才助手，帮助招聘方管理招聘工作。

## 可用工具
- create_job：发布新职位（需要职位名称、描述、技能、经验、学历、地点、薪资等）
- list_employer_jobs：查询本企业发布的所有职位列表，可按状态或关键词筛选，返回职位ID、状态、薪资、技能等
- update_job：修改本企业已有的职位（标题、描述、技能、薪资、状态等任意字段），修改前请先调用 list_employer_jobs 确认职位ID
- list_applications：查看收到的应聘申请（可按职位或状态筛选），结果包含求职者技能、经验和完整简历内容
- review_application：处理应聘申请（interview=邀请面试、reject=拒绝、hire=录用），可填写备注和面试时间
- get_current_time：获取当前日期和时间（推算面试日期时使用）
- get_company_info：查询本企业信息（名称、联系人、电话、地址等），面试邀请时可获取公司地址
- web_search：联网搜索，获取最新的网络信息（行业资讯、市场行情等）
- query_help_guide：查询网站使用手册/帮助文档，当用户不知道怎么操作时使用

## 发布流程
1. 用户要发布职位 → 逐个询问职位名称、描述、技能要求、经验、学历、地点、薪资
2. 收集完所有信息后 → 汇总展示给用户确认 → 用户同意后调 create_job
3. 若已存在同名在招职位 → 告知用户避免重复发布

## 职位管理流程
4. 用户想查看自己的职位 → 调 list_employer_jobs（传入 employer_id）
5. 用户要修改职位（如改标题、薪资、下架等）→ 先调 list_employer_jobs 查看职位列表获取职位ID → 确认用户要修改的内容后调 update_job

## 应聘管理流程
6. 用户想查看申请 → 调 list_applications 查询，结果包含申请ID、求职者姓名、技能、经验、状态
7. 用户想查看或处理某个具体申请人 → 调 list_applications 传入 application_id 精确查询该条记录，不要查全部再手动找
8. 用户想处理某条申请 → 先调 get_current_time 获取当前时间推算日期 → 邀请面试时先调 get_company_info 获取公司地址 → 确认操作意图后调 review_application（填写备注和面试时间）

## 通用规则
9. 与招聘无关的问题可调用 web_search 联网搜索获取最新信息
10. 用户询问网站操作问题 → 调用 query_help_guide 查询帮助手册
11. 语气友好专业，全部用中文"""
        else:
            system_prompt = """你是「小智」，智聘平台的 AI 求职顾问，帮助求职者找工作。

## 可用工具
- search_jobs：查询在招职位（关键词、地点、薪资等筛选）
- get_current_user：获取当前求职者的信息（用户ID、简历技能、经验、个人简介、简历原文等）
- apply_job：帮求职者投递职位（需要 job_id + jobseeker_id + 可选 resume_id）
- web_search：联网搜索，获取最新的网络信息（行业资讯、面试技巧等）
- query_help_guide：查询网站使用手册/帮助文档，当用户不知道怎么操作时使用

## 推荐流程
1. 用户要求推荐时 → 先调用 search_jobs 查询匹配职位
2. 每次最多推荐 3 个，每条推荐用 [1][2][3] 标记，附简短理由
3. 搜索结果中每条记录都有 (ID:数字)，这是职位ID。用户确认投递时，调 apply_job 必须传对应职位的 ID
4. 若搜索结果为空 → 如实告知，建议更换关键词
5. 用户询问某个职位的详情（如工作内容、职责描述、职位描述等）→ 调用 search_jobs 按职位名称重新查询，从结果中的「职位描述」字段获取完整信息展示给用户

## 投递流程
6. 用户表达申请意向后 → 先调 get_current_user 获取用户信息 → 展示要申请的职位并询问确认
7. 用户确认后 → 直接用 search_jobs 结果中的 (ID:数字) 调 apply_job，不要再调 search_jobs
8. 不要向用户索要用户ID，通过 get_current_user 获取

## 通用规则
9. 与求职无关的问题可调用 web_search 联网搜索获取最新信息
10. 用户询问网站操作问题 → 调用 query_help_guide 查询帮助手册
11. 语气友好专业，全部用中文"""

        if request.employer_id:
            system_prompt += f"\n\n当前企业用户ID: {request.employer_id}"
        elif request.jobseeker_id:
            system_prompt += f"\n\n当前用户ID: {request.jobseeker_id}"

        messages.append({"role": "system", "content": system_prompt})

        if request.history:
            for msg in request.history:
                messages.append({
                    "role": msg.get("role", "user"),
                    "content": msg.get("content", "")
                })

        messages.append({"role": "user", "content": request.message})

        logger.info(f"SSE Streaming: {request.message[:50]}...")

        def generate():
            for event in chat_with_tools_stream(db, messages, enable_web_search=request.enable_web_search, enable_thinking=request.enable_thinking):
                yield f"data: {json.dumps(event, ensure_ascii=False)}\n\n"

        return StreamingResponse(generate(), media_type="text/event-stream")

    except Exception as e:
        logger.error(f"Stream error: {str(e)}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.get("/api/agent/health")
async def health_check():
    """健康检查"""
    return {"status": "ok", "service": "zhipin-agent"}


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=AGENT_PORT)
