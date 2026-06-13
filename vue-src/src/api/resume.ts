import { apiGet, apiPost, apiPut, apiDelete, type ApiResult } from '@/utils/request'
import type { UploadResponseData } from './upload'

export type { ApiResult }

export interface ResumeRecord {
  id: number
  userId: number
  originalFilename: string
  fileUrl: string
  fileSize: number
  content?: string
  name?: string
  email?: string
  phone?: string
  experience?: string
  summary?: string
  skills?: string
  status: string
  createdAt: string
}

export interface ResumeUploadResult {
  id: number
  url: string
  filename: string
  originalFilename: string
  fileSize: number
  createdAt: string
}

/**
 * 上传简历（关联当前用户）
 */
export const uploadResume = (file: File, userId: number): Promise<ApiResult<ResumeUploadResult>> => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('userId', String(userId))
  return apiPost<ResumeUploadResult>('/api/resume/upload', formData)
}

/**
 * 获取用户的简历列表
 */
export const getResumeList = (userId: number): Promise<ApiResult<ResumeRecord[]>> => {
  return apiGet<ResumeRecord[]>('/api/resume/list', { userId })
}

/**
 * 删除简历
 */
export const deleteResumeRecord = (id: number): Promise<ApiResult<void>> => {
  return apiDelete<void>(`/api/resume/${id}`)
}

/**
 * 更新简历个人信息
 */
export const updateResumeProfile = (data: {
  id: number
  name?: string
  email?: string
  phone?: string
  experience?: string
  summary?: string
  skills?: string
}): Promise<ApiResult<void>> => {
  return apiPut<void>('/api/resume/profile', data)
}

/**
 * 更新简历原文内容
 */
export const updateResumeContent = (id: number, content: string): Promise<ApiResult<void>> => {
  return apiPut<void>('/api/resume/content', { id, content })
}
