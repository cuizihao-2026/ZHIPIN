<template>
  <div class="ai-chat-page">
    <div class="chat-container">
      <!-- Header -->
      <div class="chat-header" v-if="messages.length > 0">
        <span class="chat-header-title">AI 求职顾问</span>
        <el-button size="small" link @click="clearChat">清空对话</el-button>
      </div>
      <!-- Messages -->
      <div class="chat-messages" ref="messagesRef">
        <!-- Welcome -->
        <div v-if="messages.length === 0" class="chat-welcome">
          <div class="welcome-icon">
            <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
          </div>
          <h3>AI 求职顾问</h3>
          <p>基于平台真实职位数据，为您智能推荐</p>
          <div class="welcome-suggestions">
            <button
              v-for="s in suggestions"
              :key="s"
              class="suggestion-btn"
              @click="sendMessage(s)"
            >
              {{ s }}
            </button>
          </div>
        </div>

        <!-- Message Bubbles -->
        <div
          v-for="(msg, idx) in messages"
          :key="idx"
          class="chat-msg"
          :class="msg.role === 'user' ? 'chat-msg--user' : 'chat-msg--ai'"
        >
          <div v-if="msg.role === 'ai'" class="chat-avatar">AI</div>
          <div v-if="msg.role === 'user'" class="chat-avatar chat-avatar--user">
            <img v-if="userAvatar" :src="userAvatar" :alt="userNickname" class="chat-avatar-img" />
            <span v-else>{{ userNickname[0] }}</span>
          </div>
          <div class="chat-bubble" v-if="msg.role === 'user'">
            <div class="chat-text" v-html="renderMarkdown(msg.text)"></div>
          </div>
          <div class="chat-bubble" v-else>
            <!-- 流式中：实时展示当前步骤 + 思考内容 -->
            <div v-if="isAiStreaming && idx === messages.length - 1" class="chat-thinking-live">
              <div v-if="currentStep" class="chat-thinking-live-title">{{ currentStep }}</div>
              <div v-if="msg.steps && msg.steps.length > 0 && msg.steps[msg.steps.length - 1].thinking" class="chat-thinking-live-text">
                {{ msg.steps[msg.steps.length - 1].thinking }}
              </div>
              <div v-else-if="!currentStep && msg.thinking" class="chat-thinking-live-text">
                {{ msg.thinking }}
              </div>
            </div>
            <!-- 完成后的折叠面板：每个步骤附带其对应的思考 -->
            <div v-if="!isAiStreaming && msg.steps && msg.steps.length > 0" class="chat-steps-panel">
              <div class="chat-steps-header" @click="toggleCollapse('comb-' + idx)">
                <span class="chat-steps-title">查看 AI 工作流程 ({{ msg.steps.length }} 步)</span>
                <span class="chat-steps-arrow" :class="{ expanded: expandedPanels['comb-' + idx] }">▸</span>
              </div>
              <div v-show="expandedPanels['comb-' + idx]" class="chat-steps-list">
                <div
                  v-for="(step, si) in msg.steps"
                  :key="si"
                  class="chat-combined-section"
                >
                  <div class="chat-combined-label">{{ step.text }}</div>
                  <div v-if="step.thinking" class="chat-step-thinking" style="word-break:break-all;max-height:300px;overflow-y:auto;display:block">{{ step.thinking }}</div>
                </div>
              </div>
            </div>
            <!-- 分段渲染：每段文本后跟对应的职位卡片 -->
            <template v-for="(seg, si) in parseMessageSegments(msg)" :key="si">
              <div class="chat-text" v-html="renderMarkdown(seg.text)"></div>
              <div v-if="seg.job" class="chat-jobs">
                <div class="chat-job-card">
                  <div class="chat-job-card__main" @click="router.push(`/seeker/job/${seg.job.id}`)" style="cursor:pointer">
                    <div class="chat-job-title">{{ seg.job.title }}</div>
                    <div class="chat-job-info">
                      <span v-if="seg.job.companyName">{{ seg.job.companyName }}</span>
                      <span v-if="seg.job.salaryMin || seg.job.salaryMax" class="chat-job-salary">
                        {{ seg.job.salaryMin }}-{{ seg.job.salaryMax }}K
                      </span>
                    </div>
                    <div class="chat-job-meta">
                      <span v-if="seg.job.location">{{ seg.job.location }}</span>
                      <span v-if="seg.job.experience">{{ seg.job.experience }}</span>
                    </div>
                  </div>
                  <el-button
                    v-if="jobseekerId && !appliedJobs[seg.job.id!]"
                    size="small"
                    type="primary"
                    plain
                    :loading="applyingJobId === seg.job.id"
                    class="chat-job-apply-btn"
                    @click.stop="handleApplyJob(seg.job)"
                  >
                    {{ applyingJobId === seg.job.id ? '申请中...' : '立即申请' }}
                  </el-button>
                  <el-tag v-else-if="appliedJobs[seg.job.id!]" size="small" type="success" effect="plain" class="chat-job-applied-tag">
                    已申请
                  </el-tag>
                </div>
              </div>
            </template>
          </div>
        </div>

        <!-- Loading -->
        <div v-if="loading" class="chat-msg chat-msg--ai">
          <div class="chat-avatar">AI</div>
          <div class="chat-bubble">
            <div class="chat-loading">
              <div class="chat-typing">
                <span></span><span></span><span></span>
              </div>
              <span class="chat-loading-text">{{ currentStep }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- AI Model Switch -->
      <div class="chat-ai-switch">
        <el-switch
          v-model="usePythonAgent"
          size="small"
          active-text="Beta"
        />
        <el-switch
          v-model="useStreamingOutput"
          size="small"
          active-text="流式"
          style="margin-left: 16px;"
          :disabled="!usePythonAgent"
        />
        <el-switch
          v-model="enableThinking"
          size="small"
          active-text="思考"
          style="margin-left: 16px;"
          :disabled="!usePythonAgent"
        />
        <el-switch
          v-model="enableWebSearch"
          size="small"
          active-text="联网搜索"
          style="margin-left: 16px;"
          :disabled="!usePythonAgent"
        />
      </div>

      <!-- Input -->
      <div class="chat-input-bar">
        <el-input
          v-model="inputText"
          placeholder="描述你想要的工作，例如：我想找Java开发相关的工作"
          :disabled="loading"
          @keyup.enter="sendMessage()"
          clearable
        >
          <template #append>
            <el-button
              type="primary"
              :icon="Promotion"
              :loading="loading"
              @click="sendMessage()"
            >
              发送
            </el-button>
          </template>
        </el-input>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Promotion, CircleCheck } from '@element-plus/icons-vue'
