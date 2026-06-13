<template>
  <div class="job-manage-page">
    <div class="jm-header">
      <div>
        <h2 class="jm-title">职位管理</h2>
        <p class="jm-desc">管理已发布的职位，编辑或调整职位状态</p>
      </div>
    </div>

    <!-- 统计 -->
    <div class="jm-stats">
      <div class="jm-stat-item">
        <span class="jm-stat-label">全部</span>
        <span class="jm-stat-value">{{ jobs.length }}</span>
      </div>
      <div class="jm-stat-item">
        <span class="jm-stat-label">招聘中</span>
        <span class="jm-stat-value">{{ publishedCount }}</span>
      </div>
      <div class="jm-stat-item">
        <span class="jm-stat-label">草稿</span>
        <span class="jm-stat-value">{{ draftCount }}</span>
      </div>
      <div class="jm-stat-item">
        <span class="jm-stat-label">已下架</span>
        <span class="jm-stat-value">{{ offlineCount }}</span>
      </div>
    </div>

    <!-- 职位列表 -->
    <div v-loading="loading" class="jm-job-list">
      <div v-for="job in jobs" :key="job.id" class="jm-job-card">
        <div class="jm-job-card-header">
          <div class="jm-job-card-title-row">
            <h3 class="jm-job-card-title">{{ job.title }}</h3>
            <el-tag :type="statusType(job.status)" size="small" effect="light">
              {{ statusLabel(job.status) }}
            </el-tag>
          </div>
          <span class="jm-job-card-salary">{{ formatSalary(job) }}</span>
        </div>

        <div class="jm-job-card-meta">
          <span v-if="job.experience" class="jm-meta-item">
            <el-icon><Briefcase /></el-icon>
            {{ job.experience }}
          </span>
          <span v-if="job.education" class="jm-meta-item">
            <el-icon><Reading /></el-icon>
            {{ job.education }}
          </span>
          <span v-if="job.location" class="jm-meta-item">
            <el-icon><Location /></el-icon>
            {{ job.location }}
          </span>
          <span v-if="job.createdAt" class="jm-meta-item">
            <el-icon><Clock /></el-icon>
            {{ job.createdAt.slice(0, 10) }}
          </span>
        </div>

        <div class="jm-job-card-skills" v-if="job.skills">
          <el-tag
            v-for="s in displaySkills(parseSkills(job.skills))"
            :key="s"
            size="small"
            effect="plain"
          >{{ s }}</el-tag>
          <el-tag v-if="parseSkills(job.skills).length > 3" size="small" type="info" effect="plain">
            +{{ parseSkills(job.skills).length - 3 }}
          </el-tag>
        </div>

        <div class="jm-job-card-footer">
          <div class="jm-job-card-stats">
            <span class="jm-stat-text">投递 {{ getApplicationCount(job.id) }}</span>
          </div>
          <div class="jm-job-card-actions">
            <el-button size="small" @click="goEdit(job)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              v-if="job.status === 1"
              size="small"
              @click="handleTakeDown(job)"
            >
              <el-icon><Download /></el-icon>
              下架
            </el-button>
            <el-button
              v-if="job.status === 0"
              size="small"
              type="success"
              @click="handlePublish(job)"
            >
              <el-icon><Upload /></el-icon>
              上架
            </el-button>
            <el-button size="small" type="danger" plain @click="handleDelete(job)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </div>
        </div>
      </div>

      <div v-if="!loading && jobs.length === 0" class="jm-empty">
        <el-empty description="暂无职位" :image-size="80">
          <el-button type="primary" size="small" @click="goPublish">发布第一个职位</el-button>
        </el-empty>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Briefcase, Reading, Location, Clock, Edit, Download, Upload, Delete } from '@element-plus/icons-vue'
import { getJobList, takeDownJob, publishExistingJob, deleteJob, getApplicationCountByJob, type Job } from '@/api/job'

const router = useRouter()
const loading = ref(false)
const jobs = ref<Job[]>([])
const employerId = ref(0)
const applicationCounts = ref<Record<number, number>>({})

const publishedCount = computed(() => jobs.value.filter(j => j.status === 1).length)
const draftCount = computed(() => jobs.value.filter(j => j.status === 2).length)
const offlineCount = computed(() => jobs.value.filter(j => j.status === 0).length)

function parseSkills(skills: string): string[] {
  try { return JSON.parse(skills) } catch { return skills.split(',').map(s => s.trim()).filter(Boolean) }
}

