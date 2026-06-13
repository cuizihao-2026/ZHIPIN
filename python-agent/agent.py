import json
import os
from typing import Any
from openai import OpenAI
from sqlalchemy.orm import Session
from config import DEEPSEEK_API_KEY, DEEPSEEK_BASE_URL, MODEL_NAME, MAX_ROUNDS
import tools
from search_tool import web_search_sync
import time


def get_tools_definition() -> list[dict]:
    """获取工具定义"""
    return [
        {
            "type": "function",
            "function": {
                "name": "search_jobs",
                "description": "根据条件从数据库查询在招职位，返回结果包含：职位名称、公司名、薪资、地点、技能要求、经验要求、职位描述。用户询问职位详情时，请从结果中提取描述信息告知用户。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "keyword": {"type": "string", "description": "搜索关键词，如职位名称、技能等"},
                        "location": {"type": "string", "description": "工作地点，如 北京、上海、深圳"},
                        "experience": {"type": "string", "description": "经验要求，如 1-3年、3-5年、5-10年"},
                        "education": {"type": "string", "description": "学历要求，如 本科、硕士、大专"},
                        "min_salary": {"type": "number", "description": "最低薪资(K/月)"},
                        "limit": {"type": "number", "description": "返回结果数量上限，默认10"}
                    }
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "apply_job",
                "description": "投递职位，求职者申请某个职位时调用",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "job_id": {"type": "number", "description": "职位ID"},
                        "jobseeker_id": {"type": "number", "description": "求职者用户ID"},
                        "resume_id": {"type": "number", "description": "简历ID（可选）"}
                    },
                    "required": ["job_id", "jobseeker_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "get_current_user",
                "description": "获取当前登录用户的详细信息，包括姓名、邮箱、电话、工作年限、技能等",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "user_id": {"type": "number", "description": "用户ID"}
                    },
                    "required": ["user_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "create_job",
                "description": "发布新职位，当企业用户要求发布职位时调用",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "employer_id": {"type": "number", "description": "企业用户ID"},
                        "title": {"type": "string", "description": "职位名称"},
                        "description": {"type": "string", "description": "职位描述"},
                        "skills": {"type": "string", "description": "技能要求"},
                        "experience": {"type": "string", "description": "经验要求"},
                        "education": {"type": "string", "description": "学历要求"},
                        "location": {"type": "string", "description": "工作地点"},
                        "salary_min": {"type": "number", "description": "最低薪资(K/月)"},
                        "salary_max": {"type": "number", "description": "最高薪资(K/月)"}
                    },
                    "required": ["employer_id", "title"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "list_applications",
                "description": "查询当前企业收到的应聘记录列表，可按职位ID或状态筛选",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "employer_id": {"type": "number", "description": "企业用户ID"},
                        "job_id": {"type": "number", "description": "职位ID（可选，按职位筛选）"},
                        "status": {"type": "number", "description": "状态筛选：1-待查看 2-已查看 3-面试邀请 4-不合适 5-已录用"},
                        "application_id": {"type": "number", "description": "申请ID（可选，精确查询单条）"}
                    },
                    "required": ["employer_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "review_application",
                "description": "审核应聘申请，支持标记已查看、邀请面试、拒绝、录用等操作",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "application_id": {"type": "number", "description": "申请ID"},
                        "action": {"type": "string", "description": "操作类型：approve/interview(邀请面试), reject(拒绝), hire(录用)"},
                        "note": {"type": "string", "description": "备注信息"},
                        "interview_time": {"type": "string", "description": "面试时间，格式：2024-01-01 10:00:00"}
                    },
                    "required": ["application_id", "action"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "list_employer_jobs",
                "description": "查询本企业发布的所有职位列表，可按状态筛选（1=在招, 2=草稿, 3=已下架）或按关键词搜索职位名称，返回每个职位的ID、名称、状态、薪资、地点、技能要求、描述",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "employer_id": {"type": "number", "description": "企业用户ID"},
                        "status": {"type": "number", "description": "状态筛选：1=在招, 2=草稿, 3=已下架（可选，不传则查全部）"},
                        "keyword": {"type": "string", "description": "按职位名称模糊搜索（可选）"}
                    },
                    "required": ["employer_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "update_job",
                "description": "修改本企业已有职位的任意字段，包括名称、描述、技能、经验、学历、地点、薪资、状态(1=在招,2=草稿,3=已下架)。只需传入要修改的字段，未传字段保持不变。修改前建议先调用 list_employer_jobs 确认职位ID。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "employer_id": {"type": "number", "description": "企业用户ID"},
                        "job_id": {"type": "number", "description": "要修改的职位ID"},
                        "title": {"type": "string", "description": "新的职位名称（可选）"},
                        "description": {"type": "string", "description": "新的职位描述（可选）"},
                        "skills": {"type": "string", "description": "新的技能要求（可选）"},
                        "experience": {"type": "string", "description": "新的经验要求（可选）"},
                        "education": {"type": "string", "description": "新的学历要求（可选）"},
                        "location": {"type": "string", "description": "新的工作地点（可选）"},
                        "salary_min": {"type": "number", "description": "新的最低薪资K/月（可选）"},
                        "salary_max": {"type": "number", "description": "新的最高薪资K/月（可选）"},
                        "status": {"type": "number", "description": "新的状态：1=在招, 2=草稿, 3=已下架（可选）"}
                    },
                    "required": ["employer_id", "job_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "get_current_time",
                "description": "获取当前的日期和时间（含星期），可用来确定当天日期、推算面试日期等",
                "parameters": {
                    "type": "object",
                    "properties": {},
                    "required": []
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "get_company_info",
                "description": "查询当前企业的详细信息，包括企业名称、联系人、电话、邮箱、地址、行业、规模等。在发送面试邀请时调用此函数获取公司地址等信息。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "employer_id": {"type": "number", "description": "企业用户ID"}
                    },
                    "required": ["employer_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "web_search",
                "description": "联网搜索，获取最新的网络信息。当用户询问与招聘无关的问题、需要查询实时信息、或需要获取行业资讯时调用此函数。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "query": {"type": "string", "description": "搜索关键词"},
                        "num_results": {"type": "number", "description": "返回结果数量，默认5"}
                    },
                    "required": ["query"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "query_help_guide",
                "description": "查询网站使用手册/帮助文档。当用户询问如何使用网站的某项功能、操作流程不清楚、不知道怎么操作时调用此函数。支持按角色(seeker求职者/employer企业)和关键词(topic)筛选相关内容。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "role": {"type": "string", "description": "用户角色：seeker=求职者, employer=企业。不传则返回通用+对应角色内容"},
                        "topic": {"type": "string", "description": "按主题关键词搜索帮助内容，如：简历、职位、申请、面试、发布、密码等（可选）"}
                    },
                    "required": []
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "update_resume_content",
                "description": "修改简历的解析原文内容。当用户要求更新简历原文、重新解析简历、或修改简历内容时调用。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "user_id": {"type": "number", "description": "求职者用户ID"},
                        "content": {"type": "string", "description": "新的简历原文内容"}
                    },
                    "required": ["user_id", "content"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "update_resume_info",
                "description": "修改简历的个人信息，包括姓名、邮箱、电话、工作年限、个人简介、技能等。只需传入要修改的字段，未传字段保持不变。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "user_id": {"type": "number", "description": "求职者用户ID"},
                        "name": {"type": "string", "description": "姓名（可选）"},
                        "email": {"type": "string", "description": "邮箱（可选）"},
                        "phone": {"type": "string", "description": "电话（可选）"},
                        "experience": {"type": "string", "description": "工作年限，如：3年、5-10年（可选）"},
                        "summary": {"type": "string", "description": "个人简介/自我评价（可选）"},
                        "skills": {"type": "string", "description": "技能列表，多个技能用逗号分隔（可选）"}
                    },
                    "required": ["user_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "mock_interview",
                "description": "模拟面试工具。根据职位和求职者简历生成面试问题，支持综合面试、技术面试、行为面试、情景面试等类型。当求职者想要练习面试、准备面试、或进行模拟面试时调用。",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "user_id": {"type": "number", "description": "求职者用户ID"},
                        "job_id": {"type": "number", "description": "职位ID（可选，指定后会根据职位要求生成针对性问题）"},
                        "question_type": {"type": "string", "description": "面试类型：comprehensive(综合), technical(技术), behavioral(行为), situational(情景)。不传默认为comprehensive"}
                    },
                    "required": ["user_id"]
                }
            }
        }
    ]