import { chatRecommend, agentChatRecommendStream, agentChatRecommend, type ChatJob, type ChatHistoryItem, type ChatStep } from '@/api/ai'
import { applyForJob } from '@/api/application'

const router = useRouter()
const inputText = ref('')
const loading = ref(false)
// 开关状态（从本地存储恢复）
const STORAGE_KEY = 'ai_chat_settings'
function loadSetting<T>(key: string, defaultValue: T): T {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved) {
      const obj = JSON.parse(saved)
      if (key in obj) return obj[key]
    }
  } catch {}
  return defaultValue
}
const usePythonAgent = ref(loadSetting('usePythonAgent', true))
const enableWebSearch = ref(loadSetting('enableWebSearch', true))
const useStreamingOutput = ref(loadSetting('useStreamingOutput', true))
const enableThinking = ref(loadSetting('enableThinking', true))

// 监听所有开关变化，保存到 localStorage
watch([usePythonAgent, enableWebSearch, useStreamingOutput, enableThinking], () => {
  localStorage.setItem(STORAGE_KEY, JSON.stringify({
    usePythonAgent: usePythonAgent.value,
    enableWebSearch: enableWebSearch.value,
    useStreamingOutput: useStreamingOutput.value,
    enableThinking: enableThinking.value
  }))
})
const currentStep = ref('') // 当前 AI 工作步骤（SSE 实时更新）
let abortController: AbortController | null = null
const appliedJobs = ref<Record<number, boolean>>({})
const expandedPanels = reactive<Record<string, boolean>>({})
const isAiStreaming = ref(false)

function toggleCollapse(key: string) {
  expandedPanels[key] = !expandedPanels[key]
}
const applyingJobId = ref<number | null>(null)
const messagesRef = ref<HTMLElement | null>(null)
let jobseekerId = 0
const userAvatar = ref('')
const userNickname = ref('我')

