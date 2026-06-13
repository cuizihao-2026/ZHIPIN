import { apiPost, type ApiResult } from '@/utils/request'

export interface SendSmsRequest {
  phone: string
  purpose: 'register' | 'login' | 'reset' | 'change_phone'
  /** 前端滑块验证凭证，生产环境（aliyun provider）下必传 */
  captchaVerifyParam?: string
}

export interface VerifySmsRequest {
  phone: string
  purpose: 'register' | 'login' | 'reset' | 'change_phone'
  code: string
}

/**
 * 发送短信验证码
 * 开发模式：后端直接返回验证码字符串（阿里云接入后改为只返回成功状态）
 */
export const sendSmsCode = (data: SendSmsRequest): Promise<ApiResult<string>> => {
  return apiPost<string>('/api/sms/send', data)
}

/**
 * 单独校验短信验证码（注册时一般后端自动校验）
 */
export const verifySmsCode = (data: VerifySmsRequest): Promise<ApiResult<boolean>> => {
  return apiPost<boolean>('/api/sms/verify', data)
}
