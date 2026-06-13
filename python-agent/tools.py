from typing import Any
from sqlalchemy.orm import Session
from models import Job, JobApplication, Resume, Employer
from datetime import datetime


def search_jobs(db: Session, keyword: str = None, location: str = None,
                experience: str = None, education: str = None,
                min_salary: float = None, limit: int = 10) -> dict[str, Any]:
    """搜索职位"""
    query = db.query(Job).filter(Job.status == 1, Job.deleted == 0)

    if keyword:
        query = query.filter(
            (Job.title.contains(keyword)) |
            (Job.skills.contains(keyword)) |
            (Job.description.contains(keyword))
        )
    if location:
        query = query.filter(Job.location.contains(location))
    if experience:
        query = query.filter(Job.experience.contains(experience))
    if education:
        query = query.filter(Job.education.contains(education))
    if min_salary:
        query = query.filter(Job.salary_min >= min_salary)

    jobs = query.limit(limit).all()

    result_text = f"共找到 {len(jobs)} 个职位：\n\n"
    jobs_list = []

    for i, job in enumerate(jobs):
        # 通过 employer_id 查询公司名称
        employer = db.query(Employer).filter(Employer.id == job.employer_id).first()
        company_name = employer.company_name if employer else '未知'

        result_text += f"[{i+1}] {job.title} | {company_name} | "
        result_text += f"{job.location or '未知'} | "
        result_text += f"{job.salary_min or '?'}K-{job.salary_max or '?'}K\n"
        result_text += f"   技能: {job.skills or '无'}\n"
        result_text += f"   经验: {job.experience or '无'}\n"
        result_text += f"   描述: {(job.description or '暂无')[:200]}\n\n"

        jobs_list.append({
            "id": job.id,
            "title": job.title,
            "companyName": company_name,
            "location": job.location,
            "salaryMin": job.salary_min,
            "salaryMax": job.salary_max,
            "skills": job.skills,
            "experience": job.experience,
            "description": job.description
        })

    return {"text": result_text, "jobs": jobs_list}


def apply_job(db: Session, job_id: int, jobseeker_id: int, resume_id: int = None) -> dict[str, Any]:
    """投递职位"""
    existing = db.query(JobApplication).filter(
        JobApplication.jobseeker_id == jobseeker_id,
        JobApplication.job_id == job_id,
        JobApplication.deleted == 0
    ).first()

    if existing:
        return {"text": "您已投递过该职位", "applied": False, "jobs": []}

    job = db.query(Job).filter(Job.id == job_id, Job.deleted == 0).first()
    if not job:
        return {"text": "职位不存在", "applied": False, "jobs": []}
    if job.status != 1:
        return {"text": "该职位已下架，无法投递", "applied": False, "jobs": []}

    application = JobApplication(
        jobseeker_id=jobseeker_id,
        job_id=job_id,
        employer_id=job.employer_id,
        resume_id=resume_id,
        status=1,
        deleted=0,
        created_at=datetime.now(),
        updated_at=datetime.now()
    )
    db.add(application)
    db.commit()

    # 查询公司名称
    employer = db.query(Employer).filter(Employer.id == job.employer_id).first()
    company_name = employer.company_name if employer else '未知'

    msg = f"已成功投递职位：「{job.title}」"
    msg += f" - {company_name}"
    msg += f"\n\n职位详情：\n"
    msg += f"职位名称：{job.title}\n"
    msg += f"公司名称：{company_name}\n"
    msg += f"薪资范围：{job.salary_min or '?'}K-{job.salary_max or '?'}K/月\n"
    msg += f"工作地点：{job.location or '未知'}\n"
    msg += f"技能要求：{job.skills or '无'}\n"
    msg += f"职位描述：{(job.description or '暂无')[:500]}"

    return {"text": msg, "applied": True, "jobTitle": job.title, "companyName": company_name, "jobs": []}


