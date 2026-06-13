<template>
  <div class="application-history">
    <div class="page-header">
      <h1 class="page-title">我的投递</h1>
      <p class="page-subtitle">共 {{ applications.length }} 条投递记录</p>
    </div>

    <el-card class="filter-card" shadow="never">
      <el-row :gutter="16" type="flex" align="middle">
        <el-col :xs="24" :sm="8" :md="6">
          <el-input
            v-model="searchQuery"
            placeholder="搜索职位或企业"
            clearable
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </el-col>
        <el-col :xs="24" :sm="16" :md="18">
          <el-tabs v-model="activeTab">
            <el-tab-pane :label="`全部 (${applications.length})`" :name="0"></el-tab-pane>
            <el-tab-pane v-if="tabCounts[1]" :label="`待查看 (${tabCounts[1]})`" :name="1"></el-tab-pane>
            <el-tab-pane v-if="tabCounts[2]" :label="`已查看 (${tabCounts[2]})`" :name="2"></el-tab-pane>
            <el-tab-pane v-if="tabCounts[3]" :label="`面试邀请 (${tabCounts[3]})`" :name="3"></el-tab-pane>
            <el-tab-pane v-if="tabCounts[4]" :label="`不合适 (${tabCounts[4]})`" :name="4"></el-tab-pane>
            <el-tab-pane v-if="tabCounts[5]" :label="`已录用 (${tabCounts[5]})`" :name="5"></el-tab-pane>
            <el-tab-pane v-if="tabCounts[6]" :label="`已取消 (${tabCounts[6]})`" :name="6"></el-tab-pane>
          </el-tabs>
        </el-col>
      </el-row>
    </el-card>

    <el-card v-loading="loading" class="table-card" shadow="never">
      <el-table :data="filteredApplications" style="width: 100%" stripe>
        <el-table-column label="职位" min-width="220">
          <template #default="{ row }">
            <div class="job-cell">
              <span class="job-title">{{ row.jobTitle }}</span>
              <span class="job-company">{{ row.companyName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="薪资" width="120">
          <template #default="{ row }">
            <span class="salary-text">{{ formatSalary(row as ApplicationInfo) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="工作地点" width="140">
          <template #default="{ row }">
            <span>{{ row.jobLocation || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="投递时间" width="170">
          <template #default="{ row }">
            <span>{{ formatDate(row.createdAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small" effect="light">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注/面试安排" min-width="200">
          <template #default="{ row }">
            <div v-if="row.employerNote || row.interviewTime" class="note-cell">
              <div v-if="row.employerNote" class="note-text">{{ row.employerNote }}</div>
              <div v-if="row.interviewTime" class="note-time">
                <el-icon :size="14"><Clock /></el-icon>
                {{ formatDate(row.interviewTime) }}
              </div>
            </div>
            <span v-else class="note-empty">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 3"
              link
              size="small"
              type="success"
              @click="showEmployerContact(row as ApplicationInfo)"
            >
              查看联系方式
            </el-button>
            <el-button
              v-if="row.status === 1 || row.status === 2 || row.status === 3"
              link
              size="small"
              @click="handleCancel(row as ApplicationInfo)"
            >
              取消投递
            </el-button>
            <el-button
              link
              size="small"
              style="color: #f56c6c;"
              @click="handleDelete(row as ApplicationInfo)"
            >
              删除记录
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="filteredApplications.length === 0 && !loading"
        description="暂无投递记录"
      >
        <template #description>
          <div>暂无投递记录，去<a href="#/seeker/job-search" style="color: var(--primary);">职位搜索</a>投递心仪的职位吧</div>
        </template>
      </el-empty>
    </el-card>

    <!-- 联系方式弹窗 -->
    <el-dialog v-model="contactDialogVisible" title="企业联系方式" width="420px" destroy-on-close>
      <div v-if="contactLoading" style="text-align: center; padding: 20px;">加载中...</div>
      <div v-else-if="employerContact" class="contact-info">
        <div class="contact-row">
          <span class="contact-label">企业名称</span>
          <span class="contact-value">{{ employerContact.companyName }}</span>
        </div>
        <div class="contact-row" v-if="employerContact.contactName">
          <span class="contact-label">联系人</span>
          <span class="contact-value">{{ employerContact.contactName }}</span>
        </div>
        <div class="contact-row" v-if="employerContact.phone">
          <span class="contact-label">联系电话</span>
          <span class="contact-value">{{ employerContact.phone }}</span>
        </div>
        <div class="contact-row" v-if="employerContact.email">
          <span class="contact-label">电子邮箱</span>
          <span class="contact-value">{{ employerContact.email }}</span>
        </div>
        <div class="contact-row" v-if="employerContact.address">
          <span class="contact-label">公司地址</span>
          <span class="contact-value">{{ employerContact.address }}</span>
        </div>
        <div class="contact-row" v-if="employerContact.industry">
          <span class="contact-label">所属行业</span>
          <span class="contact-value">{{ employerContact.industry }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Clock } from '@element-plus/icons-vue'
import {
  getApplicationsByJobseeker,
  updateApplicationStatus,
  deleteApplication,
  getStatusLabel,
  getStatusType,
  getEmployerContact,
  type ApplicationInfo,
  type EmployerContact
} from '@/api/application'

const searchQuery = ref('')
const activeTab = ref<number>(0)
const applications = ref<ApplicationInfo[]>([])
const loading = ref(false)
const contactDialogVisible = ref(false)
const contactLoading = ref(false)
const employerContact = ref<EmployerContact | null>(null)

function getCurrentJobseekerId(): number | null {
  try {
    const stored = localStorage.getItem('zhipin_user')
    if (!stored) return null
    const user = JSON.parse(stored)
    return user.id || user.userId || null
  } catch {
    return null
  }
}

async function loadApplications() {
  const jobseekerId = getCurrentJobseekerId()
  if (!jobseekerId) {
    ElMessage.warning('请先登录')
    return
  }
  loading.value = true
  try {
    const res = await getApplicationsByJobseeker(jobseekerId)
    if (res && res.code === 200) {
      applications.value = (res.data as any)?.list || []
    } else {
      applications.value = []
    }
  } catch (e) {
    console.error('加载投递记录失败:', e)
    applications.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadApplications()
})

const filteredApplications = computed(() => {
  let result = [...applications.value]

  if (activeTab.value > 0) {
    result = result.filter(app => app.status === activeTab.value)
  }

  if (searchQuery.value.trim()) {
    const q = searchQuery.value.trim().toLowerCase()
    result = result.filter(app =>
      (app.jobTitle || '').toLowerCase().includes(q) ||
      (app.companyName || '').toLowerCase().includes(q)
    )
  }

  return result
})

const tabCounts = computed(() => {
  const counts: Record<number, number> = {}
  applications.value.forEach(app => {
    counts[app.status] = (counts[app.status] || 0) + 1
  })
  return counts
})

function formatDate(dateStr?: string): string {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function formatSalary(app: ApplicationInfo): string {
  if (app.jobSalaryMin && app.jobSalaryMax) {
    return `${app.jobSalaryMin}K-${app.jobSalaryMax}K`
  }
  if (app.jobSalaryMin) return `${app.jobSalaryMin}K以上`
  return '薪资面议'
}

async function handleCancel(app: ApplicationInfo) {
  try {
    await ElMessageBox.confirm(`确定要取消投递「${app.jobTitle}」吗？`, '取消投递', {
      confirmButtonText: '确定',
      cancelButtonText: '返回',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    const res = await updateApplicationStatus(app.id, 6)
    if (res && res.code === 200) {
      app.status = 6
      ElMessage.success('已取消投递')
    } else {
      ElMessage.error((res && res.message) || '操作失败')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  }
}

async function handleDelete(app: ApplicationInfo) {
  try {
    await ElMessageBox.confirm(`确定要删除「${app.jobTitle}」的投递记录吗？`, '删除记录', {
      confirmButtonText: '删除',
      cancelButtonText: '返回',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    const res = await deleteApplication(app.id)
    if (res && res.code === 200) {
      applications.value = applications.value.filter(a => a.id !== app.id)
      ElMessage.success('已删除')
    } else {
      ElMessage.error((res && res.message) || '删除失败')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '删除失败')
  }
}

async function showEmployerContact(app: ApplicationInfo) {
  contactDialogVisible.value = true
  contactLoading.value = true
  employerContact.value = null
  try {
    const res = await getEmployerContact(app.id)
    if (res?.code === 200) {
      employerContact.value = res.data
    } else {
      ElMessage.error(res?.message || '获取联系方式失败')
      contactDialogVisible.value = false
    }
  } catch {
    ElMessage.error('网络异常')
    contactDialogVisible.value = false
  } finally {
    contactLoading.value = false
  }
}
</script>

<style scoped>
.application-history {
  padding: 24px;
}

.page-header {
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 6px 0;
}

.page-subtitle {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin: 0;
}

.filter-card {
  margin-bottom: 24px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.filter-card :deep(.el-tabs) {
  margin-bottom: 0;
}

.filter-card :deep(.el-tabs__header) {
  margin-bottom: 0;
}

.table-card {
  margin-bottom: 24px;
}

.job-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.job-title {
  font-weight: 500;
  color: var(--fg);
  font-size: 14px;
}

.job-company {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.salary-text {
  color: var(--primary);
  font-weight: 500;
}

.contact-info {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.contact-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.contact-label {
  font-size: 13px;
  color: var(--fg-tertiary);
  min-width: 70px;
  flex-shrink: 0;
}

.contact-value {
  font-size: 14px;
  color: var(--fg);
  font-weight: 500;
}

.note-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.note-text {
  font-size: 13px;
  color: var(--fg-secondary);
  line-height: 1.5;
}

.note-time {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--primary);
}

.note-empty {
  color: var(--fg-tertiary);
  font-size: 13px;
}
</style>