interface ChatMessage {
  role: 'user' | 'ai'
  text: string
  jobs?: ChatJob[]
  steps?: ChatStep[]  // AI 工作步骤 + 对应思考
  thinking?: string // 深度思考内容（兼容旧格式）
}

interface MessageSegment {
  text: string
  job: ChatJob | null
}

const CACHE_KEY = 'ai_chat_messages'
const messages = ref<ChatMessage[]>([])

function saveCache() {
  try { sessionStorage.setItem(CACHE_KEY, JSON.stringify(messages.value)) } catch {}
}

function loadCache() {
  try {
    const cached = sessionStorage.getItem(CACHE_KEY)
    if (cached) {
      messages.value = JSON.parse(cached)
      // 对每条消息的职位去重（兼容老缓存）
      for (const m of messages.value) {
        if (m.jobs) m.jobs = deduplicateJobs(m.jobs)
      }
    }
  } catch {}
}

function clearChat() {
  messages.value = []
  appliedJobs.value = {}
  sessionStorage.removeItem(CACHE_KEY)
}

onBeforeUnmount(() => {
  if (abortController) abortController.abort()
})

const suggestions = [
  '帮我找Java开发的工作机会',
  '推荐一些薪资15K以上的岗位',
  '北京有哪些适合我的职位？',
  '有哪些支持远程办公的公司？',
  '分析一下当前前端开发的就业市场',
  '帮我搜索大数据相关的热门岗位'
]

onMounted(() => {
  try {
    const stored = localStorage.getItem('zhipin_user')
    if (stored) {
      const user = JSON.parse(stored)
      jobseekerId = user.id || 0
      userAvatar.value = user.avatar || ''
      userNickname.value = user.nickname || user.phone || '我'
    }
  } catch {}
  loadCache()
})

function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
    // 二次确保：等加载状态切换/内容渲染完成后再滚一次
    setTimeout(() => {
      if (messagesRef.value) {
        messagesRef.value.scrollTop = messagesRef.value.scrollHeight
      }
    }, 50)
  })
}

// 消息变化时自动滚动到底部（深度监听消息内容变化，不只看 length）
watch(() => messages.value.map(m => m.text + (m.jobs || []).length), () => {
  scrollToBottom()
}, { flush: 'post' })

