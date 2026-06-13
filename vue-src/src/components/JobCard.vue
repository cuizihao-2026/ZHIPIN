<template>
  <div class="job-card" :class="{ 'is-applied': applied }" @click="handleCardClick">
    <div class="job-card-header">
      <h3 class="job-card-title">{{ job.title }}</h3>
      <span class="job-card-salary">{{ formattedSalary }}</span>
    </div>

    <div class="job-card-sub">
      <span class="company-name">
        <el-icon><OfficeBuilding /></el-icon>
        {{ displayCompany }}
      </span>
      <span v-if="job.companyScale" class="company-scale">{{ job.companyScale }}</span>
    </div>

    <div class="job-card-meta">
      <span v-if="job.experience" class="meta-item">
        <el-icon><Briefcase /></el-icon>
        {{ job.experience }}
      </span>
      <span v-if="job.location" class="meta-item">
        <el-icon><Location /></el-icon>
        {{ job.location }}
      </span>
      <span v-if="hasPostedTime" class="meta-item">
        <el-icon><Clock /></el-icon>
        {{ postedTimeText }}
      </span>
    </div>

    <div class="job-card-footer">
      <div class="job-card-tags" v-if="displaySkills.length > 0">
        <span class="skill-tag" v-for="(skill, index) in displaySkills" :key="index">{{ skill }}</span>
        <span class="skill-tag skill-tag--more" v-if="remainingSkillsCount > 0">+{{ remainingSkillsCount }}</span>
      </div>
      <div class="job-card-actions">
        <div v-if="matchScore !== undefined && matchScore !== null" class="match-score">
          <el-progress
            :percentage="matchScore"
            :stroke-width="4"
            :show-text="true"
            :color="matchColor"
            style="width: 80px;"
          />
        </div>
        <el-button size="small" @click.stop="handleViewDetail">
          <el-icon><View /></el-icon>
          查看详情
        </el-button>
        <el-button
          :type="applied ? 'info' : 'primary'"
          :disabled="applied"
          size="small"
          @click.stop="handleApply"
        >
          <el-icon v-if="applied"><Check /></el-icon>
          <el-icon v-else><Promotion /></el-icon>
          {{ applied ? '已申请' : '立即申请' }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Briefcase, Location, Clock, Check, Promotion, OfficeBuilding, View } from '@element-plus/icons-vue'
import type { Job } from '@/api/job'

const props = withDefaults(defineProps<{
  job: Job
  applied?: boolean
  matchScore?: number | null
}>(), {
  applied: false,
  matchScore: null
})

const emit = defineEmits<{
  click: [job: Job]
  apply: [job: Job]
}>()

const router = useRouter()

const displayCompany = computed(() => {
  return props.job.companyName || '未填写公司'
})

const formattedSalary = computed(() => {
  if (props.job.salaryMin !== undefined && props.job.salaryMin !== null
      && props.job.salaryMax !== undefined && props.job.salaryMax !== null) {
    return props.job.salaryMin + 'K-' + props.job.salaryMax + 'K'
  }
  if (props.job.salaryMin !== undefined && props.job.salaryMin !== null) {
    return props.job.salaryMin + 'K以上'
  }
  return '薪资面议'
})

const hasPostedTime = computed(() => {
  return !!props.job.createdAt
})

const postedTimeText = computed(() => {
  if (!props.job.createdAt) return ''
  const created = new Date(props.job.createdAt)
  const now = new Date()
  const diffMs = now.getTime() - created.getTime()
  const days = Math.floor(diffMs / (1000 * 60 * 60 * 24))
  if (days <= 0) return '今天发布'
  if (days === 1) return '昨天发布'
  if (days <= 7) return days + '天前发布'
  if (days <= 30) return Math.floor(days / 7) + '周前发布'
  return Math.floor(days / 30) + '个月前发布'
})

const skillsArray = computed(() => {
  if (!props.job.skills) return []
  if (Array.isArray(props.job.skills)) return props.job.skills
  const strVal = String(props.job.skills)
  if (strVal.startsWith('[')) {
    try {
      const raw = JSON.parse(strVal)
      if (Array.isArray(raw)) {
        return raw.map((s: any) => String(s)).filter(Boolean)
      }
    } catch {
    }
  }
  return strVal.split(/[,，、;；]/).map(s => s.trim()).filter(Boolean)
})

const displaySkills = computed(() => {
  return skillsArray.value.slice(0, 5)
})

const remainingSkillsCount = computed(() => {
  return Math.max(0, skillsArray.value.length - 5)
})

const matchColor = computed(() => {
  if (props.matchScore === null || props.matchScore === undefined) return '#409eff'
  if (props.matchScore >= 80) return '#67c23a'
  if (props.matchScore >= 60) return '#e6a23c'
  if (props.matchScore >= 40) return 'var(--danger)'
  return '#909399'
})

const handleCardClick = () => {
  router.push(`/seeker/job/${props.job.id}`)
}

const handleViewDetail = () => {
  router.push(`/seeker/job/${props.job.id}`)
}

const handleApply = () => {
  if (!props.applied) {
    emit('apply', props.job)
  }
}
</script>

<style scoped>
.job-card {
  background: var(--bg, #fff);
  border: 1px solid var(--border, #ebeef5);
  border-radius: 8px;
  padding: 12px 16px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.job-card:hover {
  border-color: var(--primary, #409eff);
  box-shadow: 0 2px 8px 0 rgba(0, 0, 0, 0.08);
}

.job-card.is-applied {
  opacity: 0.85;
}

.job-card.is-applied:hover {
  box-shadow: none;
}

.job-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.job-card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--fg, #303133);
  margin: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
}

.job-card-salary {
  font-size: 15px;
  font-weight: 600;
  color: var(--primary, #409eff);
  white-space: nowrap;
}

.job-card-sub {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--fg-secondary, #606266);
  margin-top: 4px;
}

.company-name {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.company-name .el-icon {
  font-size: 12px;
}

.company-scale {
  color: var(--fg-tertiary, #909399);
}

.job-card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: var(--fg-secondary, #606266);
  margin-top: 6px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

.meta-item .el-icon {
  font-size: 12px;
}

.job-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
  gap: 12px;
}

.job-card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  flex: 1;
  min-width: 0;
}

.skill-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  font-size: 11px;
  color: var(--primary, #409eff);
  background: var(--primary-light, #ecf5ff);
  border-radius: 3px;
  line-height: 1.5;
  white-space: nowrap;
}

.skill-tag--more {
  color: var(--fg-tertiary, #909399);
  background: var(--bg-soft, #f5f7fa);
}

.job-card-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.match-score {
  font-size: 11px;
  color: var(--fg-secondary, #606266);
}
</style>