def execute_function(db: Session, func_name: str, arguments: dict) -> dict[str, Any]:
    """执行工具函数"""
    if func_name == "search_jobs":
        return tools.search_jobs(db, **arguments)
    elif func_name == "apply_job":
        return tools.apply_job(db, **arguments)
    elif func_name == "get_current_user":
        return tools.get_current_user(db, **arguments)
    elif func_name == "create_job":
        return tools.create_job(db, **arguments)
    elif func_name == "list_employer_jobs":
        return tools.list_employer_jobs(db, **arguments)
    elif func_name == "update_job":
        return tools.update_job(db, **arguments)
    elif func_name == "list_applications":
        return tools.list_applications(db, **arguments)
    elif func_name == "review_application":
        return tools.review_application(db, **arguments)
    elif func_name == "get_current_time":
        return tools.get_current_time()
    elif func_name == "get_company_info":
        return tools.get_company_info(db, **arguments)
    elif func_name == "web_search":
        return web_search_sync(**arguments)
    elif func_name == "query_help_guide":
        return tools.query_help_guide(**arguments)
    elif func_name == "update_resume_content":
        return tools.update_resume_content(db, **arguments)
    elif func_name == "update_resume_info":
        return tools.update_resume_info(db, **arguments)
    elif func_name == "mock_interview":
        return tools.mock_interview(db, **arguments)
    else:
        return {"text": f"未知函数: {func_name}", "jobs": []}