async function sendMessage(text?: string) {
  const msg = (typeof text === 'string' ? text : inputText.value).trim()
  if (!msg || loading.value) return
  inputText.value = ''

  messages.value.push({ role: 'user', text: msg })
  saveCache()
  scrollToBottom()

  // 构建历史消息（只发最近10轮）
  const history: ChatHistoryItem[] = messages.value
    .slice(0, -1) // 排除刚添加的用户消息
    .slice(-20)   // 最多20条
    .map(m => ({ role: (m.role === 'user' ? 'user' : 'assistant') as 'user' | 'assistant', content: m.text }))

  loading.value = true
  currentStep.value = '正在连接...'
  const collectedSteps: ChatStep[] = []
  let pendingThinking = ''
  let streamingContent = ''
  let streamingStarted = false
  let streamingThinking = ''

  if (usePythonAgent.value) {
    if (useStreamingOutput.value) {
      // 使用 SSE 流式接口实时显示进度
      isAiStreaming.value = true
      abortController = agentChatRecommendStream(
        msg,
        jobseekerId,
        history,
        enableWebSearch.value,
        enableThinking.value,
        (event) => {
          if (event.type === 'thinking') {
            // 每轮思考实时累加到当前步骤
            pendingThinking += event.message
            streamingThinking += event.message
            if (!streamingStarted) {
              messages.value.push({ role: 'ai', text: '' })
              streamingStarted = true
              loading.value = false
            }
            const last = messages.value[messages.value.length - 1]
            if (last && last.role === 'ai') {
              // 实时更新当前步骤的思考内容
              if (last.steps && last.steps.length > 0) {
                const cur = last.steps[last.steps.length - 1]
                cur.thinking = pendingThinking
              }
              last.thinking = streamingThinking
            }
            scrollToBottom()
          } else if (event.type === 'content') {
            streamingContent += event.message
            if (!streamingStarted) {
              messages.value.push({ role: 'ai', text: '' })
              streamingStarted = true
              loading.value = false
            }
            const last = messages.value[messages.value.length - 1]
            if (last && last.role === 'ai') last.text = streamingContent
            scrollToBottom()
          } else if (event.type === 'result') {
            // 使用服务端返回的 step+thinking 结构化数据
            const stepsData: ChatStep[] = event.steps_with_thinking ?? collectedSteps
            if (streamingStarted) {
              const last = messages.value[messages.value.length - 1]
              if (last && last.role === 'ai') {
                last.text = event.message || ''
                last.jobs = deduplicateJobs(Array.isArray(event.jobs) ? event.jobs : [])
                last.steps = stepsData
                if (event.thinking) last.thinking = event.thinking
              }
            } else {
              messages.value.push({
                role: 'ai',
                text: event.message || '',
                jobs: deduplicateJobs(Array.isArray(event.jobs) ? event.jobs : []),
                steps: stepsData,
                thinking: event.thinking || undefined
              })
            }
            scrollToBottom()
          } else {
            // status / tool_call → 新增步骤，附带当前累积的思考
            const stepText = event.message
            collectedSteps.push({ text: stepText, thinking: pendingThinking })
            pendingThinking = ''
            currentStep.value = stepText
            // 实时更新消息步骤列表
            if (streamingStarted) {
              const last = messages.value[messages.value.length - 1]
              if (last && last.role === 'ai') {
                last.steps = [...collectedSteps]
              }
            }
            scrollToBottom()
          }
        },
        (error) => {
          console.error('SSE error:', error)
          isAiStreaming.value = false
          messages.value.push({ role: 'ai', text: '网络异常，请稍后再试。' })
          loading.value = false
          currentStep.value = ''
          saveCache()
          scrollToBottom()
        },
        () => {
          isAiStreaming.value = false
          loading.value = false
          currentStep.value = ''
          saveCache()
          scrollToBottom()
        }
      )
    } else {
      // 非流式 Python Agent
      try {
        const res = await agentChatRecommend(msg, jobseekerId, history, enableWebSearch.value, enableThinking.value)
        if (res?.code === 200 && res.data) {
          const data = res.data as any
          const steps: ChatStep[] = (Array.isArray(data.steps) ? data.steps : []).map((s: any) =>
            typeof s === 'string' ? { text: s, thinking: '' } : s
          )
          messages.value.push({
            role: 'ai',
            text: data.message || '',
            jobs: deduplicateJobs(data.jobs || []),
            steps
          })
        } else {
          messages.value.push({ role: 'ai', text: res?.message || '抱歉，暂时无法回答，请稍后再试。' })
        }
      } catch (e: any) {
        console.error('Chat error:', e)
        messages.value.push({ role: 'ai', text: '网络异常，请稍后再试。' })
      } finally {
        loading.value = false
        currentStep.value = ''
        saveCache()
        scrollToBottom()
      }
    }
  } else {
    // 使用 Java 原生服务（非流式）
    try {
      const res = await chatRecommend(msg, jobseekerId, history)
      if (res?.code === 200 && res.data) {
        messages.value.push({
          role: 'ai',
          text: res.data.message || '',
          jobs: deduplicateJobs(res.data.jobs || [])
        })
      } else {
        messages.value.push({ role: 'ai', text: res?.message || '抱歉，暂时无法回答，请稍后再试。' })
      }
    } catch (e: any) {
      console.error('Chat error:', e)
      messages.value.push({ role: 'ai', text: '网络异常，请稍后再试。' })
    } finally {
      loading.value = false
      currentStep.value = ''
      saveCache()
      scrollToBottom()
    }
  }
}

