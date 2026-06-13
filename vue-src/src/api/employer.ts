import { apiGet, type ApiResult } from '@/utils/request'

export interface Employer {
  id: number
  phone?: string
  email?: string
  avatar?: string
  companyName?: string
  creditCode?: string
  industry?: string
  scale?: string
  city?: string
  address?: string
  description?: string
  contactName?: string
  contactPosition?: string
  website?: string
  logo?: string
  status?: number
  createdAt?: string
  updatedAt?: string
}

export const getEmployerById = (id: number): Promise<ApiResult<Employer>> => {
  return apiGet<Employer>(`/api/employer/${id}`)
}

export interface DailyCount {
  date: string
  count: number
}

export const getApplicationTrend = (employerId: number): Promise<ApiResult<DailyCount[]>> => {
  return apiGet<DailyCount[]>(`/api/employer/${employerId}/application-trend`)
}
