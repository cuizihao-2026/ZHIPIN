<template>
  <div class="job-detail">
    <!-- 返回 + 标题 -->
    <div class="detail-header">
      <el-button link @click="router.back()">
        <el-icon><ArrowLeft /></el-icon>
        返回列表
      </el-button>
    </div>

    <el-skeleton v-if="loading" :rows="6" animated class="skeleton-area" />

    <template v-else-if="job">
      <!-- 职位信息 -->
      <el-card class="job-card" shadow="never">
        <div class="job-main">
          <div class="job-title-row">
            <h1 class="job-title">{{ job.title }}</h1>
            <span class="job-salary">{{ formatSalary }}</span>
          </div>

          <div class="job-meta">
            <span class="meta-item" v-if="job.location">
              <el-icon><Location /></el-icon>
              {{ job.location }}
            </span>
            <span class="meta-item" v-if="job.experience">
              <el-icon><Briefcase /></el-icon>
              {{ job.experience }}
            </span>
            <span class="meta-item" v-if="job.education">
              <el-icon><Reading /></el-icon>
              {{ job.education }}
            </span>
            <span class="meta-item" v-if="job.createdAt">
              <el-icon><Clock /></el-icon>
              发布于 {{ formatDate(job.createdAt) }}
            </span>
          </div>

          <div class="skill-tags" v-if="skillList.length > 0">
            <el-tag
              v-for="(skill, idx) in skillList"
              :key="idx"
              class="skill-tag"
              effect="plain"
              size="large"
            >
              {{ skill }}
            </el-tag>
          </div>

          <div class="apply-section" v-if="hasResume">
            <div class="match-score-box" v-if="matchScore !== null">
              <div class="match-label">技能匹配度</div>
              <el-progress
                :percentage="matchScore"
                :color="matchColor"
                :stroke-width="10"
              />
            </div>
            <el-button
              type="primary"
              size="large"
              :disabled="applied"
              @click="handleApply"
            >
              <el-icon><Promotion /></el-icon>
              {{ applied ? '已申请' : '立即申请' }}
            </el-button>
          </div>

          <div class="apply-section apply-section--warn" v-else>
            <el-alert
              type="warning"
              :closable="false"
              title="请先完善简历后申请该职位"
            />
            <el-button size="large" @click="router.push('/seeker/resume')">
              去完善简历
            </el-button>
          </div>
        </div>
      </el-card>

      <!-- 职位描述 -->
      <el-card class="section-card" shadow="never" v-if="job.description">
        <template #header>
          <div class="section-title">
            <el-icon><Document /></el-icon>
            职位描述
          </div>
        </template>
        <div class="job-description" v-html="renderDescription(job.description)"></div>
      </el-card>

      <!-- 企业信息 -->
      <el-card class="section-card" shadow="never" v-if="employer">
        <template #header>
          <div class="section-title">
            <el-icon><OfficeBuilding /></el-icon>
            企业信息
          </div>
        </template>

        <div class="employer-info">
          <div class="employer-logo" v-if="employer.logo">
            <img :src="employer.logo" alt="企业Logo" class="logo-img" />
          </div>
          <div class="employer-logo employer-logo--placeholder" v-else>
            <el-icon><OfficeBuilding /></el-icon>
          </div>

          <div class="employer-detail">
            <h3 class="employer-name">{{ employer.companyName || '-' }}</h3>

            <div class="employer-meta">
              <span v-if="employer.industry" class="meta-chip">
                <el-icon><TrendCharts /></el-icon>
                {{ employer.industry }}
              </span>
              <span v-if="employer.scale" class="meta-chip">
                <el-icon><User /></el-icon>
                {{ employer.scale }}
              </span>
              <span v-if="employer.city" class="meta-chip">
                <el-icon><Location /></el-icon>
                {{ employer.city }}
              </span>
            </div>

            <div class="employer-contact" v-if="employer.address || employer.website">
              <div v-if="employer.address" class="contact-row">
                <el-icon><LocationFilled /></el-icon>
                <span>{{ employer.address }}</span>
              </div>
              <div v-if="employer.website" class="contact-row">
                <el-icon><Link /></el-icon>
                <a :href="employer.website" target="_blank" rel="noopener">{{ employer.website }}</a>
              </div>
            </div>

            <div class="employer-desc" v-if="employer.description">
              <div class="desc-label">企业介绍</div>
              <p>{{ employer.description }}</p>
            </div>
          </div>
        </div>
      </el-card>
    </template>

    <el-empty v-else description="职位不存在或已下线" class="empty-area" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  Location,
  Briefcase,
  Reading,
  Clock,
  Promotion,
  Document,
  OfficeBuilding,
  TrendCharts,
  User,
  LocationFilled,
  Link
} from '@element-plus/icons-vue'
import { getJobDetail, type Job, getJobMatchScore } from '@/api/job'
import { getEmployerById, type Employer } from '@/api/employer'
import { applyForJob, checkApplied } from '@/api/application'
import { getResumeList as _getResumeList } from '@/api/resume'

