<template>
  <div class="resume-page">
    <!-- Page Header -->
    <div class="page-header">
      <h1 class="page-title">我的简历</h1>
    </div>

    <!-- 无简历空状态 -->
    <div v-if="!currentResume" class="empty-state" @click="uploadDialogVisible = true">
      <el-icon :size="44" class="empty-icon"><UploadFilled /></el-icon>
      <h3 class="empty-title">还没有简历</h3>
      <p class="empty-desc">上传简历后系统将自动解析，用于职位匹配推荐</p>
      <el-button type="primary" round>上传简历</el-button>
    </div>

    <!-- 有简历展示 -->
    <template v-else>
      <div class="resume-card">
        <div class="resume-card__row">
          <div class="resume-card__icon">
            <el-icon :size="28"><UploadFilled /></el-icon>
          </div>
          <div class="resume-card__info">
            <div class="resume-card__name">{{ currentResume.originalFilename }}</div>
            <div class="resume-card__meta">
              <el-tag :type="getStatusType(currentResume.status)" size="small" effect="dark">
                {{ currentResume.status }}
              </el-tag>
              <span>{{ formatTime(currentResume.createdAt) }} 上传</span>
              <span>{{ formatSize(currentResume.fileSize) }}</span>
            </div>
          </div>
          <div class="resume-card__actions">
            <el-button
              size="small"
              type="primary"
              :loading="aiAnalyzing"
              @click="handleAiAnalyze"
            >
              <el-icon v-if="!aiAnalyzing"><MagicStick /></el-icon>
              {{ aiAnalyzing ? '分析中...' : 'AI 简历诊断' }}
            </el-button>
            <el-button size="small" plain @click="viewResume(currentResume)">下载</el-button>
            <el-button size="small" plain @click="uploadDialogVisible = true">重新上传</el-button>
            <el-button size="small" plain class="danger-btn" @click="deleteResume(currentResume)">删除</el-button>
          </div>
        </div>
      </div>

      <!-- 个人信息 -->
      <div v-if="currentResume.content" class="profile-section">
        <div class="profile-section__header">
          <span class="profile-section__title">个人信息</span>
          <el-button size="small" plain @click="handleEditProfile">
            {{ editProfile ? '完成编辑' : '编辑' }}
          </el-button>
        </div>
        <div class="profile-section__body">
          <div class="profile-field">
            <label class="profile-field__label">姓名</label>
            <el-input v-if="editProfile" v-model="profile.name" size="small" />
            <span v-else class="profile-field__value">{{ profile.name || '—' }}</span>
          </div>
          <div class="profile-field">
            <label class="profile-field__label">邮箱</label>
            <el-input v-if="editProfile" v-model="profile.email" size="small" />
            <span v-else class="profile-field__value">{{ profile.email || '—' }}</span>
          </div>
          <div class="profile-field">
            <label class="profile-field__label">电话</label>
            <el-input v-if="editProfile" v-model="profile.phone" size="small" />
            <span v-else class="profile-field__value">{{ profile.phone || '—' }}</span>
          </div>
          <div class="profile-field">
            <label class="profile-field__label">工作年限</label>
            <el-input v-if="editProfile" v-model="profile.experience" size="small" placeholder="如：4年" />
            <span v-else class="profile-field__value">{{ profile.experience || '—' }}</span>
          </div>
          <div class="profile-field profile-field--full">
            <label class="profile-field__label">个人简介</label>
            <el-input
              v-if="editProfile"
              v-model="profile.summary"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              size="small"
              :resize="'none'"
            />
            <p v-else class="profile-field__text">{{ profile.summary || '—' }}</p>
          </div>

          <!-- 技能标签（作为个人信息的子项） -->
          <div class="profile-field profile-field--full">
            <div class="profile-field__label-row">
              <label class="profile-field__label">技能标签</label>
              <span class="profile-field__count">{{ skillTags.length }} 项</span>
            </div>
            <div class="profile-tags">
              <el-tag
                v-for="(skill, index) in skillTags"
                :key="index"
                size="small"
                type="primary"
                effect="plain"
                :closable="editProfile"
                @close="removeSkill(index)"
              >
                {{ skill }}
              </el-tag>
              <el-input
                v-if="editProfile && skillInputVisible"
                ref="skillInputRef"
                v-model="skillInputValue"
                size="small"
                style="width: 110px"
                @keyup.enter="addSkill"
                @blur="addSkill"
              />
              <el-button
                v-if="editProfile && !skillInputVisible"
                size="small"
                @click="showSkillInput"
              >
                + 添加
              </el-button>
            </div>
          </div>
          <!-- 编辑模式下的操作按钮 -->
          <div v-if="editProfile" class="profile-actions">
            <el-button size="small" :loading="aiOptimizing" @click="handleAiOptimize">
              <el-icon v-if="!aiOptimizing"><MagicStick /></el-icon>
              {{ aiOptimizing ? '优化中...' : 'AI 智能优化' }}
            </el-button>
            <el-button size="small" type="primary" :loading="savingProfile" @click="handleSaveProfile">
              {{ savingProfile ? '保存中...' : '保存' }}
            </el-button>
          </div>
        </div>
      </div>

      <!-- 简历原文 -->
      <div v-if="currentResume.content" class="raw-section">
        <div class="raw-section__header">
          <span class="raw-section__title">简历原文</span>
          <div class="raw-section__header-actions">
            <el-button size="small" :loading="cleaningRaw" @click="handleCleanRaw">
              <el-icon v-if="!cleaningRaw"><MagicStick /></el-icon>
              {{ cleaningRaw ? '优化中...' : 'AI 优化原文' }}
            </el-button>
            <el-button size="small" plain @click="toggleRawEdit">
              {{ editingRaw ? '完成' : '编辑原文' }}
            </el-button>
          </div>
        </div>
        <pre v-if="!editingRaw" class="raw-section__body">{{ currentResume.content }}</pre>
        <el-input
          v-else
          v-model="rawEditContent"
          type="textarea"
          :rows="15"
          resize="vertical"
          class="raw-section__editor"
        />
        <div v-if="editingRaw" class="raw-section__btns">
          <el-button size="small" @click="editingRaw = false">取消</el-button>
          <el-button size="small" type="primary" @click="saveRawContent">保存原文</el-button>
        </div>
      </div>
    </template>

    <!-- AI 简历诊断弹窗 -->
    <el-dialog v-model="aiDialogVisible" title="AI 简历诊断报告" width="680px" destroy-on-close>
      <div class="ai-analysis-content" v-html="renderAnalysis(aiAnalysis)"></div>
      <template #footer>
        <el-button type="primary" @click="aiDialogVisible = false">知道了</el-button>
      </template>
    </el-dialog>

    <!-- AI 智能优化弹窗（简洁版） -->
    <el-dialog v-model="optimizeDialogVisible" title="AI 优化建议" width="520px" destroy-on-close>
      <div v-if="optimizeResult" class="opt-dialog">
        <!-- 关键修改点 -->
        <div class="opt-changes">
          <div class="opt-changes__title">关键修改</div>
          <div class="opt-changes__list">
            <div v-for="(c, i) in changeItems" :key="i" class="opt-changes__item">
              <el-icon><CircleCheck /></el-icon>
              <span>{{ c }}</span>
            </div>
          </div>
        </div>
        <!-- 预览：优化后的个人简介和技能 -->
        <div class="opt-preview">
          <div class="opt-preview__field">
            <label>个人简介</label>
            <p>{{ optimizeResult.optimizedSummary }}</p>
          </div>
          <div class="opt-preview__field">
            <label>技能</label>
            <p>{{ optimizeResult.optimizedSkills }}</p>
          </div>
        </div>
      </div>
      <div v-else class="optimize-loading">
        <div class="optimize-loading-dots">
          <span></span><span></span><span></span>
        </div>
        <p>{{ optimizeStatus }}</p>
      </div>
      <template #footer>
        <el-button @click="optimizeDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!optimizeResult" @click="applyOptimize">
          应用优化
        </el-button>
      </template>
    </el-dialog>

    <!-- 上传弹窗 -->
    <el-dialog v-model="uploadDialogVisible" title="上传简历" width="480px" destroy-on-close @closed="handleDialogClose">
      <el-upload
        class="upload-area"
        drag
        action=""
        :auto-upload="false"
        :on-change="handleFileChange"
        :on-exceed="handleExceed"
        :before-upload="beforeUpload"
        :limit="1"
        accept=".pdf,.doc,.docx"
        :file-list="fileList"
      >
        <el-icon class="upload-icon" :size="36"><UploadFilled /></el-icon>
        <div class="upload-text">拖拽文件到此处，或<em>点击选择</em></div>
        <template #tip>
          <div class="upload-tip">支持 PDF、DOC、DOCX 格式，文件大小不超过 10MB</div>
        </template>
      </el-upload>
      <div class="selected-file" v-if="fileList.length > 0">
        <el-icon><Document /></el-icon>
        <span class="selected-file__name">{{ fileList[0].name }}</span>
        <span class="selected-file__size">{{ formatSize(fileList[0].size ?? 0) }}</span>
      </div>
      <template #footer>
        <el-button @click="uploadDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" :disabled="fileList.length === 0" @click="handleUpload">
          {{ uploading ? '上传中...' : '确认上传' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled, Document, MagicStick, CircleCheck } from '@element-plus/icons-vue'
import type { UploadFile, UploadUserFile } from 'element-plus'
import { uploadResume, getResumeList, deleteResumeRecord, updateResumeProfile, updateResumeContent, type ResumeRecord } from '@/api/resume'
import { analyzeResume, optimizeProfile, cleanResume } from '@/api/ai'
import { getFullUrl } from '@/api/upload'

const fileList = ref<UploadUserFile[]>([])
const uploading = ref(false)
const uploadDialogVisible = ref(false)
const userId = ref(0)
const resumeHistory = ref<ResumeRecord[]>([])

const currentResume = computed(() => resumeHistory.value.length > 0 ? resumeHistory.value[0] : null)

const aiAnalyzing = ref(false)
const aiDialogVisible = ref(false)
const aiAnalysis = ref('')
const aiOptimizing = ref(false)
const savingProfile = ref(false)
const optimizeDialogVisible = ref(false)
const optimizeStatus = ref('')
let optimizeStatusTimer: ReturnType<typeof setInterval> | null = null
const editingRaw = ref(false)
const rawEditContent = ref('')
const cleaningRaw = ref(false)
const optimizeResult = ref<{
  name: string; email: string; phone: string; experience: string;
  optimizedSummary: string; optimizedSkills: string; changes: string
} | null>(null)
let aiCache: { content: string; analysis: string; time: number } | null = null
const AI_CACHE_TTL = 5 * 60 * 1000 // 5分钟缓存

const skillInputRef = ref()
const editProfile = ref(false)
const skillInputVisible = ref(false)
const skillInputValue = ref('')
const skillTags = ref<string[]>([])
const profile = reactive({
  name: '',
  email: '',
  phone: '',
  experience: '',
  summary: '',
})

const changeItems = computed(() => {
  if (!optimizeResult.value?.changes) return []
  return optimizeResult.value.changes.split(/[,，]/).map(s => s.trim()).filter(Boolean)
})

// 当简历内容变化时，加载已保存的个人信息和技能
watch(() => currentResume.value, (resume) => {
  if (!resume) {
    skillTags.value = []
    return
  }

  // 从后端加载已保存的个人信息
  if (resume.name) profile.name = resume.name
  if (resume.email) profile.email = resume.email
  if (resume.phone) profile.phone = resume.phone
  if (resume.experience) profile.experience = resume.experience
  if (resume.summary) profile.summary = resume.summary

  // 从后端加载已保存的技能标签
  if (resume.skills) {
    try { skillTags.value = JSON.parse(resume.skills) } catch { skillTags.value = [] }
  } else {
    skillTags.value = []
  }
}, { immediate: true })

function removeSkill(index: number) {
  skillTags.value.splice(index, 1)
}

function showSkillInput() {
  skillInputVisible.value = true
  nextTick(() => {
    (skillInputRef.value as any)?.focus()
  })
}

function addSkill() {
  const value = skillInputValue.value.trim()
  if (value && !skillTags.value.includes(value)) {
    skillTags.value.push(value)
    skillTags.value.sort()
  }
  skillInputVisible.value = false
  skillInputValue.value = ''
}

async function handleEditProfile() {
  if (editProfile.value) {
    // 保存
    const id = currentResume.value?.id
    if (!id) return
    try {
      const res = await updateResumeProfile({
        id,
        name: profile.name,
        email: profile.email,
        phone: profile.phone,
        experience: profile.experience,
        summary: profile.summary,
        skills: JSON.stringify(skillTags.value),
      })
      if (res && res.code === 200) {
        ElMessage.success('个人信息已保存')
      } else {
        ElMessage.error(res?.message || '保存失败')
      }
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }
  editProfile.value = !editProfile.value
}

function loadUserId() {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      userId.value = storedUser.id || 0
    }
  } catch (e) {
    console.error('Failed to load user id:', e)
  }
}