def chat_with_tools(db: Session, messages: list[dict], max_rounds: int = MAX_ROUNDS, enable_web_search: bool = True, enable_thinking: bool = False) -> dict[str, Any]:
    """Agent 多轮对话，支持工具调用"""
    client = OpenAI(api_key=DEEPSEEK_API_KEY, base_url=DEEPSEEK_BASE_URL)
    tools_definition = get_tools_definition()

    if not enable_web_search:
        tools_definition = [t for t in tools_definition if t["function"]["name"] != "web_search"]

    seen_ids = set()
    all_jobs = []
    all_applications = []
    all_thinking = ""  # 积累思考内容
    steps = []

    steps.append("正在思考...")

    extra_body = {"thinking": {"type": "enabled"}} if enable_thinking else None

    for round_num in range(max_rounds):
        response = client.chat.completions.create(
            model=MODEL_NAME,
            messages=messages,
            tools=tools_definition,
            tool_choice="auto",
            extra_body=extra_body
        )

        choice = response.choices[0]
        message = choice.message

        # 捕获思考内容
        thinking = getattr(message, 'reasoning_content', None) or ""
        if thinking:
            all_thinking += thinking

        if not message.tool_calls:
            final_content = message.content or ""
            if all_jobs:
                ctx = "\n\n===== 以下为已搜索到的职位完整信息（后续对话中可直接参考）=====\n"
                for job in all_jobs:
                    ctx += f"职位ID:{job['id']} 名称:{job['title']} 公司:{job.get('companyName', '未知')} "
                    ctx += f"地点:{job.get('location', '未知')} 薪资:{job.get('salaryMin', '?')}K-{job.get('salaryMax', '?')}K "
                    ctx += f"技能:{job.get('skills', '无')} 描述:{job.get('description', '无')}\n"
                final_content += ctx

            steps.append("正在生成回复...")

            result = {
                "message": final_content,
                "jobs": all_jobs,
                "applications": all_applications,
                "steps": steps
            }
            if all_thinking:
                result["thinking"] = all_thinking
            return result

        # 添加 assistant 消息
        assistant_msg = {
            "role": "assistant",
            "content": message.content,
            "tool_calls": [
                {
                    "id": tc.id,
                    "type": "function",
                    "function": {
                        "name": tc.function.name,
                        "arguments": tc.function.arguments
                    }
                }
                for tc in message.tool_calls
            ]
        }
        messages.append(assistant_msg)

        # 执行工具调用
        for tc in message.tool_calls:
            func_name = tc.function.name
            try:
                arguments = json.loads(tc.function.arguments)
            except json.JSONDecodeError:
                arguments = {}

            # 记录操作步骤
            tool_status = get_tool_status(func_name, arguments)
            steps.append(tool_status)

            result = execute_function(db, func_name, arguments)

            # 添加工具结果消息
            tool_msg = {
                "role": "tool",
                "tool_call_id": tc.id,
                "content": result.get("text", "")
            }
            messages.append(tool_msg)

            # 收集职位数据
            jobs = result.get("jobs", [])
            for job in jobs:
                if "applicationId" in job and job.get("applicationId"):
                    all_applications.append(job)
                    continue
                job_id = job.get("id")
                if job_id and job_id not in seen_ids:
                    seen_ids.add(job_id)
                    all_jobs.append(job)

    # 达到最大轮次
    response = client.chat.completions.create(
        model=MODEL_NAME,
        messages=messages,
        tools=tools_definition,
        tool_choice="auto"
    )

    final_content = response.choices[0].message.content or ""
    if all_jobs:
        ctx = "\n\n===== 以下为已搜索到的职位完整信息（后续对话中可直接参考）=====\n"
        for job in all_jobs:
            ctx += f"职位ID:{job['id']} 名称:{job['title']} 公司:{job.get('companyName', '未知')} "
            ctx += f"地点:{job.get('location', '未知')} 薪资:{job.get('salaryMin', '?')}K-{job.get('salaryMax', '?')}K "
            ctx += f"技能:{job.get('skills', '无')} 描述:{job.get('description', '无')}\n"
        final_content += ctx

    steps.append("正在生成回复...")

    return {
        "message": final_content,
        "jobs": all_jobs,
        "applications": all_applications,
        "steps": steps
    }