const route = useRoute()
const router = useRouter()

const job = ref<Job | null>(null)
const employer = ref<Employer | null>(null)
const loading = ref(false)
const matchScore = ref<number | null>(null)
const applied = ref(false)
const hasResume = ref(false)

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

function parseSkills(skillsStr?: string): string[] {
  if (!skillsStr) return []
  const trimmed = skillsStr.trim()
  if (trimmed.startsWith('[') && trimmed.endsWith(']')) {
    try {
      const raw = JSON.parse(trimmed)
      if (Array.isArray(raw)) {
        return raw.map((s: any) => String(s)).filter(Boolean)
      }
    } catch {
    }
  }
  return trimmed.split(/[,，、;；\s]+/).filter(Boolean)
}

const skillList = computed(() => parseSkills(job.value?.skills))

const formatSalary = computed(() => {
  const j = job.value
  if (!j) return '面议'
  if (j.salaryMin && j.salaryMax) return `${j.salaryMin}K - ${j.salaryMax}K`
  if (j.salaryMin) return `${j.salaryMin}K 起`
  if (j.salaryMax) return `最高 ${j.salaryMax}K`
  return '面议'
})

const matchColor = computed(() => {
  const s = matchScore.value
  if (s === null) return '#409eff'
  if (s >= 80) return '#67c23a'
  if (s >= 60) return '#e6a23c'
  if (s >= 40) return '#f56c6c'
  return '#909399'
})

function formatDate(dateStr?: string): string {
  if (!dateStr) return '-'
  try {
    const d = new Date(dateStr)
    if (isNaN(d.getTime())) return dateStr.substring(0, 10)
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  } catch {
    return '-'
  }
}

function renderDescription(text: string): string {
  return text
    .replace(/\n/g, '<br/>')
    .replace(/\s{2,}/g, '&nbsp;&nbsp;')
}

