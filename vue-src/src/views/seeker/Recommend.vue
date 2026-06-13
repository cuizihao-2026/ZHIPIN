<template>
  <div class="job-recommend">
    <!-- Page Header -->
    <div class="page-header">
      <h1 class="page-title">智能职位推荐</h1>
      <p class="page-subtitle">基于您的简历，为您推荐以下职位</p>
    </div>

    <!-- Empty State (no resume) -->
    <el-card v-if="!hasResume && !loading" class="empty-card" shadow="never">
      <el-empty description="请先上传简历以获取职位推荐">
        <el-button type="primary" @click="router.push('/seeker/resume')">
          立即上传简历
        </el-button>
      </el-empty>
    </el-card>

    <!-- Main Content -->
    <template v-if="hasResume">
      <!-- Filter/Sort Bar -->
      <el-card class="filter-card" shadow="never">
        <el-row :gutter="16" align="middle" type="flex">
          <el-col :xs="24" :sm="8" :md="6">
            <el-select v-model="sortBy" placeholder="排序方式" style="width: 100%">
              <el-option label="匹配度排序" value="match"></el-option>
              <el-option label="薪资排序" value="salary"></el-option>
              <el-option label="发布时间" value="date"></el-option>
            </el-select>
          </el-col>
          <el-col :xs="24" :sm="8" :md="8">
            <el-input
              v-model="searchQuery"
              placeholder="搜索职位、公司或技能"
              clearable
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </el-col>
        </el-row>
      </el-card>

      <!-- Loading -->
      <el-card v-if="loading" class="loading-card" shadow="never">
        <el-skeleton :rows="4" animated />
      </el-card>

      <!-- Job List -->
      <div v-else class="job-list">
        <el-card
          v-for="job in filteredJobs"
          :key="job.id"
          class="job-card"
          shadow="hover"
        >
          <div class="job-card-body">
            <!-- Job Info -->
            <div class="job-info">
              <div class="job-header">
                <h3 class="job-title">{{ job.title }}</h3>
                <span class="job-salary">{{ formatSalary(job) }}</span>
              </div>
              <div class="job-company">
                <el-icon><OfficeBuilding /></el-icon>
                {{ job.companyName || '未知企业' }}
                <el-divider direction="vertical"></el-divider>
                <el-icon><Location /></el-icon>
                {{ job.location || '-' }}
              </div>
              <div class="job-tags">
                <el-tag
                  v-for="(tag, tagIdx) in parseSkills(job.skills)"
                  :key="tagIdx"
                  size="small"
                  effect="plain"
                  class="job-tag"
                >
                  {{ tag }}
                </el-tag>
              </div>
              <div class="job-date">
                发布于 {{ formatDate(job.createdAt) }}
              </div>
            </div>

            <!-- Match Score -->
            <div class="match-section">
              <div class="match-circular">
                <el-progress
                  type="circle"
                  :percentage="job.matchScore"
                  :width="64"
                  :stroke-width="5"
                  :color="getMatchColor(job.matchScore)"
                ></el-progress>
              </div>
              <div class="match-label">匹配度</div>
              <div class="match-bar">
                <el-progress
                  :percentage="job.matchScore"
                  :stroke-width="8"
                  :show-text="false"
                  :color="getMatchColor(job.matchScore)"
                ></el-progress>
              </div>
            </div>

            <!-- Actions -->
            <div class="job-actions">
              <el-button
                v-if="!isApplied(job.id)"
                type="primary"
                @click="applyJob(job)"
              >
                申请职位
              </el-button>
              <el-button
                v-else
                type="info"
                disabled
              >
                已申请
              </el-button>
              <el-button link @click="viewDetail(job)">查看详情</el-button>
            </div>
          </div>
        </el-card>

        <!-- No Results -->
        <el-empty
          v-if="filteredJobs.length === 0"
          description="暂无匹配的职位推荐"
        ></el-empty>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, OfficeBuilding, Location } from '@element-plus/icons-vue'
import {
  recommendJobs,
  type JobWithMatch,
} from '@/api/job'
import { getResumeList as _getResumeList } from '@/api/resume'
import { applyForJob, checkApplied } from '@/api/application'

interface RecommendJob extends JobWithMatch {
  applied?: boolean
}

const router = useRouter()

const hasResume = ref(false)
const sortBy = ref('match')
const searchQuery = ref('')
const loading = ref(false)
const jobs = ref<RecommendJob[]>([])
const appliedJobIds = ref<Set<number>>(new Set())

function getCurrentJobseekerId(): number | null {
  try {
    const stored = localStorage.getItem('zhipin_user')
    if (stored) {
      const user = JSON.parse(stored)
      return user.id || user.userId || null
    }
  } catch (e) {
    console.error('获取用户ID失败:', e)
  }
  return null
}

onMounted(async () => {
  const jobseekerId = getCurrentJobseekerId()
  if (!jobseekerId) {
    ElMessage.warning('请先登录')
    return
  }

  loading.value = true
  try {
    // 1. 检查是否有简历
    const resumeRes = await _getResumeList(jobseekerId)
    hasResume.value = !!(resumeRes?.data && resumeRes.data.length > 0)

    if (!hasResume.value) {
      return
    }

    // 2. 获取推荐职位
    const recommendRes = await recommendJobs(jobseekerId, 20)
    if (recommendRes?.data) {
      jobs.value = recommendRes.data.map(j => ({ ...j, applied: false }))

      // 3. 批量检查已申请状态
      for (const job of jobs.value) {
        try {
          const checkRes = await checkApplied(jobseekerId, job.id)
          if (checkRes?.data) {
            appliedJobIds.value.add(job.id)
          }
        } catch (e) {
          // ignore
        }
      }
    }
  } catch (e) {
    console.error('加载推荐数据失败:', e)
    ElMessage.error('加载推荐数据失败')
  } finally {
    loading.value = false
  }
})