def get_current_user(db: Session, user_id: int) -> dict[str, Any]:
    """获取当前用户信息"""
    resumes = db.query(Resume).filter(Resume.user_id == user_id).all()

    sb = "当前用户信息：\n"
    sb += f"- 用户ID: {user_id}\n"

    if resumes:
        r = resumes[0]
        sb += f"- 姓名: {r.name or '未设置'}\n"
        sb += f"- 邮箱: {r.email or '未设置'}\n"
        sb += f"- 电话: {r.phone or '未设置'}\n"
        sb += f"- 工作年限: {r.experience or '未设置'}\n"
        sb += f"- 个人简介: {r.summary or '未设置'}\n"
        sb += f"- 技能: {r.skills or '未设置'}\n"
        sb += f"- 简历ID: {r.id}\n"
        if r.content:
            sb += f"- 简历原文：{r.content[:1000]}\n"
    else:
        sb += "提示：该用户尚未上传简历\n"

    return {"text": sb, "jobs": []}


def query_help_guide(role: str = None, topic: str = None) -> dict[str, Any]:
    """查询网站使用手册，帮助用户了解如何使用智聘平台"""
    guide = """
# 智聘平台使用手册

## 通用功能

### 注册与登录
- 访问网站后点击「注册」，选择身份（求职者/企业），填写手机号/邮箱和密码即可完成注册
- 已注册用户直接登录即可，支持记住密码

### 个人中心
- 点击右上角头像进入「个人设置」，可修改昵称、头像、联系方式等个人信息
- 企业用户可补充公司名称、行业、规模、地址等信息

### AI 智能助手
- 求职者：在「AI 求职顾问」页面，可以描述你的求职意向，AI 会帮你搜索匹配的职位并推荐
- 企业：在「AI 寻才助手」页面，可以发布职位、查看应聘申请、筛选候选人、修改职位等
- 对话框中的「联网搜索」开关可让 AI 搜索最新行业资讯

---

## 求职者功能

### 简历管理
- 进入「我的简历」页面，可以创建/编辑个人简历
- 填写姓名、技能、工作经验、教育背景、个人简介等信息
- 建议尽可能完整填写简历，有助于系统精准推荐职位

### 职位推荐
- 「推荐职位」页面会根据你的简历技能自动匹配推荐合适的职位，显示匹配度评分
- 推荐结果按匹配度从高到低排列

### 职位搜索
- 在「职位搜索」页面可按关键词、地点、薪资等条件筛选职位
- 点击职位卡片可查看详细信息（公司、技能要求、职位描述等）
- 在职位详情页点击「立即申请」即可投递简历

### 申请记录
- 在「我的申请」页面可查看所有投递记录和状态
- 状态包括：待查看→已查看→面试邀请→录用/不合适

---

## 企业功能

### 发布职位
- 在「发布职位」页面填写职位名称、描述、技能要求、经验、学历、地点、薪资等信息
- 发布后职位状态为「在招」，求職者即可搜索到
- 支持先存草稿，稍后再编辑发布

### 职位管理
- 在「职位管理」页面可查看本企业所有职位
- 支持编辑修改职位信息、下架职位、重新上架
- 也可以直接对 AI 助手说「帮我修改 XX 职位的薪资到 20K」

### 应聘管理
- 在「应聘管理」页面查看所有求职者的投递申请
- 可查看求职者简历详情，筛选合适的候选人
- 支持标记已查看、邀请面试（填面试时间+备注）、拒绝、录用等操作

---

## 常见问题

**Q: 忘记密码怎么办？**
A: 登录页点击「忘记密码」，通过手机号或邮箱重置密码。

**Q: 如何提高求职成功率？**
A: 完善简历信息，明确求职意向，多使用 AI 求职顾问获得精准推荐。

**Q: 如何提高招聘效率？**
A: 职位描述尽量详细清晰，善用 AI 寻才助手自动筛选候选人并发送面试邀请。
"""
    # 按角色过滤：只返回相关部分
    if role == "seeker":
        # 只保留求职者相关内容
        lines = []
        in_seeker_section = False
        in_employer_section = False
        in_q_employer = False
        for line in guide.split('\n'):
            if '## 求职者功能' in line:
                in_seeker_section = True
                in_employer_section = False
                in_q_employer = False
            elif '## 企业功能' in line:
                in_seeker_section = False
                in_employer_section = True
                in_q_employer = False
            elif '## 常见问题' in line:
                in_seeker_section = False
                in_employer_section = False
                in_q_employer = False
                lines.append(line)
            elif in_employer_section:
                continue
            elif '**Q: 如何提高招聘效率' in line:
                in_q_employer = True
                continue
            elif in_q_employer:
                if line.startswith('**Q:') or line.startswith('---'):
                    in_q_employer = False
                else:
                    continue
            lines.append(line)
        guide = '\n'.join(lines)
    elif role == "employer":
        # 只保留企业相关内容
        lines = []
        in_employer_section = False
        in_seeker_section = False
        in_q_seeker = False
        for line in guide.split('\n'):
            if '## 企业功能' in line:
                in_employer_section = True
                in_seeker_section = False
                in_q_seeker = False
            elif '## 求职者功能' in line:
                in_employer_section = False
                in_seeker_section = True
                in_q_seeker = False
            elif '## 常见问题' in line:
                in_employer_section = False
                in_seeker_section = False
                in_q_seeker = False
                lines.append(line)
            elif in_seeker_section:
                continue
            elif '**Q: 如何提高求职成功率' in line:
                in_q_seeker = True
                continue
            elif in_q_seeker:
                if line.startswith('**Q:') or line.startswith('---'):
                    in_q_seeker = False
                else:
                    continue
            lines.append(line)
        guide = '\n'.join(lines)

    # 按主题筛选
    if topic:
        guide_lower = guide.lower()
        topic_lower = topic.lower()
        # 尝试找到相关章节
        import re
        sections = re.split(r'(?=^## )', guide, flags=re.MULTILINE)
        matched = []
        for s in sections:
            if topic_lower in s.lower():
                matched.append(s.strip())
        if matched:
            guide = '\n\n'.join(matched)
            return {"text": f"关于「{topic}」的使用说明：\n\n{guide}", "jobs": []}

    return {"text": guide.strip(), "jobs": []}