async function handleApplyJob(job: ChatJob) {
  if (appliedJobs.value[job.id!] || applyingJobId.value === job.id) return

  applyingJobId.value = job.id
  try {
    const res = await applyForJob({
      jobseekerId,
      jobId: job.id!
    })
    if (res?.code === 200) {
      appliedJobs.value[job.id!] = true
      ElMessage.success('申请成功！')
    } else {
      ElMessage.warning(res?.message || '申请失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '申请失败')
  } finally {
    applyingJobId.value = null
  }
}

/**
 * 按 [N] 标记将 AI 消息拆分为段落，每段文本后跟对应的职位卡片
 */
function parseMessageSegments(msg: ChatMessage): MessageSegment[] {
  const segments: MessageSegment[] = []
  if (!msg.text) return segments

  const jobs = deduplicateJobs(msg.jobs || [])

  // 按行处理，[N] 所在行关联对应卡片，普通行合并为纯文本段
  const lines = msg.text.split('\n')
  for (const line of lines) {
    const match = line.match(/\[(\d+)\]/)
    if (match) {
      const idx = parseInt(match[1]) - 1
      const clean = line.replace(/\[\d+\]\s*/g, '').trim()
      if (clean) {
        segments.push({ text: clean, job: jobs[idx] || null })
      }
    } else if (line.trim()) {
      // 合并连续纯文本
      const last = segments[segments.length - 1]
      if (last && !last.job) {
        last.text += '\n' + line
      } else {
        segments.push({ text: line, job: null })
      }
    }
  }
  return segments
}

/**
 * 按 ID 去重
 */
function deduplicateJobs(jobs: ChatJob[]): ChatJob[] {
  const seen = new Set<number>()
  return jobs.filter(j => {
    if (j.id == null || seen.has(j.id)) return false
    seen.add(j.id)
    return true
  })
}

function renderMarkdown(text: string): string {
  if (!text) return ''

  // 剥离职位上下文块（用于多轮对话传递信息，不展示给用户）
  text = text.replace(/\n===== 以下为已搜索到的职位完整信息[\s\S]*/, '').trim()

  // 预处理：将表格行和代码块分组，避免被逐行逻辑拆散
  const lines = text.split('\n')
  const blocks: (string | string[])[] = [] // string=普通行, string[]=表格组或代码块
  let tableBuffer: string[] | null = null
  let codeBuffer: string[] | null = null
  let inCodeBlock = false

  for (const line of lines) {
    const trimmedLine = line.trim()

    // 代码块处理：支持 ``` 和 ` 开头的代码块
    if (trimmedLine.startsWith('```') || (trimmedLine.startsWith('`') && !trimmedLine.endsWith('`') && trimmedLine.length < 20 && /^[`]\w*$/.test(trimmedLine))) {
      if (inCodeBlock) {
        // 代码块结束
        codeBuffer!.push(line)
        blocks.push(codeBuffer!)
        codeBuffer = null
        inCodeBlock = false
      } else {
        // 代码块开始
        if (tableBuffer !== null) {
          blocks.push(tableBuffer)
          tableBuffer = null
        }
        codeBuffer = [line]
        inCodeBlock = true
      }
      continue
    }

    // 单独一行的 ` 也可能是代码块结束标记
    if (inCodeBlock && trimmedLine === '`') {
      codeBuffer!.push(line)
      blocks.push(codeBuffer!)
      codeBuffer = null
      inCodeBlock = false
      continue
    }

    if (inCodeBlock) {
      if (codeBuffer === null) codeBuffer = []
      codeBuffer.push(line)
      continue
    }

    // 表格处理
    if (line.trim().startsWith('|')) {
      if (tableBuffer === null) tableBuffer = []
      tableBuffer.push(line)
    } else {
      if (tableBuffer !== null) {
        blocks.push(tableBuffer)
        tableBuffer = null
      }
      blocks.push(line)
    }
  }
  if (tableBuffer !== null) blocks.push(tableBuffer)
  if (codeBuffer !== null) blocks.push(codeBuffer)

  // 第二阶段：渲染每个块
  const result: string[] = []
  let inUl = false
  let inOl = false

  for (const block of blocks) {
    // 代码块
    if (Array.isArray(block) && block.length > 0 && block[0].trim().startsWith('```')) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push(renderCodeBlock(block))
      continue
    }

    // 表格块
    if (Array.isArray(block)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push(renderTable(block))
      continue
    }

    const line = block

    // 空行
    if (line.trim() === '') {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push('<br/>')
      continue
    }

    // ### Heading
    if (/^#{1,3}\s/.test(line)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      const level = line.match(/^#{1,3}/)![0].length
      const textContent = line.replace(/^#{1,3}\s+/, '')
      result.push(`<h${level}>${textContent}</h${level}>`)
      continue
    }

    // --- 分隔线
    if (/^[-*_]{3,}$/.test(line.trim())) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push('<hr/>')
      continue
    }

    // > 引用
    if (/^>\s?/.test(line)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      const textContent = line.replace(/^>\s?/, '')
      result.push(`<blockquote>${inlineFormat(textContent)}</blockquote>`)
      continue
    }

    // 有序列表
    if (/^\d+\.\s/.test(line)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (!inOl) { result.push('<ol>'); inOl = true }
      const textContent = line.replace(/^\d+\.\s+/, '')
      result.push(`<li>${inlineFormat(textContent)}</li>`)
      continue
    }

    // 无序列表
    if (/^\s*[-*]\s/.test(line)) {
      if (inOl) { result.push('</ol>'); inOl = false }
      if (!inUl) { result.push('<ul>'); inUl = true }
      const textContent = line.replace(/^\s*[-*]\s+/, '')
      result.push(`<li>${inlineFormat(textContent)}</li>`)
      continue
    }

    // 普通段落
    if (inUl) { result.push('</ul>'); inUl = false }
    if (inOl) { result.push('</ol>'); inOl = false }
    result.push(`<p>${inlineFormat(line)}</p>`)
  }

  if (inUl) result.push('</ul>')
  if (inOl) result.push('</ol>')

  return result.join('\n')
}

/** 将一组表格行（含分隔行）渲染为 HTML table */
function renderTable(rows: string[]): string {
  if (rows.length < 2) return rows.map(r => `<p>${inlineFormat(r)}</p>`).join('\n')

  const separatorIdx = rows.findIndex(r => /^\|?[\s:|-]+\|?$/.test(r) && r.includes('-'))
  if (separatorIdx < 0) return rows.map(r => `<p>${inlineFormat(r)}</p>`).join('\n')

  let html = '<table>'

  // 表头（分隔行以上的非空行）
  let headerRow = ''
  for (let i = 0; i < separatorIdx; i++) {
    const t = rows[i].trim()
    if (t.startsWith('|')) { headerRow = t; break }
  }
  if (headerRow) {
    html += '<thead><tr>'
    for (const cell of parseTableRow(headerRow)) {
      html += `<th>${inlineFormat(cell.trim())}</th>`
    }
    html += '</tr></thead>'
  }

  // 表体
  html += '<tbody>'
  for (let i = separatorIdx + 1; i < rows.length; i++) {
    const t = rows[i].trim()
    if (!t.startsWith('|')) continue
    html += '<tr>'
    for (const cell of parseTableRow(t)) {
      html += `<td>${inlineFormat(cell.trim())}</td>`
    }
    html += '</tr>'
  }
  html += '</tbody></table>'

  return html
}

/** 解析表格行中的单元格 */
function parseTableRow(row: string): string[] {
  const r = row.replace(/^\||\|$/g, '').trim()
  if (!r) return []
  return r.split('|').map(s => s.trim())
}

/** 渲染代码块 */
function renderCodeBlock(lines: string[]): string {
  if (lines.length === 0) return ''

  // 提取语言类型：支持 ``` 和 ` 开头
  const firstLine = lines[0].trim()
  let lang = ''
  if (firstLine.startsWith('```')) {
    const langMatch = firstLine.match(/^```(\w*)/)
    lang = langMatch ? langMatch[1] : ''
  } else if (firstLine.startsWith('`')) {
    const langMatch = firstLine.match(/^`(\w*)/)
    lang = langMatch ? langMatch[1] : ''
  }

  // 提取代码内容（去掉首尾的代码标记行）
  const codeLines = lines.slice(1)
  // 如果最后一行是 ``` 或单独的 `，去掉
  if (codeLines.length > 0) {
    const lastLine = codeLines[codeLines.length - 1].trim()
    if (lastLine === '```' || lastLine === '`') {
      codeLines.pop()
    }
  }

  const code = codeLines.join('\n')
  const escapedCode = code
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')

  const langLabel = lang ? `<span class="code-lang">${lang}</span>` : ''

  return `<div class="code-block">${langLabel}<pre><code class="language-${lang}">${escapedCode}</code></pre></div>`
}

/** 行内格式化：粗体、行内代码 */
function inlineFormat(text: string): string {
  return text
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/`(.+?)`/g, '<code>$1</code>')
}
</script>

<style scoped>
.ai-chat-page {
  height: calc(100vh - 104px);
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.chat-container {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 20px;
  border-bottom: 1px solid var(--border);
}

.chat-header-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--fg);
}

/* Messages Area */
.chat-messages {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 12px 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* Welcome */
.chat-welcome {
  text-align: center;
  padding: 40px 20px 32px;
}

.welcome-icon {
  margin-bottom: 12px;
  color: var(--primary);
}

.chat-welcome h3 {
  font-size: 22px;
  font-weight: 700;
  color: var(--fg);
  margin: 0 0 8px;
}

.chat-welcome p {
  font-size: 14px;
  color: var(--fg-tertiary);
  margin: 0 0 28px;
}

.welcome-suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.suggestion-btn {
  padding: 8px 16px;
  border: 1px solid var(--border);
  border-radius: 20px;
  background: #fff;
  font-size: 13px;
  color: var(--fg-secondary);
  cursor: pointer;
  transition: all 0.2s;
}

.suggestion-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
  background: #f0f5ff;
}

/* Message */
.chat-msg {
  display: flex;
  gap: 8px;
  max-width: 90%;
}

.chat-msg--user {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.chat-msg--ai {
  align-self: flex-start;
}

.chat-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  flex-shrink: 0;
}

.chat-avatar--user {
  background: linear-gradient(135deg, #3B82F6, #2563EB);
  font-size: 13px;
  font-weight: 600;
  overflow: hidden;
}

.chat-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.chat-bubble {
  max-width: 85%;
  min-width: 0;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--fg);
}

.chat-msg--user .chat-bubble {
  background: var(--primary);
  color: #fff;
  border-color: var(--primary);
}

.chat-msg--user .chat-bubble strong {
  color: #fff;
}

/* Job Cards */
.chat-jobs {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 12px;
}

.chat-job-card {
  background: #f8f9ff;
  border: 1px solid #e8ecf8;
  border-radius: 8px;
  padding: 10px 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.chat-job-card:hover {
  border-color: var(--primary);
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.15);
}

.chat-job-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--fg);
  margin-bottom: 4px;
}

.chat-job-info {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: var(--fg-secondary);
  margin-bottom: 2px;
}

.chat-job-salary {
  color: var(--primary);
  font-weight: 600;
}

.chat-job-meta {
  display: flex;
  gap: 10px;
  font-size: 12px;
  color: var(--fg-tertiary);
}

/* Loading */
.chat-loading {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chat-typing {
  display: flex;
  gap: 4px;
}

.chat-typing span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--primary);
  opacity: 0.3;
  animation: typing-bounce 1.4s ease-in-out infinite both;
}

.chat-typing span:nth-child(1) { animation-delay: 0s; }
.chat-typing span:nth-child(2) { animation-delay: 0.2s; }
.chat-typing span:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing-bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.3; }
  30% { transform: translateY(-6px); opacity: 1; }
}

.chat-loading-text {
  font-size: 12px;
  color: var(--fg-tertiary);
  animation: fade-pulse 1.5s ease-in-out infinite;
}

@keyframes fade-pulse {
  0%, 100% { opacity: 0.5; }
  50% { opacity: 1; }
}

/* AI Model Switch */
.chat-ai-switch {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  padding: 4px 20px;
  border-top: 1px solid var(--border);
}

.chat-ai-switch :deep(.el-switch) {
  --el-switch-on-color: #409eff;
  --el-switch-off-color: #dcdfe6;
}

.chat-ai-switch :deep(.el-switch.is-disabled) {
  opacity: 0.6;
}

/* Input */
.chat-input-bar {
  flex-shrink: 0;
  border-top: 1px solid var(--border);
  padding: 8px 20px;
}

.chat-input-bar :deep(.el-input-group__append .el-button) {
  border-radius: 0;
  height: 100%;
}

.chat-text strong {
  font-weight: 600;
  color: var(--fg);
}

.chat-text h3,
.chat-text h4 {
  margin: 12px 0 6px;
  font-weight: 600;
  color: var(--fg);
}

.chat-text h3 { font-size: 15px; }
.chat-text h4 { font-size: 14px; }

.chat-text hr {
  border: none;
  border-top: 1px solid var(--border);
  margin: 10px 0;
}

.chat-text ol,
.chat-text ul {
  padding-left: 20px;
  margin: 6px 0;
}

.chat-text li {
  margin: 3px 0;
  line-height: 1.6;
}

.chat-text blockquote {
  margin: 8px 0;
  padding: 6px 12px;
  border-left: 3px solid var(--primary);
  background: rgba(64, 158, 255, 0.06);
  border-radius: 4px;
  color: var(--fg-secondary);
  font-size: 13px;
  line-height: 1.6;
}

.chat-text code {
  background: #f0f2f5;
  padding: 1px 5px;
  border-radius: 3px;
  font-size: 12px;
  color: #e96900;
  font-family: inherit;
}

.chat-text .code-block {
  position: relative;
  background: #1e1e1e;
  border-radius: 6px;
  margin: 8px 0;
  overflow: hidden;
}

.chat-text .code-block .code-lang {
  position: absolute;
  top: 0;
  right: 0;
  background: rgba(255, 255, 255, 0.1);
  color: #aaa;
  padding: 2px 8px;
  font-size: 11px;
  border-radius: 0 6px 0 6px;
}

.chat-text .code-block pre {
  margin: 0;
  padding: 12px;
  overflow-x: auto;
}

.chat-text .code-block code {
  background: transparent;
  color: #d4d4d4;
  padding: 0;
  font-size: 12px;
  font-family: "Fira Code", "SF Mono", monospace;
  line-height: 1.5;
  white-space: pre;
}

.chat-text p {
  margin: 4px 0;
  line-height: 1.7;
}

.chat-text p:first-child {
  margin-top: 0;
}

.chat-text p:last-child {
  margin-bottom: 0;
}

.chat-text table {
  border-collapse: collapse;
  width: 100%;
  margin: 8px 0;
  font-size: 13px;
}

.chat-text th,
.chat-text td {
  border: 1px solid var(--border);
  padding: 6px 10px;
  text-align: left;
  line-height: 1.5;
}

.chat-text th {
  background: #f5f7fa;
  font-weight: 600;
  color: var(--fg-secondary);
  font-size: 12px;
}

.chat-text td {
  color: var(--fg);
}

/* 流式思考实时展示 */
.chat-thinking-live {
  margin-bottom: 8px;
  padding: 8px 10px;
  background: #fafbff;
  border-radius: 6px;
  border: 1px dashed var(--primary);
  min-width: 0;
  overflow: hidden;
}

.chat-thinking-live-title {
  font-size: 11px;
  color: var(--primary);
  font-weight: 600;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.chat-thinking-live-title::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--primary);
  animation: typing-bounce 1.4s ease-in-out infinite;
}

.chat-thinking-live-text {
  font-size: 12px;
  color: var(--fg-tertiary);
  line-height: 1.6;
  word-break: break-all;
  min-width: 0;
  overflow: hidden;
  max-height: 200px;
  overflow-y: auto;
}

.chat-current-step {
  font-size: 12px;
  color: var(--fg-tertiary);
  margin-bottom: 8px;
  opacity: 0.7;
  min-width: 0;
  overflow: hidden;
  word-break: break-all;
}

/* 合并面板内分区 */
.chat-combined-section {
  margin-bottom: 8px;
}

.chat-combined-section:last-child {
  margin-bottom: 0;
}

.chat-combined-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--primary);
  margin-bottom: 6px;
  padding-bottom: 4px;
  border-bottom: 1px solid var(--border);
}

.chat-step-thinking {
  font-size: 12px;
  color: var(--fg-tertiary);
  line-height: 1.6;
  min-width: 0;
  overflow: hidden;
}

/* AI 工作步骤折叠面板 */
.chat-steps-panel {
  margin-top: 8px;
  min-width: 0;
  overflow: hidden;
}

.chat-steps-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 32px;
  line-height: 32px;
  padding: 0 10px;
  border-radius: 6px;
  font-size: 12px;
  cursor: pointer;
  background: #f5f7fa;
  user-select: none;
}

.chat-steps-arrow {
  font-size: 10px;
  transition: transform 0.2s;
  color: var(--fg-tertiary);
}

.chat-steps-arrow.expanded {
  transform: rotate(90deg);
}

.chat-steps-title {
  color: var(--fg-tertiary);
  font-size: 12px;
}

.chat-steps-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
  overflow: hidden;
}

.chat-step-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--fg-secondary);
  min-width: 0;
}

.chat-step-text {
  line-height: 1.5;
  min-width: 0;
  word-break: break-all;
}

.chat-step-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--primary);
  flex-shrink: 0;
  opacity: 0.6;
}
</style>