const filteredJobs = computed(() => {
  let result = [...jobs.value]

  // Search filter
  if (searchQuery.value.trim()) {
    const query = searchQuery.value.trim().toLowerCase()
    result = result.filter(job =>
      (job.title || '').toLowerCase().includes(query) ||
      (job.companyName || '').toLowerCase().includes(query) ||
      parseSkills(job.skills).some(tag => tag.toLowerCase().includes(query))
    )
  }

  // Sort
  if (sortBy.value === 'match') {
    result.sort((a, b) => b.matchScore - a.matchScore)
  } else if (sortBy.value === 'salary') {
    result.sort((a, b) => {
      const salaryA = (a.salaryMax || 0) - (a.salaryMin || 0)
      const salaryB = (b.salaryMax || 0) - (b.salaryMin || 0)
      return salaryB - salaryA
    })
  } else if (sortBy.value === 'date') {
    result.sort((a, b) => {
      const ta = new Date(a.createdAt || '').getTime()
      const tb = new Date(b.createdAt || '').getTime()
      return tb - ta
    })
  }

  return result
})

function getMatchColor(score: number): string {
  if (score >= 80) return '#67c23a'
  if (score >= 60) return '#e6a23c'
  if (score >= 40) return 'var(--danger)'
  return 'var(--fg-tertiary)'
}

function parseSkills(skillsStr?: string): string[] {
  if (!skillsStr) return []
  const trimmed = skillsStr.trim()
  if (trimmed.startsWith('[') && trimmed.endsWith(']')) {
    try {
      const raw = JSON.parse(trimmed)
      if (Array.isArray(raw)) {
        return raw.map(s => String(s)).filter(Boolean)
      }
    } catch {
    }
  }
  return trimmed.split(/[,，、;；\s]+/).filter(Boolean)
}

function formatSalary(job: RecommendJob): string {
  if (job.salaryMin && job.salaryMax) {
    return `${job.salaryMin}K-${job.salaryMax}K`
  }
  if (job.salaryMin) return `${job.salaryMin}K 起`
  if (job.salaryMax) return `最高 ${job.salaryMax}K`
  return '面议'
}

function formatDate(dateStr?: string): string {
  if (!dateStr) return '-'
  try {
    const d = new Date(dateStr)
    if (isNaN(d.getTime())) return dateStr.substring(0, 10)
    const year = d.getFullYear()
    const month = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
  } catch {
    return '-'
  }
}

function isApplied(jobId: number): boolean {
  return appliedJobIds.value.has(jobId)
}

async function applyJob(job: RecommendJob) {
  const jobseekerId = getCurrentJobseekerId()
  if (!jobseekerId) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    await ElMessageBox.confirm('确定申请该职位吗？', '申请确认', {
      confirmButtonText: '确定申请',
      cancelButtonText: '取消',
      type: 'info'
    })

    const res = await applyForJob({
      jobseekerId,
      jobId: job.id
    })

    if (res?.code === 200 || res?.code === 0) {
      appliedJobIds.value.add(job.id)
      ElMessage.success('申请成功！')
    } else {
      ElMessage.error(res?.message || '申请失败')
    }
  } catch (e: any) {
    if (e !== 'cancel') {
      console.error('申请失败:', e)
      ElMessage.error(e?.message || '申请失败')
    }
  }
}

function viewDetail(job: RecommendJob) {
  router.push(`/seeker/job/${job.id}`)
}
</script>

<style scoped>
.job-recommend {
  padding: 24px;
}

.page-header {
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 8px 0;
}

.page-subtitle {
  font-size: 14px;
  color: var(--fg-tertiary);
  margin: 0;
}

.empty-card {
  margin-bottom: 24px;
}

.empty-card :deep(.el-card__body) {
  padding: 60px 20px;
}

.filter-card {
  margin-bottom: 24px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.loading-card {
  margin-bottom: 24px;
}

.job-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.job-card {
  transition: transform 0.2s ease;
}

.job-card:hover {
  transform: translateY(-2px);
}

.job-card-body {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.job-info {
  flex: 1;
  min-width: 0;
}

.job-header {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.job-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--fg);
  margin: 0;
}

.job-salary {
  font-size: 18px;
  font-weight: 600;
  color: var(--danger);
}

.job-company {
  font-size: 14px;
  color: var(--fg-secondary);
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.job-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.job-tag {
  margin: 0;
}

.job-date {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.match-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  width: 120px;
}

.match-circular {
  display: flex;
  justify-content: center;
}

.match-label {
  font-size: 12px;
  color: var(--fg-tertiary);
}

.match-bar {
  width: 100%;
}

.job-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  min-width: 100px;
}

.job-actions .el-button {
  width: 100%;
}

@media (max-width: 768px) {
  .job-card-body {
    flex-direction: column;
  }

  .match-section {
    flex-direction: row;
    width: 100%;
    justify-content: flex-start;
  }

  .match-bar {
    flex: 1;
  }

  .job-actions {
    flex-direction: row;
    width: 100%;
  }
}
</style>
