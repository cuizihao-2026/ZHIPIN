import { apiPost, apiGet, apiPut, apiDelete, type ApiResult } from '@/utils/request'

export type { ApiResult }

export interface Job {
  id: number
  employerId: number
  title: string
  description: string
  skills?: string
  experience?: string
  education?: string
  salaryMin?: number
  salaryMax?: number
  location?: string
  status: number
  createdAt?: string
  updatedAt?: string
  companyName?: string
  companyScale?: string
}

/**
 * 发布职位
 */
export const publishJob = (data: {
  employerId: number
  title: string
  description: string
  skills?: string
  experience?: string
  education?: string
  salaryMin?: number
  salaryMax?: number
  location?: string
}): Promise<ApiResult<Job>> => {
  return apiPost<Job>('/api/job/publish', data)
}

/**
 * 保存草稿
 */
export const saveJobDraft = (data: {
  employerId: number
  title: string
  description: string
  skills?: string
  experience?: string
  education?: string
  salaryMin?: number
  salaryMax?: number
  location?: string
}): Promise<ApiResult<Job>> => {
  return apiPost<Job>('/api/job/draft', data)
}

/**
 * 获取企业发布的职位列表
 */
export const getJobList = (employerId: number): Promise<ApiResult<Job[]>> => {
  return apiGet<Job[]>(`/api/job/list/${employerId}`)
}

/**
 * 获取单个职位详情
 */
export const getJobDetail = (id: number): Promise<ApiResult<Job>> => {
  return apiGet<Job>(`/api/job/${id}`)
}

/**
 * 更新职位
 */
export const updateJob = (id: number, data: Partial<Job>): Promise<ApiResult<void>> => {
  return apiPut<void>(`/api/job/${id}`, data)
}

/**
 * 下架职位
 */
export const takeDownJob = (id: number): Promise<ApiResult<void>> => {
  return apiPut<void>(`/api/job/${id}/take-down`)
}

/**
 * 上架职位
 */
export const publishExistingJob = (id: number): Promise<ApiResult<void>> => {
  return apiPut<void>(`/api/job/${id}/publish`)
}

/**
 * 删除职位
 */
export const deleteJob = (id: number): Promise<ApiResult<void>> => {
  return apiDelete<void>(`/api/job/${id}`)
}

/**
 * 获取所有公开招聘中职位
 */
export const getAllJobs = (): Promise<ApiResult<Job[]>> => {
  return apiGet<Job[]>('/api/job/list')
}

/**
 * 搜索职位
 */
export const searchJobs = (params: {
  keyword?: string
  location?: string
  experience?: string
  minSalary?: number
  maxSalary?: number
  pageNum?: number
  pageSize?: number
}): Promise<ApiResult<Job[]>> => {
  const query = new URLSearchParams()
  if (params.keyword) query.append('keyword', params.keyword)
  if (params.location) query.append('location', params.location)
  if (params.experience) query.append('experience', params.experience)
  if (params.minSalary !== undefined && params.minSalary !== null) query.append('minSalary', String(params.minSalary))
  if (params.maxSalary !== undefined && params.maxSalary !== null) query.append('maxSalary', String(params.maxSalary))
  if (params.pageNum) query.append('pageNum', String(params.pageNum))
  if (params.pageSize) query.append('pageSize', String(params.pageSize))
  const qs = query.toString()
  return apiGet<Job[]>(`/api/job/search${qs ? '?' + qs : ''}`)
}

/**
 * 带匹配度的职位（从推荐接口返回）
 */
export interface JobWithMatch {
  id: number
  employerId: number
  title: string
  description: string
  skills?: string
  experience?: string
  education?: string
  salaryMin?: number
  salaryMax?: number
  location?: string
  status: number
  createdAt?: string
  updatedAt?: string
  companyName?: string
  companyScale?: string
  matchScore: number
}

/**
 * 根据求职者简历推荐职位
 */
export const recommendJobs = (
  jobseekerId: number,
  limit = 10
): Promise<ApiResult<JobWithMatch[]>> => {
  return apiGet<JobWithMatch[]>('/api/job/recommend', { jobseekerId, limit })
}

/**
 * 获取单个职位与求职者简历的匹配度
 */
export const getJobMatchScore = (
  jobId: number,
  jobseekerId: number
): Promise<ApiResult<{ jobId: number; matchScore: number }>> => {
  return apiGet<{ jobId: number; matchScore: number }>(`/api/job/${jobId}/match-score`, { jobseekerId })
}

/**
 * 获取企业每个职位的投递数量
 */
export const getApplicationCountByJob = (
  employerId: number
): Promise<ApiResult<Record<number, number>>> => {
  return apiGet<Record<number, number>>(`/api/job/application-count/${employerId}`)
}