def list_employer_jobs(db: Session, employer_id: int, status: int = None, keyword: str = None) -> dict[str, Any]:
    """查询本企业发布的职位列表"""
    query = db.query(Job).filter(
        Job.employer_id == employer_id,
        Job.deleted == 0
    )
    if status is not None:
        query = query.filter(Job.status == status)
    if keyword:
        query = query.filter(Job.title.contains(keyword))

    jobs = query.order_by(Job.updated_at.desc()).all()

    if not jobs:
        return {"text": "您尚未发布任何职位。", "jobs": []}

    status_labels = {1: "在招", 2: "草稿", 3: "已下架"}

    result_text = f"共找到 {len(jobs)} 个职位：\n\n"
    for i, j in enumerate(jobs):
        result_text += f"[{i+1}] 职位ID:{j.id} | 名称:{j.title} | "
        result_text += f"状态:{status_labels.get(j.status, '未知')} | "
        result_text += f"薪资:{j.salary_min or '?'}K-{j.salary_max or '?'}K | "
        result_text += f"地点:{j.location or '未填写'}\n"
        if j.skills:
            result_text += f"    技能要求：{j.skills}\n"
        if j.description and len(j.description) < 500:
            result_text += f"    描述：{j.description}\n"
        result_text += "\n"

    return {"text": result_text, "jobs": []}


