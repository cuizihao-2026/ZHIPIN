<template>
  <div class="ai-chat-page">
    <div class="chat-container">
      <!-- Header -->
      <div class="chat-header" v-if="messages.length > 0">
        <span class="chat-header-title">AI 寻才助手</span>
        <el-button size="small" link @click="clearChat">清空对话</el-button>
      </div>
      <!-- Messages -->
      <div class="chat-messages" ref="messagesRef">
        <!-- Welcome -->
        <div v-if="messages.length === 0" class="chat-welcome">
          <div class="welcome-icon">
            <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>
          </div>
          <h3>AI 寻才助手</h3>
          <p>智能发布职位，高效招聘人才</p>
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
            <span>{{ userNickname[0] }}</span>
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
            <template v-for="(seg, si) in parseMessageSegments(msg)" :key="si">
              <div class="chat-text" v-html="renderMarkdown(seg.text)"></div>
              <!-- 申请卡片 -->
              <div v-if="seg.job && (seg.job.applicationId || seg.job.jobseekerName)" class="chat-app-card">
                <div class="chat-app-card__header" style="cursor:pointer" @click="showAppDetail(seg.job)">
                  <span class="chat-app-card__name">{{ seg.job.jobseekerName || '未知' }}</span>
                  <el-tag :type="getStatusType(seg.job.status)" size="small" effect="light">
                    {{ getStatusLabel(seg.job.status) }}
                  </el-tag>
                </div>
                <div class="chat-app-card__info">
                  <span>应聘职位：{{ seg.job.jobTitle || '未知' }}</span>
                </div>
                <div class="chat-app-card__meta" v-if="seg.job.skills || seg.job.experience">
                  <span v-if="seg.job.skills">技能：{{ parseSkills(seg.job.skills) }}</span>
                  <span v-if="seg.job.experience">{{ seg.job.experience }}</span>
                </div>
                <div class="chat-app-card__actions" v-if="seg.job.status && [1,2,3].includes(seg.job.status)">
                  <el-button
                    v-if="seg.job.status === 1"
                    size="small"
                    type="info"
                    plain
                    :loading="processingAppIds[seg.job.id] === 'view'"
                    @click.stop="handleApplicationAction(seg.job, 'view')"
                  >
                    标记已查看
                  </el-button>
                  <el-button
                    v-if="seg.job.status === 1 || seg.job.status === 2"
                    size="small"
                    type="success"
                    plain
                    :loading="processingAppIds[seg.job.id] === 'invite'"
                    @click.stop="handleApplicationAction(seg.job, 'invite')"
                  >
                    邀请面试
                  </el-button>
                  <el-button
                    v-if="seg.job.status === 3"
                    size="small"
                    type="primary"
                    plain
                    :loading="processingAppIds[seg.job.id] === 'hire'"
                    @click.stop="handleApplicationAction(seg.job, 'hire')"
                  >
                    录用
                  </el-button>
                  <el-button
                    v-if="seg.job.status === 1 || seg.job.status === 2"
                    size="small"
                    type="danger"
                    plain
                    :loading="processingAppIds[seg.job.id] === 'reject'"
                    @click.stop="handleApplicationAction(seg.job, 'reject')"
                  >
                    不合适
                  </el-button>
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
          placeholder="输入您想招聘的职位，如：我想招一个Java高级工程师"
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

    <!-- 操作确认弹窗（邀请面试） -->
    <el-dialog
      v-model="actionDialogVisible"
      title="邀请面试"
      width="540px"
      destroy-on-close
      class="invite-dialog"
    >
      <el-form :model="actionForm" label-width="80px">
        <el-form-item label="备注说明">
          <el-input
            v-model="actionForm.note"
            class="invite-dialog-textarea"
            type="textarea"
            :rows="3"
            maxlength="100"
            show-word-limit
            placeholder="可填写面试要求、注意事项等（限100字）"
          />
        </el-form-item>
        <el-form-item label="面试时间">
          <el-date-picker
            v-model="actionForm.interviewTime"
            type="datetime"
            placeholder="选择面试时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="actionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionSubmitting" @click="submitAction">
          确认邀请
        </el-button>
      </template>
    </el-dialog>

    <!-- 申请人详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="申请人详情"
      width="620px"
      destroy-on-close
    >
      <div v-if="detailApp" class="detail-content">
        <div class="detail-header">
          <div class="detail-header-info">
            <div class="detail-header-name">{{ detailApp.jobseekerName || '未知' }}</div>
            <div class="detail-header-tag">
              <el-tag :type="getStatusType(detailApp.status)" size="small">
                {{ getStatusLabel(detailApp.status) }}
              </el-tag>
            </div>
          </div>
        </div>
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="应聘职位">{{ detailApp.jobTitle || '未知' }}</el-descriptions-item>
          <el-descriptions-item label="应聘时间">{{ formatTime(detailApp.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="技能" v-if="detailApp.skills">{{ parseSkills(detailApp.skills) }}</el-descriptions-item>
          <el-descriptions-item label="经验" v-if="detailApp.experience">{{ detailApp.experience }}</el-descriptions-item>
          <el-descriptions-item label="面试时间" v-if="detailApp.interviewTime">{{ formatTime(detailApp.interviewTime) }}</el-descriptions-item>
          <el-descriptions-item label="备注" v-if="detailApp.employerNote">{{ detailApp.employerNote }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, watch, reactive, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Promotion } from '@element-plus/icons-vue'
import { updateApplicationStatus, updateApplication } from '@/api/application'
import { agentEmployerChatStream, agentEmployerChat, type ChatStep } from '@/api/ai'

interface ChatJob {
  id: number
  applicationId?: number
  jobseekerName?: string
  jobTitle?: string
  jobId?: number
  status?: number
  skills?: string
  experience?: string
  employerNote?: string
  interviewTime?: string
  createdAt?: string
}

interface ChatMessage {
  role: 'user' | 'ai'
  text: string
  jobs?: ChatJob[]
  applications?: ChatJob[]
  steps?: ChatStep[]  // AI 工作步骤 + 对应思考
  thinking?: string // 深度思考内容（兼容旧格式）
}

const inputText = ref('')
const loading = ref(false)
const currentStep = ref('') // 当前 AI 工作步骤（SSE 实时更新）
let abortController: AbortController | null = null
const messagesRef = ref<HTMLElement | null>(null)
let employerId = 0
const userNickname = ref('我')

const CACHE_KEY = 'employer_ai_chat_messages'
const messages = ref<ChatMessage[]>([])
const processingAppIds = reactive<Record<number, string>>({})
const expandedPanels = reactive<Record<string, boolean>>({})
const isAiStreaming = ref(false)

function toggleCollapse(key: string) {
  expandedPanels[key] = !expandedPanels[key]
}

// 操作弹窗状态
const actionDialogVisible = ref(false)
const actionSubmitting = ref(false)
const actionTarget = ref<ChatJob | null>(null)
const actionForm = ref({ note: '', interviewTime: '' })

// 详情弹窗状态
const detailDialogVisible = ref(false)
const detailApp = ref<ChatJob | null>(null)

function showAppDetail(app: ChatJob) {
  detailApp.value = app
  detailDialogVisible.value = true
}

function formatTime(t?: string): string {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const suggestions = [
  '帮我发布一个Python后端开发岗位',
  '生成一份产品经理的职位描述',
  '查看最近的职位应聘申请',
  '帮我筛选合适的候选人并邀请面试',
  '分析Java开发的招聘市场行情'
]

onMounted(() => {
  try {
    const stored = localStorage.getItem('zhipin_user')
    if (stored) {
      const user = JSON.parse(stored)
      employerId = user.id || 0
      userNickname.value = user.companyName || user.phone || '我'
    }
  } catch {}
  loadCache()
})

onBeforeUnmount(() => {
  if (abortController) abortController.abort()
})

function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
    setTimeout(() => {
      if (messagesRef.value) {
        messagesRef.value.scrollTop = messagesRef.value.scrollHeight
      }
    }, 50)
  })
}

// 消息变化时自动滚动到底部（深度监听消息内容变化）
watch(() => messages.value.map(m => m.text + m.role), () => {
  scrollToBottom()
}, { flush: 'post' })

function loadCache() {
  try {
    const cached = sessionStorage.getItem(CACHE_KEY)
    if (cached) messages.value = JSON.parse(cached)
  } catch {}
}

function saveCache() {
  try {
    sessionStorage.setItem(CACHE_KEY, JSON.stringify(messages.value))
  } catch {}
}

function clearChat() {
  messages.value = []
  sessionStorage.removeItem(CACHE_KEY)
}

async function sendMessage(text?: string) {
  const msg = (typeof text === 'string' ? text : inputText.value).trim()
  if (!msg || loading.value) return
  inputText.value = ''

  messages.value.push({ role: 'user', text: msg })
  saveCache()
  scrollToBottom()

  const history: { role: 'user' | 'assistant'; content: string }[] = messages.value
    .slice(0, -1)
    .slice(-20)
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
      abortController = agentEmployerChatStream(
        msg,
        employerId,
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
              last.jobs = Array.isArray(event.jobs) ? event.jobs : undefined
              last.applications = Array.isArray(event.applications) ? event.applications : undefined
              last.steps = stepsData
              if (event.thinking) last.thinking = event.thinking
            }
          } else {
            messages.value.push({
              role: 'ai',
              text: event.message || '',
              jobs: Array.isArray(event.jobs) ? event.jobs : undefined,
              applications: Array.isArray(event.applications) ? event.applications : undefined,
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
        const res = await agentEmployerChat(msg, employerId, history, enableWebSearch.value, enableThinking.value)
        if (res?.code === 200 && res.data) {
          const data = res.data as any
          const steps: ChatStep[] = (Array.isArray(data.steps) ? data.steps : []).map((s: any) =>
            typeof s === 'string' ? { text: s, thinking: '' } : s
          )
          messages.value.push({
            role: 'ai',
            text: data.message || '',
            jobs: Array.isArray(data.jobs) ? data.jobs : undefined,
            applications: Array.isArray(data.applications) ? data.applications : undefined,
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
      const res = await javaEmployerChat(msg, employerId, history)
      if (res?.code === 200 && res.data) {
        const jobs = (res.data as any).jobs
        const apps = (res.data as any).applications
        messages.value.push({ role: 'ai', text: res.data.message || '', jobs: Array.isArray(jobs) ? jobs : undefined, applications: Array.isArray(apps) ? apps : undefined })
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

// 开关状态（从本地存储恢复）
const STORAGE_KEY = 'ai_assistant_settings'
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

async function javaEmployerChat(message: string, employerIdNum: number, history: { role: string; content: string }[]) {
  try {
    const { apiPost } = await import('@/utils/request')
    const res = await apiPost<any>('/api/ai/employer-chat', {
      message,
      employerId: employerIdNum,
      history
    })
    return res
  } catch {
    return null
  }
}

interface MessageSegment {
  text: string
  job: ChatJob | null
}

function parseMessageSegments(msg: ChatMessage): MessageSegment[] {
  const segments: MessageSegment[] = []
  if (!msg.text) return segments
  // 申请卡片优先用 applications 列表
  const apps = msg.applications || []
  const jobs = msg.jobs || []

  const lines = msg.text.split('\n')
  for (const line of lines) {
    const match = line.match(/\[(\d+)\]/)
    if (match) {
      const idx = parseInt(match[1]) - 1
      const clean = line.replace(/\[\d+\]\s*/g, '').trim()
      if (clean) {
        // 优先匹配 search_jobs 结果，再匹配 list_applications 结果
        segments.push({ text: clean, job: (jobs[idx] || apps[idx] || null) })
      }
    } else if (line.trim()) {
      const last = segments[segments.length - 1]
      if (last && !last.job) {
        last.text += '\n' + line
      } else {
        segments.push({ text: line, job: null })
      }
    }
  }

  // 有申请数据但未渲染卡片时自动追加
  if (apps.length > 0) {
    const hasAppCard = segments.some(s => s.job && s.job.applicationId)
    if (!hasAppCard) {
      for (const app of apps) {
        segments.push({ text: '', job: app })
      }
    }
  }

  return segments
}

async function handleApplicationAction(app: ChatJob, action: 'invite' | 'reject' | 'hire' | 'view') {
  if (action === 'view') {
    processingAppIds[app.id] = 'view'
    try {
      const res = await updateApplicationStatus(app.id, 2)
      if (res?.code === 200) {
        app.status = 2
        ElMessage.success('已标记为已查看')
      } else {
        ElMessage.error(res?.message || '操作失败')
      }
    } catch (e: any) {
      ElMessage.error(e.message || '操作失败')
    } finally {
      delete processingAppIds[app.id]
    }
    return
  }

  if (action === 'invite') {
    actionTarget.value = app
    actionForm.value = { note: '', interviewTime: '' }
    actionDialogVisible.value = true
    return
  }

  // reject / hire 直接用确认框
  const config: Record<string, { confirmTitle: string; confirmMsg: string; confirmBtn: string; newStatus: number; successMsg: string }> = {
    reject: { confirmTitle: '标记不合适', confirmMsg: `确定将「${app.jobseekerName}」标记为不合适吗？`, confirmBtn: '确定', newStatus: 4, successMsg: '已标记为不合适' },
    hire: { confirmTitle: '录用确认', confirmMsg: `确定录用「${app.jobseekerName}」吗？`, confirmBtn: '确定录用', newStatus: 5, successMsg: '已录用' },
  }
  const act = config[action]
  if (!act) return

  try {
    await ElMessageBox.confirm(act.confirmMsg, act.confirmTitle, {
      confirmButtonText: act.confirmBtn, cancelButtonText: '取消', type: 'info'
    })
  } catch { return }

  processingAppIds[app.id] = action
  try {
    const res = await updateApplicationStatus(app.id, act.newStatus)
    if (res?.code === 200) {
      app.status = act.newStatus
      ElMessage.success(act.successMsg)
    } else {
      ElMessage.error(res?.message || '操作失败')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    delete processingAppIds[app.id]
  }
}

async function submitAction() {
  const app = actionTarget.value
  if (!app) return

  actionSubmitting.value = true
  try {
    const data: any = { status: 3 }
    const hasNote = actionForm.value.note.trim().length > 0
    const hasTime = actionForm.value.interviewTime.length > 0
    if (hasNote) data.employerNote = actionForm.value.note.trim()
    if (hasTime) data.interviewTime = actionForm.value.interviewTime

    let res
    if (hasNote || hasTime) {
      res = await updateApplication(app.id, data)
    } else {
      res = await updateApplicationStatus(app.id, 3)
    }

    if (res?.code === 200) {
      app.status = 3
      ElMessage.success('已发送面试邀请')
      actionDialogVisible.value = false
    } else {
      ElMessage.error(res?.message || '操作失败')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    actionSubmitting.value = false
  }
}

function parseSkills(skills?: string): string {
  if (!skills) return ''
  try {
    const parsed = JSON.parse(skills)
    if (Array.isArray(parsed)) return parsed.join('、')
  } catch {}
  return skills
}

const STATUS_LABEL_MAP: Record<number, string> = {
  1: '待查看', 2: '已查看', 3: '面试邀请', 4: '不合适', 5: '已录用', 6: '已取消',
}

function getStatusLabel(s?: number): string {
  return s ? STATUS_LABEL_MAP[s] || '未知' : '未知'
}

function getStatusType(s?: number): 'primary' | 'success' | 'warning' | 'info' | 'danger' {
  const map: Record<number, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    1: 'warning', 2: 'info', 3: 'success', 4: 'danger', 5: 'success', 6: 'info',
  }
  return s ? map[s] || 'info' : 'info'
}

function renderMarkdown(text: string): string {
  if (!text) return ''

  // 剥离职位上下文块（用于多轮对话传递信息，不展示给用户）
  text = text.replace(/\n===== 以下为已搜索到的职位完整信息[\s\S]*/, '').trim()

  const lines = text.split('\n')
  const blocks: (string | string[])[] = []
  let tableBuffer: string[] | null = null
  let codeBuffer: string[] | null = null
  let inCodeBlock = false

  for (const line of lines) {
    const trimmedLine = line.trim()

    // 代码块处理：支持 ``` 和 ` 开头的代码块
    if (trimmedLine.startsWith('```') || (trimmedLine.startsWith('`') && !trimmedLine.endsWith('`') && trimmedLine.length < 20 && /^[`]\w*$/.test(trimmedLine))) {
      if (inCodeBlock) {
        codeBuffer!.push(line)
        blocks.push(codeBuffer!)
        codeBuffer = null
        inCodeBlock = false
      } else {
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

  const result: string[] = []
  let inUl = false
  let inOl = false

  for (const block of blocks) {
    // 代码块：支持 ``` 和 ` 开头
    if (Array.isArray(block) && block.length > 0 && (block[0].trim().startsWith('```') || /^[`]\w*$/.test(block[0].trim()))) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push(renderCodeBlock(block))
      continue
    }

    if (Array.isArray(block)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push(renderTable(block))
      continue
    }

    const line = block

    if (line.trim() === '') {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push('<br/>')
      continue
    }

    if (/^#{1,3}\s/.test(line)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      const level = line.match(/^#{1,3}/)![0].length
      const textContent = line.replace(/^#{1,3}\s+/, '')
      result.push(`<h${level}>${inlineFormat(textContent)}</h${level}>`)
      continue
    }

    if (/^[-*_]{3,}$/.test(line.trim())) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      result.push('<hr/>')
      continue
    }

    if (/^>\s?/.test(line)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (inOl) { result.push('</ol>'); inOl = false }
      const textContent = line.replace(/^>\s?/, '')
      result.push(`<blockquote>${inlineFormat(textContent)}</blockquote>`)
      continue
    }

    if (/^\d+\.\s/.test(line)) {
      if (inUl) { result.push('</ul>'); inUl = false }
      if (!inOl) { result.push('<ol>'); inOl = true }
      const textContent = line.replace(/^\d+\.\s+/, '')
      result.push(`<li>${inlineFormat(textContent)}</li>`)
      continue
    }

    if (/^\s*[-*]\s/.test(line)) {
      if (inOl) { result.push('</ol>'); inOl = false }
      if (!inUl) { result.push('<ul>'); inUl = true }
      const textContent = line.replace(/^\s*[-*]\s+/, '')
      result.push(`<li>${inlineFormat(textContent)}</li>`)
      continue
    }

    if (inUl) { result.push('</ul>'); inUl = false }
    if (inOl) { result.push('</ol>'); inOl = false }
    result.push(`<p>${inlineFormat(line)}</p>`)
  }

  if (inUl) result.push('</ul>')
  if (inOl) result.push('</ol>')

  return result.join('\n')
}

function renderTable(rows: string[]): string {
  if (rows.length < 2) return rows.map(r => `<p>${inlineFormat(r)}</p>`).join('\n')
  const separatorIdx = rows.findIndex(r => /^\|?[\s:|-]+\|?$/.test(r) && r.includes('-'))
  if (separatorIdx < 0) return rows.map(r => `<p>${inlineFormat(r)}</p>`).join('\n')
  let html = '<table>'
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
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 12px;
  overflow: hidden;
  min-height: 0;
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

/* Markdown */
.chat-text p {
  margin: 4px 0;
  line-height: 1.7;
}
.chat-text p:first-child { margin-top: 0; }
.chat-text p:last-child { margin-bottom: 0; }
.chat-text h3, .chat-text h4 { margin: 12px 0 6px; font-weight: 600; color: var(--fg); }
.chat-text h3 { font-size: 15px; }
.chat-text h4 { font-size: 14px; }
.chat-text hr { border: none; border-top: 1px solid var(--border); margin: 10px 0; }
.chat-text ol, .chat-text ul { padding-left: 20px; margin: 6px 0; }
.chat-text li { margin: 3px 0; line-height: 1.6; }
.chat-text blockquote { margin: 8px 0; padding: 6px 12px; border-left: 3px solid var(--primary); background: rgba(64, 158, 255, 0.06); border-radius: 4px; color: var(--fg-secondary); font-size: 13px; }
.chat-text code { background: #f0f2f5; padding: 1px 5px; border-radius: 3px; font-size: 12px; color: #e96900; }
.chat-text strong { font-weight: 600; color: var(--fg); }

/* 代码块样式 */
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

/* 申请卡片 */
.chat-app-card {
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 12px;
  margin-top: 8px;
  background: #fafafa;
}

.chat-app-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.chat-app-card__name {
  font-weight: 600;
  font-size: 14px;
  color: var(--fg);
}

.chat-app-card__info {
  font-size: 13px;
  color: var(--fg-secondary);
  margin-bottom: 4px;
}

.chat-app-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 12px;
  color: var(--fg-tertiary);
  margin-bottom: 8px;
}

.chat-app-card__actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

/* 详情弹窗 */
.detail-content {
  padding: 4px 0;
}

.detail-header {
  margin-bottom: 14px;
}

.detail-header-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.detail-header-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--fg);
}

/* 邀请弹窗文本域禁止拉伸 */
.invite-dialog-textarea :deep(.el-textarea__inner) {
  resize: none;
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

.chat-step-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--primary);
  flex-shrink: 0;
  opacity: 0.6;
}

.chat-step-text {
  line-height: 1.5;
  min-width: 0;
  word-break: break-all;
}
</style>
