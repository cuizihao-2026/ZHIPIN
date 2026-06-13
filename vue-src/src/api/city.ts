import { apiGet, type ApiResult } from '@/utils/request'

export type { ApiResult }

export interface CityInfo {
  id: number
  name: string
  province?: string
  sortOrder: number
  status: number
}

export const getCities = (): Promise<ApiResult<CityInfo[]>> => {
  return apiGet<CityInfo[]>('/api/city/list')
}

export default {
  getCities
}