def _stream_api_call(client, tools_definition, messages, capture_thinking=False):
    """
    流式调用一次 OpenAI API。
    通过 yield 输出 ('content', text) 或 ('thinking', text) 元组。
    返回 (full_content, tc_list, thinking_content)。
    """
    content_parts = []
    thinking_parts = []
    tool_calls_acc = {}  # index -> dict

    extra_body = {"thinking": {"type": "enabled"}} if capture_thinking else None

    stream = client.chat.completions.create(
        model=MODEL_NAME,
        messages=messages,
        tools=tools_definition,
        tool_choice="auto",
        stream=True,
        extra_body=extra_body
    )

    for chunk in stream:
        delta = chunk.choices[0].delta if chunk.choices else None
        if delta is None:
            continue

        # DeepSeek-R1 思考内容
        if capture_thinking and hasattr(delta, 'reasoning_content') and delta.reasoning_content:
            thinking_parts.append(delta.reasoning_content)
            yield ("thinking", delta.reasoning_content)

        if delta.content:
            content_parts.append(delta.content)
            yield ("content", delta.content)

        if delta.tool_calls:
            for tc in delta.tool_calls:
                idx = tc.index
                if idx not in tool_calls_acc:
                    tool_calls_acc[idx] = {"id": "", "function_name": "", "arguments_str": ""}
                if tc.id:
                    tool_calls_acc[idx]["id"] = tc.id
                if tc.function:
                    if tc.function.name:
                        tool_calls_acc[idx]["function_name"] += tc.function.name
                    if tc.function.arguments:
                        tool_calls_acc[idx]["arguments_str"] += tc.function.arguments

    full_content = "".join(content_parts)
    full_thinking = "".join(thinking_parts)
    tc_list = []
    for idx in sorted(tool_calls_acc.keys()):
        tc = tool_calls_acc[idx]
        tc_list.append({
            "id": tc["id"],
            "function_name": tc["function_name"],
            "arguments_str": tc["arguments_str"]
        })
    return full_content, tc_list, full_thinking