async function loadResumeHistory() {
  if (!userId.value) return
  try {
    const res = await getResumeList(userId.value)
    if (res && res.code === 200) {
      resumeHistory.value = res.data || []
    }
  } catch (e) {
    console.error('加载简历列表失败:', e)
  }
}

function handleFileChange(_file: UploadFile, uploadFiles: UploadUserFile[]) {
  fileList.value = uploadFiles
}

function handleExceed() {
  ElMessage.warning('只能上传一个文件')
}

function beforeUpload(file: File) {
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error('文件大小不能超过 10MB')
  }
  return isLt10M
}

function handleDialogClose() {
  fileList.value = []
}

async function handleUpload() {
  if (fileList.value.length === 0) return
  if (!userId.value) {
    ElMessage.error('用户信息异常，请重新登录')
    return
  }
  uploading.value = true
  const file = fileList.value[0]
  if (!file.raw) {
    ElMessage.error('文件无效')
    uploading.value = false
    return
  }
  try {
    const res = await uploadResume(file.raw, userId.value)
    if (res && res.data) {
      await loadResumeHistory()
      ElMessage.success('简历上传成功')
      uploadDialogVisible.value = false
      fileList.value = []
    } else {
      ElMessage.error(res?.message || '上传失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

function formatTime(t: string) {
  if (!t) return ''
  return t.slice(0, 16).replace('T', ' ')
}

function formatSize(bytes: number) {
  if (!bytes) return ''
  if (bytes < 1024) return bytes + 'B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + 'KB'
  return (bytes / (1024 * 1024)).toFixed(1) + 'MB'
}

function getStatusType(status: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' {
  const map: Record<string, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    '已上传': 'success',
    '已解析': 'success',
    '解析失败': 'danger'
  }
  return map[status] || 'info'
}

function viewResume(row: any) {
  const url = getFullUrl(row.fileUrl)
  const a = document.createElement('a')
  a.href = url
  a.download = row.originalFilename || 'resume'
  a.click()
}

async function deleteResume(row: any) {
  try {
    await ElMessageBox.confirm('确定删除该简历吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res = await deleteResumeRecord(row.id)
    if (res && res.code === 200) {
      const idx = resumeHistory.value.findIndex(item => item.id === row.id)
      if (idx !== -1) resumeHistory.value.splice(idx, 1)
      ElMessage.success('删除成功')
    } else {
      ElMessage.error(res?.message || '删除失败')
    }
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
  }
}

async function handleCleanRaw() {
  const resume = currentResume.value
  if (!resume?.content) return

  cleaningRaw.value = true
  try {
    const res = await cleanResume(resume.content)
    if (res?.code === 200 && res.data?.cleaned && res.data.cleaned.length > 0) {
      // 保存到数据库
      const saveRes = await updateResumeContent(resume.id, res.data.cleaned)
      if (saveRes?.code === 200) {
        resume.content = res.data.cleaned
        ElMessage.success('原文已优化并保存')
      } else {
        ElMessage.error('优化成功但保存失败')
      }
    } else if (res?.data?.cleaned === '') {
      ElMessage.warning('清理后内容为空，请检查原始简历内容')
    } else {
      ElMessage.error(res?.message || '优化失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '优化失败')
  } finally {
    cleaningRaw.value = false
  }
}

async function handleAiAnalyze() {
  const resume = currentResume.value
  if (!resume?.content) {
    ElMessage.warning('简历内容为空，无法分析')
    return
  }

  // 检查缓存（5分钟内有效）
  const now = Date.now()
  if (aiCache && aiCache.content === resume.content && (now - aiCache.time) < AI_CACHE_TTL) {
    aiAnalysis.value = aiCache.analysis
    aiDialogVisible.value = true
    return
  }

  aiAnalyzing.value = true
  try {
    const res = await analyzeResume({
      content: resume.content,
      skills: skillTags.value.length > 0 ? skillTags.value.join('、') : ''
    })
    if (res?.code === 200 && res.data?.analysis) {
      aiAnalysis.value = res.data.analysis
      aiDialogVisible.value = true
      // 写入缓存
      aiCache = { content: resume.content, analysis: res.data.analysis, time: now }
    } else {
      ElMessage.error(res?.message || '分析失败，请稍后重试')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || 'AI 分析失败')
  } finally {
    aiAnalyzing.value = false
  }
}

async function handleAiOptimize() {
  const resume = currentResume.value
  if (!resume?.content) {
    ElMessage.warning('简历内容为空，无法优化')
    return
  }

  aiOptimizing.value = true
  optimizeResult.value = null
  optimizeDialogVisible.value = true
  startOptimizeStatus()
  try {
    const res = await optimizeProfile(
      resume.content,
      profile.summary || undefined,
      skillTags.value.length > 0 ? skillTags.value.join(',') : undefined
    )
    stopOptimizeStatus()
    if (res?.code === 200 && res.data) {
      if (res.data.error) {
        ElMessage.warning('AI 返回格式异常，请重试')
        return
      }
      optimizeResult.value = {
        name: res.data.name || '',
        email: res.data.email || '',
        phone: res.data.phone || '',
        experience: res.data.experience || '',
        optimizedSummary: res.data.optimizedSummary || '',
        optimizedSkills: res.data.optimizedSkills || '',
        changes: res.data.changes || ''
      }
    } else {
      stopOptimizeStatus()
      ElMessage.error(res?.message || '优化失败，请稍后重试')
      optimizeDialogVisible.value = false
    }
  } catch (e: any) {
    stopOptimizeStatus()
    ElMessage.error(e?.message || 'AI 优化失败')
    optimizeDialogVisible.value = false
  } finally {
    aiOptimizing.value = false
  }
}

function applyOptimize() {
  if (!optimizeResult.value) return
  // 自动填写基本信息字段
  if (optimizeResult.value.name) profile.name = optimizeResult.value.name
  if (optimizeResult.value.email) profile.email = optimizeResult.value.email
  if (optimizeResult.value.phone) profile.phone = optimizeResult.value.phone
  if (optimizeResult.value.experience) profile.experience = optimizeResult.value.experience
  if (optimizeResult.value.optimizedSummary) {
    profile.summary = optimizeResult.value.optimizedSummary
  }
  if (optimizeResult.value.optimizedSkills) {
    skillTags.value = optimizeResult.value.optimizedSkills.split(/[,，]/).map(s => s.trim()).filter(Boolean)
  }
  optimizeDialogVisible.value = false
  ElMessage.success('已应用 AI 优化建议，请点击"保存"使更改生效')
}

async function handleSaveProfile() {
  const resume = currentResume.value
  if (!resume?.id) {
    ElMessage.warning('请先上传简历')
    return
  }
  savingProfile.value = true
  try {
    const res = await updateResumeProfile({
      id: resume.id,
      name: profile.name,
      email: profile.email,
      phone: profile.phone,
      experience: profile.experience,
      summary: profile.summary,
      skills: JSON.stringify(skillTags.value)
    })
    if (res?.code === 200) {
      ElMessage.success('个人信息已保存')
      editProfile.value = false
      // 更新本地缓存
      resume.name = profile.name
      resume.email = profile.email
      resume.phone = profile.phone
      resume.experience = profile.experience
      resume.summary = profile.summary
      resume.skills = JSON.stringify(skillTags.value)
    } else {
      ElMessage.error(res?.message || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    savingProfile.value = false
  }
}

function renderAnalysis(text: string): string {
  if (!text) return ''
  return text
    .replace(/^### (.+)$/gm, '<h4 style="margin:12px 0 6px;font-size:14px;font-weight:600;color:var(--fg);">$1</h4>')
    .replace(/^## (.+)$/gm, '<h3 style="margin:16px 0 8px;font-size:16px;font-weight:700;color:var(--fg);border-bottom:1px solid var(--border);padding-bottom:6px;">$1</h3>')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/^\s*[-*] (.+)$/gm, '<li style="margin:4px 0;padding-left:4px;">$1</li>')
    .replace(/(<li.*<\/li>\n?)+/g, '<ul style="padding-left:20px;margin:8px 0;">$&</ul>')
    .replace(/\n\n/g, '<br/><br/>')
    .replace(/\n/g, '<br/>')
}

onMounted(() => {
  loadUserId()
  loadResumeHistory()
})

onBeforeUnmount(() => {
  stopOptimizeStatus()
})

function toggleRawEdit() {
  if (!editingRaw.value) {
    rawEditContent.value = currentResume.value?.content || ''
    editingRaw.value = true
  } else {
    editingRaw.value = false
  }
}

async function saveRawContent() {
  const resume = currentResume.value
  if (!resume?.id) return
  try {
    const res = await updateResumeContent(resume.id, rawEditContent.value)
    if (res?.code === 200) {
      resume.content = rawEditContent.value
      editingRaw.value = false
      ElMessage.success('原文已更新')
    } else {
      ElMessage.error(res?.message || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  }
}

const optimizeSteps = [
  'AI 正在分析简历内容...',
  '正在提取个人信息...',
  '正在优化个人简介...',
  '正在优化技能标签...',
  '正在生成优化建议...'
]

function startOptimizeStatus() {
  let i = 0
  optimizeStatus.value = optimizeSteps[0]
  optimizeStatusTimer = setInterval(() => {
    i = (i + 1) % optimizeSteps.length
    optimizeStatus.value = optimizeSteps[i]
  }, 2500)
}

function stopOptimizeStatus() {
  if (optimizeStatusTimer) {
    clearInterval(optimizeStatusTimer)
    optimizeStatusTimer = null
  }
  optimizeStatus.value = ''
}
</script>

<style scoped>
.resume-page {
  padding: 24px;
}

/* ===== Header ===== */
.page-header {
  margin-bottom: 20px;
}

.page-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--fg);
  margin: 0;
}

/* ===== Empty State ===== */
.empty-state {
  text-align: center;
  padding: 72px 24px;
  border: 2px dashed var(--border);
  border-radius: 10px;
  cursor: pointer;
  transition: border-color 0.25s, background 0.25s;
}

.empty-state:hover {
  border-color: var(--primary);
  background: #fafbff;
}

.empty-icon {
  color: var(--fg-tertiary);
  margin-bottom: 14px;
}

.empty-title {
  font-size: 17px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 6px;
}

.empty-desc {
  font-size: 14px;
  color: var(--fg-tertiary);
  margin: 0 0 18px;
}

/* ===== Resume Card ===== */
.resume-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 10px;
  margin-bottom: 12px;
}

.resume-card__row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 18px;
}

.resume-card__icon {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  background: var(--primary-soft, #eef2ff);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.resume-card__info {
  flex: 1;
  min-width: 0;
}

.resume-card__name {
  font-size: 14px;
  font-weight: 600;
  color: var(--fg);
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.resume-card__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--fg-tertiary);
}

.resume-card__actions {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}

.danger-btn {
  color: var(--danger) !important;
  border-color: #fde2e2 !important;
}
.danger-btn:hover {
  background: #fef2f2 !important;
  color: #dc2626 !important;
}

/* ===== Profile Section ===== */
.profile-section {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 10px;
  overflow: hidden;
}

.profile-section__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 18px;
  border-bottom: 1px solid var(--border);
}

.profile-section__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--fg);
}

.profile-section__body {
  padding: 4px 18px;
}

.profile-field {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.profile-field:last-child {
  border-bottom: none;
}

.profile-field--full {
  flex-direction: column;
  align-items: stretch;
  gap: 6px;
}

.profile-field__label {
  font-size: 13px;
  color: var(--fg-tertiary);
  width: 70px;
  flex-shrink: 0;
}

.profile-field--full .profile-field__label {
  width: auto;
}

.profile-field__label-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.profile-field__value {
  font-size: 14px;
  color: var(--fg);
}

.profile-field__text {
  margin: 0;
  font-size: 13px;
  color: var(--fg-secondary);
  line-height: 1.7;
  white-space: pre-wrap;
}

.profile-field__count {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.profile-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

/* ===== Raw Resume Content ===== */
.raw-section {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 10px;
  margin-top: 12px;
  overflow: hidden;
}

.raw-section__header {
  padding: 12px 18px;
  border-bottom: 1px solid var(--border);
}

.raw-section__title {
  font-size: 14px;
  font-weight: 600;
  color: var(--fg);
}

.raw-section__body {
  margin: 0;
  padding: 14px 18px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--fg-secondary);
  white-space: pre-wrap;
  word-wrap: break-word;
  max-height: 420px;
  overflow-y: auto;
}

/* ===== Upload Dialog ===== */
.upload-area {
  text-align: center;
}

.upload-area :deep(.el-upload-dragger) {
  padding: 32px 20px;
  width: auto;
  border-radius: 8px;
  border: 2px dashed var(--border);
  transition: border-color 0.25s, background 0.25s;
}

.upload-area :deep(.el-upload-dragger:hover) {
  border-color: var(--primary);
  background: #fafbff;
}

.upload-icon {
  margin-bottom: 8px;
  color: var(--fg-tertiary);
}

.upload-text {
  font-size: 14px;
  color: var(--fg-secondary);
  margin-bottom: 4px;
}

.upload-text em {
  color: var(--primary);
  font-style: normal;
  font-weight: 500;
}

.upload-tip {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.selected-file {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
  font-size: 13px;
  color: var(--fg-secondary);
}

.selected-file__name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.selected-file__size {
  flex-shrink: 0;
  color: var(--fg-tertiary);
  font-size: 12px;
}

/* ===== AI Analysis Dialog ===== */
.ai-analysis-content {
  font-size: 14px;
  line-height: 1.8;
  color: var(--fg-secondary);
  max-height: 60vh;
  overflow-y: auto;
  padding: 4px 0;
}

/* Profile Actions */
.profile-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}

/* Raw Section Editor */
.raw-section__header-actions {
  display: flex;
  gap: 8px;
}

.raw-section__editor {
  margin-top: 12px;
}

.raw-section__editor :deep(.el-textarea__inner) {
  font-family: inherit;
  font-size: 13px;
  line-height: 1.7;
}

.raw-section__btns {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  margin-top: 12px;
}

/* ===== AI Optimize Dialog (Simplified) ===== */
.opt-dialog {
  padding: 4px 0;
}

.opt-changes {
  margin-bottom: 20px;
  background: #f0f9ff;
  border: 1px solid #b3d8ff;
  border-radius: 10px;
  padding: 16px;
}

.opt-changes__title {
  font-size: 13px;
  font-weight: 600;
  color: var(--primary);
  margin-bottom: 12px;
}

.opt-changes__list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.opt-changes__item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--fg);
  line-height: 1.5;
}

.opt-changes__item .el-icon {
  color: #52c41a;
  font-size: 16px;
  flex-shrink: 0;
}

.opt-preview {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.opt-preview__field label {
  display: block;
  font-size: 11px;
  font-weight: 600;
  color: var(--fg-tertiary);
  text-transform: uppercase;
  letter-spacing: 1px;
  margin-bottom: 4px;
}

.opt-preview__field p {
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
  color: var(--fg-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}

.optimize-loading {
  text-align: center;
  padding: 60px 40px;
  color: var(--fg-tertiary);
  font-size: 14px;
}

.optimize-loading p {
  margin: 16px 0 0;
  animation: fade-pulse 1.5s ease-in-out infinite;
}

.optimize-loading-dots {
  display: flex;
  gap: 6px;
  justify-content: center;
}

.optimize-loading-dots span {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--primary);
  opacity: 0.3;
  animation: dot-bounce 1.4s ease-in-out infinite both;
}

.optimize-loading-dots span:nth-child(1) { animation-delay: 0s; }
.optimize-loading-dots span:nth-child(2) { animation-delay: 0.2s; }
.optimize-loading-dots span:nth-child(3) { animation-delay: 0.4s; }

@keyframes dot-bounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.3; }
  30% { transform: translateY(-8px); opacity: 1; }
}

@keyframes fade-pulse {
  0%, 100% { opacity: 0.5; }
  50% { opacity: 1; }
}

</style>