async function handleApply() {
  const jobseekerId = getCurrentJobseekerId()
  if (!jobseekerId) {
    ElMessage.warning('请先登录')
    return
  }
  if (!job.value) return

  try {
    await ElMessageBox.confirm('确定申请该职位吗？', '申请确认', {
      confirmButtonText: '确定申请',
      cancelButtonText: '取消',
      type: 'info'
    })
    const res = await applyForJob({
      jobseekerId,
      jobId: job.value.id
    })
    if (res?.code === 200 || res?.code === 0) {
      applied.value = true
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

onMounted(async () => {
  const idParam = route.params.id
  const jobId = Number(idParam)
  if (!jobId || isNaN(jobId)) {
    ElMessage.error('无效的职位ID')
    return
  }

  loading.value = true
  try {
    // 并行加载职位和企业信息
    const jobRes = await getJobDetail(jobId)
    if (jobRes?.code === 200 && jobRes.data) {
      job.value = jobRes.data

      // 加载企业信息
      if (job.value.employerId) {
        try {
          const empRes = await getEmployerById(job.value.employerId)
          if (empRes?.code === 200) {
            employer.value = empRes.data
          }
        } catch (e) {
          console.warn('加载企业信息失败:', e)
        }
      }
    } else {
      ElMessage.error(jobRes?.message || '职位不存在')
    }

    const jobseekerId = getCurrentJobseekerId()
    if (jobseekerId) {
      // 检查简历
      try {
        const resumeRes = await _getResumeList(jobseekerId)
        hasResume.value = !!(resumeRes?.data && resumeRes.data.length > 0)
      } catch (e) {
        hasResume.value = false
      }

      // 匹配度
      if (hasResume.value) {
        try {
          const scoreRes = await getJobMatchScore(jobId, jobseekerId)
          if (scoreRes?.code === 200 && scoreRes.data) {
            matchScore.value = scoreRes.data.matchScore
          }
        } catch (e) {
          console.warn('计算匹配度失败:', e)
        }
      }

      // 是否已申请
      try {
        const checkRes = await checkApplied(jobseekerId, jobId)
        if (checkRes?.code === 200 && checkRes.data) {
          applied.value = true
        }
      } catch (e) {
        // ignore
      }
    }
  } catch (e) {
    console.error('加载职位详情失败:', e)
    ElMessage.error('加载职位详情失败')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.job-detail {
  max-width: 1200px;
  margin: 0 auto;
  padding: 16px 20px;
}

.detail-header {
  margin-bottom: 16px;
}

.skeleton-area {
  margin-bottom: 16px;
}

.job-card {
  margin-bottom: 16px;
}

.job-card :deep(.el-card__body) {
  padding: 20px 24px;
}

.job-main {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.job-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
}

.job-title {
  font-size: 24px;
  font-weight: 700;
  color: var(--fg);
  margin: 0;
}

.job-salary {
  font-size: 22px;
  font-weight: 700;
  color: var(--danger);
}

.job-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  font-size: 14px;
  color: var(--fg-secondary);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.skill-tag {
  font-size: 14px;
}

.apply-section {
  display: flex;
  align-items: center;
  gap: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}

.apply-section--warn {
  flex-direction: column;
  align-items: stretch;
}

.match-score-box {
  flex: 1;
  min-width: 280px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.match-label {
  font-size: 14px;
  color: var(--fg-secondary);
  white-space: nowrap;
}

.match-score-box :deep(.el-progress) {
  flex: 1;
  min-width: 200px;
}

.section-card {
  margin-bottom: 16px;
}

.section-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--fg);
}

.job-description {
  font-size: 14px;
  line-height: 1.8;
  color: var(--fg);
  white-space: pre-wrap;
  word-break: break-word;
}

.employer-info {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.employer-logo {
  flex-shrink: 0;
  width: 120px;
  height: 120px;
  border-radius: 8px;
  background: var(--bg-soft);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.logo-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.employer-logo--placeholder {
  color: var(--fg-tertiary);
  font-size: 48px;
}

.employer-detail {
  flex: 1;
  min-width: 0;
}

.employer-name {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 12px 0;
  color: var(--fg);
}

.employer-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  background: var(--bg-soft);
  border-radius: 16px;
  font-size: 13px;
  color: var(--fg-secondary);
}

.employer-contact {
  margin-bottom: 16px;
  font-size: 14px;
  color: var(--fg-secondary);
}

.contact-row {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-bottom: 6px;
}

.contact-row a {
  color: var(--primary);
  text-decoration: none;
}

.contact-row a:hover {
  text-decoration: underline;
}

.employer-desc {
  font-size: 14px;
  color: var(--fg);
  line-height: 1.7;
}

.desc-label {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin-bottom: 6px;
}

.employer-desc p {
  margin: 0;
  white-space: pre-wrap;
}

.empty-area {
  padding: 60px 20px;
}

@media (max-width: 768px) {
  .job-detail {
    padding: 16px;
  }

  .job-card :deep(.el-card__body) {
    padding: 20px;
  }

  .employer-info {
    flex-direction: column;
    align-items: center;
  }

  .apply-section {
    flex-direction: column;
    align-items: stretch;
  }

  .match-score-box {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