def chat_with_tools_stream(db: Session, messages: list[dict], max_rounds: int = MAX_ROUNDS, enable_web_search: bool = True, enable_thinking: bool = False):
    """Agent 多轮对话流式版本，全程流式 API，最终回复逐字 SSE 推送"""
    client = OpenAI(api_key=DEEPSEEK_API_KEY, base_url=DEEPSEEK_BASE_URL)
    tools_definition = get_tools_definition()

    if not enable_web_search:
        tools_definition = [t for t in tools_definition if t["function"]["name"] != "web_search"]

    seen_ids = set()
    all_jobs = []
    all_applications = []
    all_thinking = ""
    steps_with_thinking = []  # [{text, thinking}] 每一步附带该轮思考内容

    yield {"type": "status", "message": "正在思考..."}

    for round_num in range(max_rounds):
        # 流式调用 API，内部消费所有 chunk
        gen = _stream_api_call(client, tools_definition, messages, capture_thinking=enable_thinking)
        content = ""
        round_thinking = ""
        try:
            while True:
                typ, text = next(gen)
                if typ == "content":
                    content += text
                elif typ == "thinking":
                    round_thinking += text
        except StopIteration as e:
            content, tc_list, _ = e.value

        # 积累总思考（保留兼容）
        if round_thinking:
            all_thinking += round_thinking

        # 每轮思考实时推送给前端（在步骤之前推送）
        if round_thinking:
            for i in range(0, len(round_thinking), 12):
                yield {"type": "thinking", "message": round_thinking[i:i + 12]}
                time.sleep(0.01)

        # 判断是否最终轮：无工具调用
        if not tc_list:
            # 最终步骤
            final_step = "正在生成回复..."
            steps_with_thinking.append({"text": final_step, "thinking": round_thinking})

            # 按小块推送正文内容
            chunk_size = 6
            for i in range(0, len(content), chunk_size):
                yield {"type": "content", "message": content[i:i + chunk_size]}
                time.sleep(0.02)

            if all_jobs:
                ctx = "\n\n===== 以下为已搜索到的职位完整信息（后续对话中可直接参考）=====\n"
                for job in all_jobs:
                    ctx += f"职位ID:{job['id']} 名称:{job['title']} 公司:{job.get('companyName', '未知')} "
                    ctx += f"地点:{job.get('location', '未知')} 薪资:{job.get('salaryMin', '?')}K-{job.get('salaryMax', '?')}K "
                    ctx += f"技能:{job.get('skills', '无')} 描述:{job.get('description', '无')}\n"
                content += ctx
            result = {"type": "result", "message": content, "jobs": all_jobs, "applications": all_applications, "steps_with_thinking": steps_with_thinking}
            if all_thinking:
                result["thinking"] = all_thinking
            yield result
            return

        # 有工具调用 → 先添加 assistant 消息，再执行工具
        tool_calls_msg = []
        for tc in tc_list:
            args_str = tc["arguments_str"]
            tool_calls_msg.append({
                "id": tc["id"],
                "type": "function",
                "function": {"name": tc["function_name"], "arguments": args_str}
            })

        messages.append({
            "role": "assistant",
            "content": content or None,
            "tool_calls": tool_calls_msg
        })

        # 执行工具并添加 tool 响应消息
        for tc in tc_list:
            args_str = tc["arguments_str"]
            try:
                args = json.loads(args_str)
            except json.JSONDecodeError:
                args = {}

            tool_status = get_tool_status(tc["function_name"], args)
            yield {"type": "tool_call", "function": tc["function_name"], "message": tool_status}
            steps_with_thinking.append({"text": tool_status, "thinking": round_thinking})

            result = execute_function(db, tc["function_name"], args)
            messages.append({
                "role": "tool",
                "tool_call_id": tc["id"],
                "content": result.get("text", "")
            })

            # 收集结果数据
            for job in result.get("jobs", []):
                if "applicationId" in job and job.get("applicationId"):
                    all_applications.append(job)
                    continue
                jid = job.get("id")
                if jid and jid not in seen_ids:
                    seen_ids.add(jid)
                    all_jobs.append(job)

    # 达到最大轮次 → 内部消费后按块输出
    gen = _stream_api_call(client, tools_definition, messages, capture_thinking=enable_thinking)
    content = ""
    max_thinking = ""
    try:
        while True:
            typ, text = next(gen)
            if typ == "content":
                content += text
            elif typ == "thinking":
                max_thinking += text
    except StopIteration as e:
        content, _, _ = e.value

    # 按块推送思考内容
    if max_thinking:
        all_thinking += max_thinking
        for i in range(0, len(max_thinking), 12):
            yield {"type": "thinking", "message": max_thinking[i:i + 12]}
            time.sleep(0.01)

    final_step = "正在生成回复..."
    steps_with_thinking.append({"text": final_step, "thinking": max_thinking})

    # 按小块输出模拟流式
    chunk_size = 6
    for i in range(0, len(content), chunk_size):
        yield {"type": "content", "message": content[i:i + chunk_size]}
        time.sleep(0.02)

    if all_jobs:
        ctx = "\n\n===== 以下为已搜索到的职位完整信息（后续对话中可直接参考）=====\n"
        for job in all_jobs:
            ctx += f"职位ID:{job['id']} 名称:{job['title']} 公司:{job.get('companyName', '未知')} "
            ctx += f"地点:{job.get('location', '未知')} 薪资:{job.get('salaryMin', '?')}K-{job.get('salaryMax', '?')}K "
            ctx += f"技能:{job.get('skills', '无')} 描述:{job.get('description', '无')}\n"
        content += ctx
    result = {"type": "result", "message": content, "jobs": all_jobs, "applications": all_applications, "steps_with_thinking": steps_with_thinking}
    if all_thinking:
        result["thinking"] = all_thinking
    yield result


