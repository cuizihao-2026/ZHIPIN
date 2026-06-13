import { apiGet, type ApiResult } from '@/utils/request'

export type { ApiResult }

export interface SkillInfo {
  id: number
  name: string
  sortOrder: number
  status: number
}

export const getSkills = (): Promise<ApiResult<SkillInfo[]>> => {
  return apiGet<SkillInfo[]>('/api/skill/list')
}

export default {
  getSkills
}