def update_job(db: Session, employer_id: int, job_id: int, title: str = None,
               description: str = None, skills: str = None, experience: str = None,
               education: str = None, location: str = None, salary_min: int = None,
               salary_max: int = None, status: int = None) -> dict[str, Any]:
    """修改本企业已有的职位"""
    job = db.query(Job).filter(Job.id == job_id, Job.deleted == 0).first()
    if not job:
        return {"text": f"职位ID {job_id} 不存在或已被删除", "jobs": []}
    if job.employer_id != employer_id:
        return {"text": "您无权修改其他企业的职位", "jobs": []}

    if title is not None and title.strip():
        job.title = title.strip()
    if description is not None:
        job.description = description.strip()
    if skills is not None:
        job.skills = skills.strip()
    if experience is not None:
        job.experience = experience.strip()
    if education is not None:
        job.education = education.strip()
    if location is not None:
        job.location = location.strip()
    if salary_min is not None:
        job.salary_min = salary_min
    if salary_max is not None:
        job.salary_max = salary_max
    if status is not None:
        job.status = status

    job.updated_at = datetime.now()
    db.commit()
    db.refresh(job)

    status_labels = {1: "在招", 2: "草稿", 3: "已下架"}
    result_text = f"职位修改成功！\n"
    result_text += f"职位ID:{job.id} | 名称:{job.title} | "
    result_text += f"状态:{status_labels.get(job.status, '未知')} | "
    result_text += f"薪资:{job.salary_min or '?'}K-{job.salary_max or '?'}K | "
    result_text += f"地点:{job.location or '未填写'}"
    if job.skills:
        result_text += f"\n技能：{job.skills}"

    return {"text": result_text, "jobs": []}


def create_job(db: Session, employer_id: int, title: str, description: str = None,
               skills: str = None, experience: str = None, education: str = None,
               location: str = None, salary_min: int = None, salary_max: int = None) -> dict[str, Any]:
    """创建职位"""
    if not title or not title.strip():
        return {"text": "职位名称不能为空", "jobs": []}

    existing = db.query(Job).filter(
        Job.employer_id == employer_id,
        Job.title == title.strip(),
        Job.status == 1
    ).first()

    if existing:
        return {"text": f"您已发布过同名职位「{title}」，请勿重复发布", "jobs": []}

    job = Job(
        employer_id=employer_id,
        title=title.strip(),
        description=(description or "").strip(),
        skills=(skills or "").strip(),
        experience=(experience or "").strip(),
        education=(education or "").strip(),
        location=(location or "").strip(),
        salary_min=salary_min,
        salary_max=salary_max,
        status=1,
        deleted=0,
        created_at=datetime.now(),
        updated_at=datetime.now()
    )
    db.add(job)
    db.commit()
    db.refresh(job)

    return {"text": f"职位发布成功！职位ID: {job.id}，职位名称：{job.title}", "jobs": []}


def list_applications(db: Session, employer_id: int, job_id: int = None,
                      status: int = None, application_id: int = None) -> dict[str, Any]:
    """查询应聘记录"""
    if application_id:
        apps = [db.query(JobApplication).filter(JobApplication.id == application_id).first()]
        apps = [a for a in apps if a]
    elif job_id:
        apps = db.query(JobApplication).filter(
            JobApplication.job_id == job_id,
            JobApplication.deleted == 0
        ).all()
    else:
        apps = db.query(JobApplication).filter(
            JobApplication.employer_id == employer_id,
            JobApplication.deleted == 0
        ).all()

    status_labels = {1: "待查看", 2: "已查看", 3: "面试邀请", 4: "不合适", 5: "已录用", 6: "已取消"}

    result_text = ""
    app_list = []

    if not apps:
        result_text = "暂无应聘记录。"
    else:
        filtered_apps = []
        for a in apps:
            if status and a.status != status:
                continue
            filtered_apps.append(a)

        result_text = f"共找到 {len(filtered_apps)} 条应聘记录：\n\n"
        for i, a in enumerate(filtered_apps):
            # 查询职位信息
            job = db.query(Job).filter(Job.id == a.job_id).first()
            job_title = job.title if job else '未知'

            # 查询求职者信息
            resume = db.query(Resume).filter(Resume.user_id == a.jobseeker_id).first()
            jobseeker_name = resume.name if resume else '未知'
            resume_skills = resume.skills if resume else None
            resume_experience = resume.experience if resume else None
            resume_content = resume.content if resume else None

            result_text += f"[{i+1}] 申请ID:{a.id} | 职位:{job_title} | "
            result_text += f"求职者:{jobseeker_name} | "
            result_text += f"状态:{status_labels.get(a.status, '未知')}"
            if resume_skills:
                result_text += f" | 技能:{resume_skills}"
            if resume_experience:
                result_text += f" | 经验:{resume_experience}"
            if resume_content:
                result_text += f"\n   简历内容：{resume_content[:10000]}"
            result_text += "\n"

            app_list.append({
                "id": a.id,
                "applicationId": a.id,
                "jobseekerName": jobseeker_name,
                "jobTitle": job_title,
                "jobId": a.job_id,
                "status": a.status,
                "skills": resume_skills,
                "experience": resume_experience,
                "employerNote": a.employer_note,
                "interviewTime": str(a.interview_time) if a.interview_time else None,
                "createdAt": str(a.created_at) if a.created_at else None
            })

    return {"text": result_text, "jobs": app_list}


