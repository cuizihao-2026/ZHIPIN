import { apiPost, apiGet, apiPut, apiDelete, type ApiResult } from '@/utils/request'

export interface ApplicationInfo {
  id: number
  jobseekerId: number
  jobId: number
  employerId: number
  resumeId?: number
  status: number
  employerNote?: string
  interviewTime?: string
  createdAt?: string
  updatedAt?: string
  jobTitle?: string
  jobLocation?: string
  jobSalaryMin?: number
  jobSalaryMax?: number
  companyName?: string
  companyScale?: string
  jobseekerName?: string
  jobseekerPhone?: string
  jobseekerAvatar?: string
  resumeOriginalFilename?: string
  resumeFileUrl?: string
  resumeContent?: string
  resumeSkills?: string
  resumeExperience?: string
}

export const STATUS_PENDING = 1
export const STATUS_VIEWED = 2
export const STATUS_INTERVIEW = 3
export const STATUS_REJECTED = 4
export const STATUS_HIRED = 5
export const STATUS_CANCELLED = 6

export const STATUS_LABELS: Record<number, string> = {
  1: '待查看',
  2: '已查看',
  3: '面试邀请',
  4: '不合适',
  5: '已录用',
  6: '已取消',
}

export const getStatusLabel = (status: number): string => STATUS_LABELS[status] || '未知'

export const getStatusType = (status: number): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<number, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    1: 'warning',
    2: 'info',
    3: 'success',
    4: 'danger',
    5: 'success',
    6: 'info',
  }
  return map[status] || 'info'
}

export interface ApplyRequest {
  jobseekerId: number
  jobId: number
  resumeId?: number
}

export function applyForJob(data: ApplyRequest): Promise<ApiResult<ApplicationInfo>> {
  return apiPost<ApplicationInfo>('/api/application/apply', data)
}

export function checkApplied(jobseekerId: number, jobId: number): Promise<ApiResult<boolean>> {
  return apiGet<boolean>(`/api/application/check/${jobseekerId}/${jobId}`)
}

export function getApplicationsByJobseeker(jobseekerId: number): Promise<ApiResult<ApplicationInfo[]>> {
  return apiGet<ApplicationInfo[]>(`/api/application/jobseeker/${jobseekerId}`)
}

export function getApplicationsByEmployer(employerId: number): Promise<ApiResult<ApplicationInfo[]>> {
  return apiGet<ApplicationInfo[]>(`/api/application/employer/${employerId}`)
}

export function getApplicationsByJob(jobId: number): Promise<ApiResult<ApplicationInfo[]>> {
  return apiGet<ApplicationInfo[]>(`/api/application/job/${jobId}`)
}

export function updateApplicationStatus(id: number, status: number): Promise<ApiResult<void>> {
  return apiPut<void>(`/api/application/${id}/status?status=${status}`)
}

export function updateApplication(id: number, data: Partial<ApplicationInfo>): Promise<ApiResult<void>> {
  return apiPut<void>(`/api/application/${id}`, data)
}

export function deleteApplication(id: number): Promise<ApiResult<void>> {
  return apiDelete<void>(`/api/application/${id}`)
}

export function getEmployerStats(employerId: number): Promise<ApiResult<Record<string, number>>> {
  return apiGet<Record<string, number>>(`/api/application/stats/employer/${employerId}`)
}

export interface EmployerContact {
  companyName: string
  contactName?: string
  phone?: string
  email?: string
  address?: string
  industry?: string
  scale?: string
}

export function getEmployerContact(applicationId: number): Promise<ApiResult<EmployerContact>> {
  return apiGet<EmployerContact>(`/api/application/${applicationId}/employer-contact`)
}

export interface CalendarInterview {
  id: number
  jobseekerId: number
  jobId: number
  employerId: number
  status: number
  interviewTime?: string
  createdAt?: string
  updatedAt?: string
  applicantName?: string
  jobTitle?: string
  phone?: string
  email?: string
}

export function getInterviewCalendar(employerId: number): Promise<ApiResult<CalendarInterview[]>> {
  return apiGet<CalendarInterview[]>(`/api/application/calendar/${employerId}`)
}
