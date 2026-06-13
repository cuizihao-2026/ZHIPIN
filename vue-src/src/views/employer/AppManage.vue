<template>
  <div class="application-manage-page">
    <div class="page-header">
      <h1 class="page-title">应聘管理</h1>
      <p class="page-subtitle">共收到 {{ applications.length }} 份应聘申请</p>
    </div>

    <el-card class="filter-card" shadow="never">
      <el-row :gutter="16" type="flex" align="middle">
        <el-col :xs="24" :sm="8" :md="6">
          <el-select
            v-model="filterJobId"
            placeholder="按职位筛选"
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="job in jobOptions"
              :key="job.id"
              :label="job.title"
              :value="job.id"
            ></el-option>
          </el-select>
        </el-col>
        <el-col :xs="24" :sm="8" :md="6">
          <el-select
            v-model="filterStatus"
            placeholder="按状态筛选"
            clearable
            style="width: 100%"
          >
            <el-option label="待查看" :value="1"></el-option>
            <el-option label="已查看" :value="2"></el-option>
            <el-option label="面试邀请" :value="3"></el-option>
            <el-option label="不合适" :value="4"></el-option>
            <el-option label="已录用" :value="5"></el-option>
            <el-option label="已取消" :value="6"></el-option>
          </el-select>
        </el-col>
        <el-col :xs="24" :sm="8" :md="10">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索申请人姓名..."
            clearable
            style="width: 100%"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </el-col>
      </el-row>
    </el-card>

    <el-card v-loading="loading" class="table-card" shadow="never">
      <el-empty
        v-if="!loading && filteredApplications.length === 0"
        description="暂无应聘记录"
      ></el-empty>

      <el-table
        v-else
        :data="filteredApplications"
        style="width: 100%"
        stripe
      >
        <el-table-column label="申请人" min-width="160">
          <template #default="{ row }">
            <div class="applicant-cell">
              <el-avatar
                :size="36"
                :shape="'circle'"
                :style="{ background: !row.jobseekerAvatar ? 'linear-gradient(135deg, #3B82F6, #2563EB)' : 'transparent' }"
              >
                <img v-if="row.jobseekerAvatar" :src="row.jobseekerAvatar" alt="avatar" />
                <span v-else style="color: #fff; font-weight: 600;">{{ avatarInitial(row.jobseekerName) }}</span>
              </el-avatar>
              <div class="applicant-info">
                <div class="applicant-name">{{ row.jobseekerName || '未知' }}</div>
                <div class="applicant-phone" v-if="row.jobseekerPhone">{{ row.jobseekerPhone }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="应聘职位" min-width="180">
          <template #default="{ row }">
            <div>
              <div class="job-title">{{ row.jobTitle }}</div>
              <div class="company-name" v-if="row.companyName">{{ row.companyName }}</div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="应聘时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>

        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small" effect="light">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
            <div class="action-btns">
              <el-dropdown
                trigger="click"
                @command="(cmd: string) => handleAction(cmd, row as ApplicationInfo)"
              >
                <el-button size="small" type="primary">
                  操作
                  <el-icon class="el-icon--right"><ArrowDown /></el-icon>
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item
                      v-if="row.status === 1"
                      command="view"
                      :icon="View"
                    >
                      标记已查看
                    </el-dropdown-item>
                    <el-dropdown-item
                      v-if="row.status === 1 || row.status === 2"
                      command="invite"
                      :icon="Calendar"
                    >
                      邀请面试
                    </el-dropdown-item>
                    <el-dropdown-item
                      v-if="row.status === 1 || row.status === 2"
                      command="reject"
                      :icon="Close"
                    >
                      不合适
                    </el-dropdown-item>
                    <el-dropdown-item
                      v-if="row.status === 3"
                      command="hire"
                      :icon="Check"
                    >
                      录用
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <el-button
                size="small"
                link
                @click="viewApplicant(row as ApplicationInfo)"
              >
                详情
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="!loading && filteredApplications.length > 0" class="table-summary">
        <span>共 {{ filteredApplications.length }} 条记录</span>
      </div>
    </el-card>

    <!-- 申请人详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="申请人详情"
      width="720px"
    >
      <div v-if="selectedApplication" class="detail-content">
        <div class="detail-header">
          <el-avatar
            :size="52"
            :shape="'circle'"
            :style="{ background: !selectedApplication.jobseekerAvatar ? 'linear-gradient(135deg, #3B82F6, #2563EB)' : 'transparent' }"
          >
            <img v-if="selectedApplication.jobseekerAvatar" :src="selectedApplication.jobseekerAvatar" alt="avatar" />
            <span v-else style="color: #fff; font-weight: 600; font-size: 18px;">{{ avatarInitial(selectedApplication.jobseekerName) }}</span>
          </el-avatar>
          <div class="detail-header-info">
            <div class="detail-header-name">{{ selectedApplication.jobseekerName || '未知' }}</div>
            <div class="detail-header-phone" v-if="selectedApplication.jobseekerPhone">
              {{ selectedApplication.jobseekerPhone }}
            </div>
          </div>
        </div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="应聘职位">
            {{ selectedApplication.jobTitle }}
          </el-descriptions-item>
          <el-descriptions-item label="应聘时间">
            {{ formatDate(selectedApplication.createdAt) }}
          </el-descriptions-item>
          <el-descriptions-item label="当前状态">
            <el-tag :type="getStatusType(selectedApplication.status)" size="small">
              {{ getStatusLabel(selectedApplication.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="面试时间" v-if="selectedApplication.interviewTime">
            {{ formatDate(selectedApplication.interviewTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="简历文件">
            <template v-if="selectedApplication.resumeFileUrl">
              <span style="font-size: 12px;">{{ selectedApplication.resumeOriginalFilename }}</span>
              <el-button
                size="small"
                type="primary"
                link
                style="margin-left: 8px;"
                @click="downloadResume(selectedApplication.resumeFileUrl, selectedApplication.resumeOriginalFilename)"
              >
                <el-icon><Download /></el-icon>
                下载
              </el-button>
            </template>
            <span v-else style="color: var(--fg-tertiary);">暂无</span>
          </el-descriptions-item>
          <el-descriptions-item label="技能" :span="2" v-if="selectedApplication.resumeSkills">
            <span
              v-for="(skill, idx) in parseSkills(selectedApplication.resumeSkills)"
              :key="idx"
              class="skill-chip"
            >{{ skill }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="工作经历" :span="2" v-if="selectedApplication.resumeExperience">
            {{ selectedApplication.resumeExperience }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="selectedApplication.resumeContent" class="resume-content-section">
          <div class="resume-content-header">
            <span class="resume-content-title">简历文本</span>
            <el-button
              size="small"
              type="primary"
              plain
              @click="toggleResumeContent"
            >
              {{ showResumeContent ? '收起' : '展开' }}
            </el-button>
          </div>
          <div v-show="showResumeContent" class="resume-content-body">
            <pre class="resume-content-text">{{ selectedApplication.resumeContent }}</pre>
          </div>
        </div>

        <div v-if="selectedApplication.employerNote" class="note-section">
          <div class="note-label">备注：</div>
          <div class="note-content">{{ selectedApplication.employerNote }}</div>
        </div>
      </div>

      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 操作确认弹窗（邀请面试/录用） -->
    <el-dialog
      v-model="actionDialogVisible"
      :title="actionDialogTitle"
      width="720px"
      destroy-on-close
      class="action-dialog"
    >
      <el-form :model="actionForm" label-width="80px">
        <el-form-item label="备注说明" v-if="actionType === 'invite' || actionType === 'reject' || actionType === 'hire'">
          <el-input
            v-model="actionForm.note"
            class="action-dialog-textarea"
            type="textarea"
            :rows="4"
            maxlength="100"
            show-word-limit
            placeholder="可填写面试要求、注意事项等（限100字）"
          />
        </el-form-item>
        <el-form-item label="面试时间" v-if="actionType === 'invite'">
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
          确认{{ actionType === 'invite' ? '邀请' : actionType === 'hire' ? '录用' : '' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Download, ArrowDown, Calendar, Close, Check, View } from '@element-plus/icons-vue'
import {
  getApplicationsByEmployer,
  updateApplicationStatus,
  updateApplication,
  getStatusLabel,
  getStatusType,
  type ApplicationInfo
} from '@/api/application'
import { getJobList, type Job } from '@/api/job'

const filterJobId = ref<number | undefined>(undefined)
const filterStatus = ref<number | undefined>(undefined)
const searchKeyword = ref('')
const applications = ref<ApplicationInfo[]>([])
const jobOptions = ref<Job[]>([])
const loading = ref(false)
const detailDialogVisible = ref(false)
const selectedApplication = ref<ApplicationInfo | null>(null)
const showResumeContent = ref(false)

// 操作确认弹窗
const actionDialogVisible = ref(false)
const actionSubmitting = ref(false)
const actionType = ref<'invite' | 'reject' | 'hire' | 'view'>('invite')
const actionTarget = ref<ApplicationInfo | null>(null)
const actionForm = ref({ note: '', interviewTime: '' })

const actionDialogTitle = computed(() => {
  const titles: Record<string, string> = { invite: '邀请面试', reject: '标记不合适', hire: '录用', view: '标记已查看' }
  return titles[actionType.value] || '操作确认'
})

const avatarInitial = (name?: string): string => {
  return (name || '求')[0]
}

const downloadResume = (url?: string, filename?: string) => {
  if (!url) return
  const link = document.createElement('a')
  link.href = url
  link.download = filename || 'resume'
  link.target = '_blank'
  link.rel = 'noopener'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

const toggleResumeContent = () => {
  showResumeContent.value = !showResumeContent.value
}

function getCurrentEmployerId(): number | null {
  try {
    const stored = localStorage.getItem('zhipin_user')
    if (!stored) return null
    const user = JSON.parse(stored)
    return user.id || user.userId || null
  } catch {
    return null
  }
}

async function loadData() {
  const employerId = getCurrentEmployerId()
  if (!employerId) return
  loading.value = true
  try {
    const [appsRes, jobsRes] = await Promise.all([
      getApplicationsByEmployer(employerId),
      getJobList(employerId)
    ])
    if (appsRes && appsRes.code === 200) {
      applications.value = (appsRes.data as any)?.list || []
    }
    if (jobsRes && jobsRes.code === 200) {
      jobOptions.value = (jobsRes.data as any)?.list || []
    }
  } catch (e) {
    console.error('加载数据失败:', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})

const filteredApplications = computed(() => {
  let result = [...applications.value]
  if (filterJobId.value !== undefined) {
    result = result.filter(a => a.jobId === filterJobId.value)
  }
  if (filterStatus.value !== undefined) {
    result = result.filter(a => a.status === filterStatus.value)
  }
  if (searchKeyword.value.trim()) {
    const kw = searchKeyword.value.trim().toLowerCase()
    result = result.filter(a =>
      (a.jobseekerName || '').toLowerCase().includes(kw) ||
      (a.jobTitle || '').toLowerCase().includes(kw)
    )
  }
  return result.sort((a, b) => {
    const ta = a.createdAt ? new Date(a.createdAt).getTime() : 0
    const tb = b.createdAt ? new Date(b.createdAt).getTime() : 0
    return tb - ta
  })
})

function formatDate(dateStr?: string): string {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function parseSkills(skillsStr?: string): string[] {
  if (!skillsStr) return []
  try {
    const parsed = JSON.parse(skillsStr)
    if (Array.isArray(parsed)) return parsed.map(s => String(s))
  } catch {
  }
  return skillsStr.split(/[,，、;；]/).map(s => s.trim()).filter(Boolean)
}

async function handleAction(command: string, app: ApplicationInfo) {
  // "查看"直接更新状态，不需要弹窗
  if (command === 'view') {
    try {
      const res = await updateApplicationStatus(app.id, 2)
      if (res && res.code === 200) {
        app.status = 2
        ElMessage.success('已标记为已查看')
      }
    } catch (e: any) {
      ElMessage.error(e.message || '操作失败')
    }
    return
  }
  // invite / reject / hire 需要确认弹窗
  actionType.value = command as any
  actionTarget.value = app
  actionForm.value = { note: '', interviewTime: '' }
  actionDialogVisible.value = true
}

async function submitAction() {
  const app = actionTarget.value
  if (!app) return

  const newStatusMap: Record<string, number> = { invite: 3, reject: 4, hire: 5, view: 2 }
  const newStatus = newStatusMap[actionType.value]
  if (newStatus === undefined) return

  actionSubmitting.value = true
  try {
    // 有备注或面试时间时用 update（全量保存），否则直接改状态
    const hasNote = actionForm.value.note.trim().length > 0
    const hasTime = actionForm.value.interviewTime.length > 0
    if (hasNote || hasTime) {
      const data: any = { status: newStatus }
      if (hasNote) data.employerNote = actionForm.value.note.trim()
      if (hasTime) data.interviewTime = actionForm.value.interviewTime
      const res = await updateApplication(app.id, data)
      if (res && res.code === 200) {
        app.status = newStatus
        app.employerNote = hasNote ? actionForm.value.note.trim() : app.employerNote
        app.interviewTime = hasTime ? actionForm.value.interviewTime : app.interviewTime
        ElMessage.success(newStatus === 3 ? '已发送面试邀请' : newStatus === 4 ? '已标记为不合适' : '已录用')
      } else {
        ElMessage.error((res && res.message) || '操作失败')
      }
    } else {
      const res = await updateApplicationStatus(app.id, newStatus)
      if (res && res.code === 200) {
        app.status = newStatus
        ElMessage.success(newStatus === 3 ? '已发送面试邀请' : newStatus === 4 ? '已标记为不合适' : '已录用')
      } else {
        ElMessage.error((res && res.message) || '操作失败')
      }
    }
    actionDialogVisible.value = false
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    actionSubmitting.value = false
  }
}

function viewApplicant(app: ApplicationInfo) {
  selectedApplication.value = app
  showResumeContent.value = false
  detailDialogVisible.value = true
}
</script>

<style scoped>
.application-manage-page {
  padding: 16px 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 16px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 4px 0;
}

.page-subtitle {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin: 0;
}

.filter-card {
  margin-bottom: 16px;
}

.filter-card :deep(.el-card__body) {
  padding: 12px 16px;
}

.table-card {
  margin-bottom: 16px;
}

.table-card :deep(.el-card__body) {
  padding: 12px 16px;
}

.applicant-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.applicant-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.applicant-name {
  font-weight: 500;
  color: var(--fg);
  font-size: 14px;
}

.applicant-phone {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.job-title {
  font-weight: 500;
  color: var(--fg);
  font-size: 14px;
  margin-bottom: 2px;
}

.company-name {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.action-btns {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}

.table-summary {
  padding: 12px 0 0 0;
  font-size: 13px;
  color: var(--fg-tertiary);
  text-align: right;
}

.detail-content {
  padding: 4px 0;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.detail-header-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.detail-header-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--fg);
}

.detail-header-phone {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.resume-content-section {
  margin-top: 12px;
  border: 1px solid var(--border, #ebeef5);
  border-radius: 6px;
  padding: 10px 14px;
}

.resume-content-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.resume-content-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--fg);
}

.resume-content-body {
  margin-top: 6px;
  border-top: 1px solid var(--border, #ebeef5);
  padding-top: 8px;
}

.resume-content-text {
  margin: 0;
  max-height: 280px;
  overflow: auto;
  background: var(--bg, #f5f7fa);
  padding: 10px 12px;
  border-radius: 4px;
  font-family: ui-sans-serif, system-ui, -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif;
  font-size: 13px;
  line-height: 1.65;
  color: var(--fg);
  white-space: pre-wrap;
  word-break: break-word;
}

.skill-chip {
  display: inline-block;
  padding: 2px 8px;
  background: var(--primary-light, #ecf5ff);
  color: var(--primary, #409eff);
  border-radius: 4px;
  font-size: 12px;
  margin-right: 6px;
  margin-bottom: 4px;
}

.note-section {
  margin-top: 12px;
  padding: 10px 12px;
  background: var(--bg-soft, #f5f7fa);
  border-radius: 6px;
}

.note-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--fg-secondary);
  margin-bottom: 4px;
}

.note-content {
  font-size: 13px;
  color: var(--fg);
}

/* 操作弹窗文本域禁止拉伸 */
.action-dialog-textarea :deep(.el-textarea__inner) {
  resize: none;
}

/* 操作弹窗缩放 */
.action-dialog .el-dialog__body {
  padding: 24px 32px;
}

.action-dialog .el-form-item {
  margin-bottom: 22px;
}

.action-dialog .el-form-item__label {
  font-size: 15px;
}

.action-dialog .el-textarea {
  font-size: 14px;
}
</style>