def review_application(db: Session, application_id: int, action: str,
                       note: str = None, interview_time: str = None) -> dict[str, Any]:
    """审核应聘申请"""
    app = db.query(JobApplication).filter(JobApplication.id == application_id).first()
    if not app:
        return {"text": "应聘记录不存在", "jobs": []}

    action_map = {
        "approve": (3, "面试邀请"),
        "interview": (3, "面试邀请"),
        "reject": (4, "不合适"),
        "hire": (5, "已录用")
    }

    if action not in action_map:
        return {"text": "无效操作，支持: interview(面试邀请), reject(拒绝), hire(录用)", "jobs": []}

    new_status, action_label = action_map[action]
    app.status = new_status
    if note:
        app.employer_note = note
    if interview_time:
        try:
            app.interview_time = datetime.fromisoformat(interview_time.replace(" ", "T"))
        except:
            pass
    app.updated_at = datetime.now()
    db.commit()

    # 查询求职者姓名
    resume = db.query(Resume).filter(Resume.user_id == app.jobseeker_id).first()
    jobseeker_name = resume.name if resume else '未知'

    msg = f"操作成功！已将求职者「{jobseeker_name}」的申请状态更新为「{action_label}」"
    if note:
        msg += f"，备注：{note}"
    if interview_time:
        msg += f"，面试时间：{interview_time}"

    return {"text": msg, "jobs": []}


def get_current_time() -> dict[str, Any]:
    """获取当前时间"""
    now = datetime.now()
    weekdays = ["", "一", "二", "三", "四", "五", "六", "日"]
    weekday = weekdays[now.isoweekday()]
    formatted = now.strftime("%Y-%m-%d %H:%M:%S")
    return {"text": f"当前时间：{formatted}（星期{weekday}）", "jobs": []}


def get_company_info(db: Session, employer_id: int) -> dict[str, Any]:
    """获取企业信息"""
    employer = db.query(Employer).filter(Employer.id == employer_id).first()
    if not employer:
        return {"text": "企业信息不存在", "jobs": []}

    def null_to_dash(s):
        return s if s else "-"

    sb = "企业信息如下：\n"
    sb += f"- 企业名称：{null_to_dash(employer.company_name)}\n"
    sb += f"- 联系人：{null_to_dash(employer.contact_name)}\n"
    sb += f"- 联系电话：{null_to_dash(employer.phone)}\n"
    sb += f"- 电子邮箱：{null_to_dash(employer.email)}\n"
    sb += f"- 公司地址：{null_to_dash(employer.address)}\n"
    sb += f"- 所属行业：{null_to_dash(employer.industry)}\n"
    sb += f"- 公司规模：{null_to_dash(employer.scale)}\n"
    sb += f"- 公司简介：{null_to_dash(employer.description)}"

    return {"text": sb, "jobs": []}


def update_resume_content(db: Session, user_id: int, content: str) -> dict[str, Any]:
    """修改简历解析原文"""
    resume = db.query(Resume).filter(Resume.user_id == user_id).first()
    if not resume:
        return {"text": "未找到简历，请先上传简历", "jobs": []}

    resume.content = content.strip()
    db.commit()
    db.refresh(resume)

    return {"text": f"简历原文已更新，共 {len(content)} 字符", "jobs": []}