function displaySkills(skills: string[]): string[] {
  return skills.slice(0, 3)
}

function formatSalary(job: Job): string {
  if (job.salaryMin !== undefined && job.salaryMin !== null
      && job.salaryMax !== undefined && job.salaryMax !== null) {
    return `${job.salaryMin}K-${job.salaryMax}K`
  }
  if (job.salaryMin !== undefined && job.salaryMin !== null) {
    return `${job.salaryMin}K以上`
  }
  return '薪资面议'
}

function statusType(status: number): 'success' | 'info' | 'warning' | 'danger' {
  if (status === 1) return 'success'
  if (status === 2) return 'info'
  return 'danger'
}

function statusLabel(status: number): string {
  if (status === 1) return '招聘中'
  if (status === 2) return '草稿'
  return '已下架'
}

async function loadJobs() {
  if (!employerId.value) return
  loading.value = true
  try {
    const [jobRes, countRes] = await Promise.all([
      getJobList(employerId.value),
      getApplicationCountByJob(employerId.value)
    ])
    if (jobRes && jobRes.code === 200) jobs.value = (jobRes.data as any)?.list || []
    if (countRes && countRes.code === 200) applicationCounts.value = countRes.data || {}
  } catch (e: any) {
    ElMessage.error(e?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function getApplicationCount(jobId: number): number {
  return applicationCounts.value[jobId] || 0
}

function goPublish() {
  router.push('/employer/publish')
}

function goEdit(job: Job) {
  router.push({
    path: '/employer/publish',
    query: { edit: String(job.id) }
  })
}

async function handleTakeDown(job: Job) {
  try {
    const res = await takeDownJob(job.id)
    if (res && res.code === 200) {
      ElMessage.success('已下架')
      job.status = 0
    } else {
      ElMessage.error(res?.message || '操作失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '操作失败')
  }
}

async function handlePublish(job: Job) {
  try {
    const res = await publishExistingJob(job.id)
    if (res && res.code === 200) {
      ElMessage.success('已上架')
      job.status = 1
    } else {
      ElMessage.error(res?.message || '操作失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '操作失败')
  }
}

async function handleDelete(job: Job) {
  ElMessageBox.confirm(`确定删除「${job.title}」吗？`, '确认删除', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    try {
      const res = await deleteJob(job.id)
      if (res && res.code === 200) {
        ElMessage.success('已删除')
        jobs.value = jobs.value.filter(j => j.id !== job.id)
      } else {
        ElMessage.error(res?.message || '删除失败')
      }
    } catch (e: any) {
      ElMessage.error(e?.message || '删除失败')
    }
  }).catch(() => {})
}

onMounted(() => {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      employerId.value = storedUser.id || 0
    }
  } catch (e) {
    console.error('Failed to load employer info:', e)
  }
  loadJobs()
})
</script>

<style scoped>
.job-manage-page {
  padding: 20px 24px;
}

.jm-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.jm-title {
  font-size: 18px;
  font-weight: 700;
  margin: 0 0 2px;
  color: var(--fg);
}

.jm-desc {
  margin: 0;
  font-size: 13px;
  color: var(--fg-tertiary);
}

/* ===== Stats ===== */
.jm-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.jm-stat-item {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.jm-stat-label {
  font-size: 13px;
  color: var(--fg-secondary);
}

.jm-stat-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--fg);
}

/* ===== Job List ===== */
.jm-job-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 200px;
}

/* ===== Job Card ===== */
.jm-job-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 16px 20px;
  transition: all 0.2s ease;
}

.jm-job-card:hover {
  border-color: var(--primary);
  box-shadow: 0 2px 8px 0 rgba(0, 0, 0, 0.06);
}

.jm-job-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.jm-job-card-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.jm-job-card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--fg);
  margin: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.jm-job-card-salary {
  font-size: 15px;
  font-weight: 600;
  color: var(--primary);
  white-space: nowrap;
}

.jm-job-card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;
  font-size: 13px;
  color: var(--fg-secondary);
}

.jm-meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.jm-meta-item .el-icon {
  font-size: 14px;
}

.jm-job-card-skills {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.jm-job-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--border-light, #f0f0f0);
}

.jm-job-card-stats {
  display: flex;
  gap: 16px;
}

.jm-stat-text {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.jm-job-card-actions {
  display: flex;
  gap: 8px;
}

.jm-empty {
  padding: 40px 0;
}
</style>
