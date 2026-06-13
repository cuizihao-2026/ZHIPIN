import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import config from '@/config'

export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

const request = axios.create({
  baseURL: config.apiBaseUrl,
  timeout: config.timeout,
  withCredentials: true
})

request.interceptors.request.use(
  reqConfig => {
    return reqConfig
  },
  error => {
    return Promise.reject(error)
  }
)

request.interceptors.response.use(
  response => {
    const res = response.data as ApiResult<any>
    if (res.code === 200 || res.code === 0) {
      return res as any
    } else {
      return Promise.reject(new Error(res.message || '请求失败'))
    }
  },
  error => {
    if (error.response) {
      const status = error.response.status
      if (status === 401) {
        ElMessage.warning('登录已过期，请重新登录')
        localStorage.removeItem('zhipin_user')
        localStorage.removeItem('userInfo')
        router.push('/login')
        return Promise.reject(error)
      }
      if (status === 403) {
        ElMessage.error('无权访问')
        return Promise.reject(error)
      }
    }
    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

function apiPost<T = any>(url: string, data?: any): Promise<ApiResult<T>> {
  return request.post(url, data) as unknown as Promise<ApiResult<T>>
}

function apiGet<T = any>(url: string, params?: any): Promise<ApiResult<T>> {
  return request.get(url, { params }) as unknown as Promise<ApiResult<T>>
}

function apiPut<T = any>(url: string, data?: any): Promise<ApiResult<T>> {
  return request.put(url, data) as unknown as Promise<ApiResult<T>>
}

function apiDelete<T = any>(url: string): Promise<ApiResult<T>> {
  return request.delete(url) as unknown as Promise<ApiResult<T>>
}

export { request, apiPost, apiGet, apiPut, apiDelete }

export default request
