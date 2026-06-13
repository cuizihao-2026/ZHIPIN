import { apiPost, apiGet, type ApiResult } from '@/utils/request'

export interface GenerateJobDescriptionParams {
  title: string
  skills?: string
  experience?: string
  education?: string
  salaryRange?: string
  location?: string
}

export const generateJobDescription = (
  params: GenerateJobDescriptionParams
): Promise<ApiResult<{ description: string }>> => {
  return apiPost<{ description: string }>('/api/ai/generate-job-description', params)
}

export interface AnalyzeResumeParams {
  content: string
  skills?: string
}

export const analyzeResume = (
  params: AnalyzeResumeParams
): Promise<ApiResult<{ analysis: string }>> => {
  return apiPost<{ analysis: string }>('/api/ai/analyze-resume', params)
}

export interface ChatJob {
  id: number
  title: string
  companyName?: string
  salaryMin?: number
  salaryMax?: number
  location?: string
  experience?: string
  skills?: string
}

export interface ChatRecommendResponse {
  message: string
  jobs: ChatJob[]
}

export interface ChatHistoryItem {
  role: 'user' | 'assistant'
  content: string
}

export const chatRecommend = (
  message: string,
  jobseekerId: number,
  history?: ChatHistoryItem[]
): Promise<ApiResult<ChatRecommendResponse>> => {
  return apiPost<ChatRecommendResponse>('/api/ai/chat-recommend', { message, jobseekerId, history })
}

export interface OptimizeProfileResponse {
  name: string
  email: string
  phone: string
  experience: string
  optimizedSummary: string
  optimizedSkills: string
  changes: string
  raw?: string
  error?: string
}

export const optimizeProfile = (
  content: string,
  summary?: string,
  skills?: string
): Promise<ApiResult<OptimizeProfileResponse>> => {
  return apiPost<OptimizeProfileResponse>('/api/ai/optimize-profile', { content, summary, skills })
}

export interface CleanResumeResponse {
  cleaned: string
}

/**
 * AI 清理简历原文（去除解析噪声，不修改实质内容）
 */
export const cleanResume = (content: string): Promise<ApiResult<CleanResumeResponse>> => {
  return apiPost<CleanResumeResponse>('/api/ai/clean-resume', { content })
}

// ========== Python Agent 服务接口 ==========

export interface AgentChatResponse {
  message: string
  jobs: ChatJob[]
  applications?: any[]
  steps?: string[]
}

/**
 * 使用 Python Agent 服务的企业对话
 */
export const agentEmployerChat = (
  message: string,
  employerId: number,
  history?: ChatHistoryItem[],
  enableWebSearch: boolean = true,
  enableThinking: boolean = false
): Promise<ApiResult<AgentChatResponse>> => {
  return apiPost<AgentChatResponse>('/api/ai/agent/employer-chat', { message, employerId, history, enableWebSearch, enableThinking })
}

/**
 * 使用 Python Agent 服务的求职者对话
 */
export const agentChatRecommend = (
  message: string,
  jobseekerId: number,
  history?: ChatHistoryItem[],
  enableWebSearch: boolean = true,
  enableThinking: boolean = false
): Promise<ApiResult<AgentChatResponse>> => {
  return apiPost<AgentChatResponse>('/api/ai/agent/chat-recommend', { message, jobseekerId, history, enableWebSearch, enableThinking })
}

/**
 * 检查 Python Agent 服务状态
 */
export const checkAgentHealth = (): Promise<ApiResult<{ healthy: boolean; url: string }>> => {
  return apiGet<{ healthy: boolean; url: string }>('/api/ai/agent/health')
}

// ========== SSE 流式接口 ==========

export interface ChatStep {
  text: string
  thinking: string
}

export interface SSEEvent {
  type: 'status' | 'tool_call' | 'content' | 'thinking' | 'result'
  message: string
  function?: string
  jobs?: ChatJob[]
  applications?: any[]
  thinking?: string
  steps_with_thinking?: ChatStep[]
}

/**
 * SSE 流式对话 - 企业用户
 * 直接连接 Python Agent，使用回调方式
 */
export const agentEmployerChatStream = (
  message: string,
  employerId: number,
  history: ChatHistoryItem[] | undefined,
  enableWebSearch: boolean,
  enableThinking: boolean,
  onEvent: (event: SSEEvent) => void,
  onError: (error: any) => void,
  onComplete: () => void
): AbortController => {
  const controller = new AbortController()
  const agentUrl = ''  // 生产环境通过 nginx 代理，开发环境改为 'http://localhost:5000'

  fetch(`${agentUrl}/api/agent/chat-stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ message, employer_id: employerId, history, enable_web_search: enableWebSearch, enable_thinking: enableThinking }),
    signal: controller.signal
  }).then(async (response) => {
    if (!response.ok) {
      onError(new Error(`HTTP error! status: ${response.status}`))
      return
    }

    const reader = response.body?.getReader()
    if (!reader) {
      onError(new Error('No reader available'))
      return
    }

    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (line.startsWith('data:')) {
          try {
            const data = JSON.parse(line.substring(5).trim()) as SSEEvent
            onEvent(data)
          } catch (e) {
            console.warn('Failed to parse SSE data:', line)
          }
        }
      }
    }

    onComplete()
  }).catch((err) => {
    if (err.name !== 'AbortError') {
      onError(err)
    }
  })

  return controller
}

/**
 * SSE 流式对话 - 求职者
 * 直接连接 Python Agent，使用回调方式
 */
export const agentChatRecommendStream = (
  message: string,
  jobseekerId: number,
  history: ChatHistoryItem[] | undefined,
  enableWebSearch: boolean,
  enableThinking: boolean,
  onEvent: (event: SSEEvent) => void,
  onError: (error: any) => void,
  onComplete: () => void
): AbortController => {
  const controller = new AbortController()
  const agentUrl = ''  // 生产环境通过 nginx 代理，开发环境改为 'http://localhost:5000'

  fetch(`${agentUrl}/api/agent/chat-stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ message, jobseeker_id: jobseekerId, history, enable_web_search: enableWebSearch, enable_thinking: enableThinking }),
    signal: controller.signal
  }).then(async (response) => {
    if (!response.ok) {
      onError(new Error(`HTTP error! status: ${response.status}`))
      return
    }

    const reader = response.body?.getReader()
    if (!reader) {
      onError(new Error('No reader available'))
      return
    }

    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      for (const line of lines) {
        if (line.startsWith('data:')) {
          try {
            const data = JSON.parse(line.substring(5).trim()) as SSEEvent
            onEvent(data)
          } catch (e) {
            console.warn('Failed to parse SSE data:', line)
          }
        }
      }
    }

    onComplete()
  }).catch((err) => {
    if (err.name !== 'AbortError') {
      onError(err)
    }
  })

  return controller
}