def get_tool_status(func_name: str, arguments: dict) -> str:
    """获取工具调用的状态描述"""
    if func_name == "search_jobs":
        keyword = arguments.get("keyword", "")
        location = arguments.get("location", "")
        if keyword and location:
            return f"正在搜索「{keyword}」在「{location}」的职位..."
        elif keyword:
            return f"正在搜索「{keyword}」相关职位..."
        else:
            return "正在查询职位列表..."
    elif func_name == "apply_job":
        return "正在投递职位..."
    elif func_name == "create_job":
        title = arguments.get("title", "")
        return f"正在发布职位「{title}」..."
    elif func_name == "list_applications":
        return "正在查询应聘记录..."
    elif func_name == "review_application":
        action = arguments.get("action", "")
        if action in ["interview", "approve"]:
            return "正在发送面试邀请..."
        elif action == "reject":
            return "正在处理拒绝..."
        elif action == "hire":
            return "正在确认录用..."
        return "正在审核申请..."
    elif func_name == "get_current_time":
        return "正在获取当前时间..."
    elif func_name == "get_company_info":
        return "正在查询企业信息..."
    elif func_name == "web_search":
        query = arguments.get("query", "")
        return f"正在联网搜索「{query}」..."
    else:
        return f"正在调用 {func_name}..."