def update_resume_info(db: Session, user_id: int, name: str = None, email: str = None,
                       phone: str = None, experience: str = None, summary: str = None,
                       skills: str = None) -> dict[str, Any]:
    """修改简历个人信息"""
    resume = db.query(Resume).filter(Resume.user_id == user_id).first()
    if not resume:
        return {"text": "未找到简历，请先上传简历", "jobs": []}

    updated_fields = []
    if name is not None and name.strip():
        resume.name = name.strip()
        updated_fields.append(f"姓名: {name.strip()}")
    if email is not None and email.strip():
        resume.email = email.strip()
        updated_fields.append(f"邮箱: {email.strip()}")
    if phone is not None and phone.strip():
        resume.phone = phone.strip()
        updated_fields.append(f"电话: {phone.strip()}")
    if experience is not None and experience.strip():
        resume.experience = experience.strip()
        updated_fields.append(f"工作年限: {experience.strip()}")
    if summary is not None:
        resume.summary = summary.strip()
        updated_fields.append("个人简介")
    if skills is not None:
        resume.skills = skills.strip()
        updated_fields.append(f"技能: {skills.strip()}")

    if not updated_fields:
        return {"text": "未提供任何要修改的信息", "jobs": []}

    db.commit()
    db.refresh(resume)

    msg = "简历信息已更新：\n"
    for field in updated_fields:
        msg += f"- {field}\n"

    return {"text": msg.strip(), "jobs": []}


def mock_interview(db: Session, user_id: int, job_id: int = None,
                   question_type: str = None) -> dict[str, Any]:
    """
    模拟面试工具
    - 根据职位和求职者简历生成面试问题
    - 支持不同类型：技术题、行为题、情景题
    """
    # 获取求职者简历
    resume = db.query(Resume).filter(Resume.user_id == user_id).first()
    if not resume:
        return {"text": "未找到简历，请先上传简历后再进行模拟面试", "jobs": []}

    user_skills = resume.skills or ""
    user_experience = resume.experience or ""
    user_name = resume.name or "求职者"

    # 获取职位信息
    job_info = ""
    job_title = "通用职位"
    if job_id:
        job = db.query(Job).filter(Job.id == job_id, Job.deleted == 0).first()
        if job:
            job_title = job.title
            job_info = f"""
职位信息：
- 职位名称：{job.title}
- 技能要求：{job.skills or '无'}
- 经验要求：{job.experience or '无'}
- 学历要求：{job.education or '无'}
- 职位描述：{(job.description or '无')[:500]}
"""

    # 根据问题类型生成问题
    questions = []

    if not question_type or question_type == "comprehensive":
        # 综合面试：包含多种类型
        questions = _generate_comprehensive_questions(user_skills, job_title, job_info)
    elif question_type == "technical":
        # 技术面试
        questions = _generate_technical_questions(user_skills, job_title)
    elif question_type == "behavioral":
        # 行为面试
        questions = _generate_behavioral_questions(user_experience)
    elif question_type == "situational":
        # 情景面试
        questions = _generate_situational_questions(job_title)
    else:
        questions = _generate_comprehensive_questions(user_skills, job_title, job_info)

    # 格式化输出
    msg = f"## 模拟面试 - {job_title}\n\n"
    msg += f"**求职者**：{user_name}\n"
    msg += f"**面试类型**：{_get_type_label(question_type)}\n\n"
    msg += "---\n\n"
    msg += "### 面试问题\n\n"

    for i, q in enumerate(questions, 1):
        msg += f"**问题 {i}**：{q['question']}\n"
        if q.get('hint'):
            msg += f"💡 提示：{q['hint']}\n"
        msg += "\n"

    msg += "---\n\n"
    msg += "**说明**：请依次回答以上问题，我会根据你的回答给出评分和改进建议。\n"
    msg += "你可以直接说「回答问题1：...」来开始模拟面试。"

    return {
        "text": msg,
        "jobs": [],
        "interview": {
            "jobTitle": job_title,
            "questions": questions,
            "questionType": question_type or "comprehensive"
        }
    }


