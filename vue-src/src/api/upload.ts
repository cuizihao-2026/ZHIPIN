import { apiPost, type ApiResult } from '@/utils/request'
import config from '@/config'

export interface UploadResponseData {
  url: string
  filename: string
  originalFilename: string
}

export type { ApiResult }

export const uploadImage = (file: File): Promise<ApiResult<UploadResponseData>> => {
  const formData = new FormData()
  formData.append('file', file)

  return apiPost<UploadResponseData>('/api/upload/image', formData)
}

export const uploadResume = (file: File): Promise<ApiResult<UploadResponseData>> => {
  const formData = new FormData()
  formData.append('file', file)

  return apiPost<UploadResponseData>('/api/upload/resume', formData)
}

export const getFullUrl = (url: string): string => {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  return config.apiBaseUrl + url
}

export default {
  uploadImage,
  getFullUrl
}
