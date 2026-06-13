import { apiPost, apiPut, type ApiResult } from '@/utils/request'

export type { ApiResult }

export interface LoginRequest {
  phone: string
  password: string
  role: string
}

export interface RegisterRequest {
  phone: string
  password: string
  role: string
  smsCode: string
  companyName?: string
  creditCode?: string
}

export interface UserInfo {
  id: number
  phone: string
  email?: string
  avatar?: string
  role: string

  // 求职者字段
  nickname?: string
  gender?: string
  city?: string
  bio?: string

  // 企业字段
  companyName?: string
  creditCode?: string
  industry?: string
  scale?: string
  companyCity?: string
  address?: string
  description?: string
  contactName?: string
  contactPosition?: string
  website?: string
  logo?: string
}

export interface LoginResponse {
  token: string
  userInfo: UserInfo
}

export interface UpdateProfileRequest {
  id: number
  role?: string
  phone?: string
  email?: string
  avatar?: string

  // 求职者字段
  nickname?: string
  gender?: string
  city?: string
  bio?: string

  // 企业字段
  companyName?: string
  creditCode?: string
  industry?: string
  scale?: string
  companyCity?: string
  address?: string
  description?: string
  contactName?: string
  contactPosition?: string
  website?: string
  logo?: string
}

export interface ChangePasswordRequest {
  id: number
  role?: string
  oldPassword: string
  newPassword: string
}

export interface ResetPasswordRequest {
  phone: string
  smsCode: string
  newPassword: string
  role: string
}

export const register = (data: RegisterRequest): Promise<ApiResult<void>> => {
  return apiPost<void>('/api/auth/register', data)
}

export const login = (data: LoginRequest): Promise<ApiResult<LoginResponse>> => {
  return apiPost<LoginResponse>('/api/auth/login', data)
}

export const updateProfile = (data: UpdateProfileRequest): Promise<ApiResult<UserInfo>> => {
  return apiPut<UserInfo>('/api/auth/profile', data)
}

export const changePassword = (data: ChangePasswordRequest): Promise<ApiResult<void>> => {
  return apiPut<void>('/api/auth/password', data)
}

export const resetPassword = (data: ResetPasswordRequest): Promise<ApiResult<void>> => {
  return apiPost<void>('/api/auth/reset-password', data)
}

export const logout = (): Promise<ApiResult<void>> => {
  return apiPost<void>('/api/auth/logout')
}