def _generate_comprehensive_questions(skills: str, job_title: str, job_info: str) -> list:
    """生成综合面试问题"""
    questions = [
        {
            "question": f"请简单介绍一下你自己，以及你为什么想应聘{job_title}这个职位？",
            "type": "introduction",
            "hint": "突出你的核心优势和对职位的理解"
        },
        {
            "question": f"你在{skills.split(',')[0] if skills else '相关技术'}方面有哪些项目经验？遇到过什么技术难点？",
            "type": "technical",
            "hint": "用STAR法则描述：情境、任务、行动、结果"
        },
        {
            "question": "请描述一次你在团队中解决冲突或分歧的经历。",
            "type": "behavioral",
            "hint": "重点说明你的沟通能力和团队协作精神"
        },
        {
            "question": f"如果入职后发现{job_title}的实际工作内容与预期不符，你会如何应对？",
            "type": "situational",
            "hint": "展示你的适应能力和积极态度"
        },
        {
            "question": "你的职业规划是什么？未来3-5年希望达到什么目标？",
            "type": "career",
            "hint": "结合公司发展前景，展示你的成长意愿"
        }
    ]
    return questions


def _generate_technical_questions(skills: str, job_title: str) -> list:
    """生成技术面试问题"""
    skill_list = [s.strip() for s in skills.split(',') if s.strip()] if skills else ["相关技术"]
    primary_skill = skill_list[0] if skill_list else "相关技术"

    questions = [
        {
            "question": f"请介绍一下你对{primary_skill}的理解，以及你在项目中是如何应用的？",
            "type": "technical",
            "hint": "结合具体项目经验，展示你的技术深度"
        },
        {
            "question": f"在使用{primary_skill}开发时，你遇到过哪些性能问题？是如何优化的？",
            "type": "technical",
            "hint": "描述问题定位和解决方案"
        },
        {
            "question": "请解释一下你熟悉的设计模式，并举例说明在什么场景下使用。",
            "type": "technical",
            "hint": "选择2-3个常用设计模式"
        },
        {
            "question": "你如何保证代码质量？有哪些编码规范和最佳实践？",
            "type": "technical",
            "hint": "提到代码审查、单元测试、文档等"
        }
    ]
    return questions


def _generate_behavioral_questions(experience: str) -> list:
    """生成行为面试问题"""
    questions = [
        {
            "question": "请描述一次你在工作中遇到的最大挑战，以及你是如何克服的？",
            "type": "behavioral",
            "hint": "用STAR法则结构化回答"
        },
        {
            "question": "请举一个你主动承担额外工作或责任的例子。",
            "type": "behavioral",
            "hint": "展示你的主动性和责任心"
        },
        {
            "question": "描述一次你需要在紧迫的截止日期前完成任务的经历。",
            "type": "behavioral",
            "hint": "说明你的时间管理和压力应对能力"
        },
        {
            "question": "请分享一次你从失败或错误中学到的经验。",
            "type": "behavioral",
            "hint": "展示你的反思能力和成长心态"
        }
    ]
    return questions


def _generate_situational_questions(job_title: str) -> list:
    """生成情景面试问题"""
    questions = [
        {
            "question": f"如果你的上级给你分配了一个你不熟悉的{job_title}相关任务，你会如何处理？",
            "type": "situational",
            "hint": "展示你的学习能力和解决问题的方法"
        },
        {
            "question": "假设你发现团队成员的代码存在严重问题，但对方比较资深，你会怎么做？",
            "type": "situational",
            "hint": "考虑沟通方式和团队和谐"
        },
        {
            "question": "如果同时有多个紧急任务，你会如何安排优先级？",
            "type": "situational",
            "hint": "展示你的时间管理和决策能力"
        },
        {
            "question": "如果你对公司的某个决策有不同意见，你会如何表达？",
            "type": "situational",
            "hint": "展示你的沟通技巧和职业素养"
        }
    ]
    return questions


def _get_type_label(question_type: str) -> str:
    """获取面试类型标签"""
    labels = {
        "comprehensive": "综合面试",
        "technical": "技术面试",
        "behavioral": "行为面试",
        "situational": "情景面试"
    }
    return labels.get(question_type, "综合面试")
