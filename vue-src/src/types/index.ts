/**
 * 智能招聘职位推荐系统 - 公共类型定义
 */

/** 职位信息 */
export interface Job {
  id: number
  title: string
  company: string
  salary: string
  location: string
  experience?: string
  skills: string[]
  matchScore?: number
  postedDays?: number
  description?: string
  type?: string
  scale?: string
}

/** 求职者信息 */
export interface JobSeeker {
  id: number
  name: string
  phone: string
  email: string
  city: string
  bio: string
  skills: string[]
  experienceYears: number
}

/** 企业信息（对应 employer_profile 表） */
export interface Company {
  id: number
  name: string
  creditCode?: string
  industry?: string
  scale?: string
  city?: string
  address?: string
  description?: string
  logo?: string
}

/** 企业联系人 */
export interface CompanyContact {
  name?: string
  position?: string
  phone: string
  email?: string
  website?: string
}

/** 申请记录 */
export interface Application {
  id: number
  jobTitle: string
  company?: string
  applicant: string
  match: number
  exp?: string
  date: string
  status: 'pending' | 'viewed' | 'interview' | 'rejected'
}

/** 技能匹配项 */
export interface SkillMatch {
  name: string
  matched: boolean
}

/** 通知设置项 */
export interface NotifySetting {
  title: string
  desc: string
  checked: boolean
}

/** 用户角色 */
export type UserRole = 'jobseeker' | 'employer'

/** 登录表单 */
export interface LoginForm {
  phone: string
  password: string
  role: UserRole
}

/** 注册表单 */
export interface RegisterForm {
  phone: string
  password: string
  confirmPassword: string
  smsCode: string
  role: 'jobseeker' | 'employer'
  companyName?: string
  creditCode?: string
}
