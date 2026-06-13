<template>
  <div class="job-search">
    <!-- Page Header -->
    <div class="page-header">
      <h1 class="page-title">职位搜索</h1>
      <p class="page-subtitle">搜索平台上的所有公开职位，找到最适合你的岗位</p>
      <span class="page-total" v-if="totalCount > 0">共 {{ totalCount }} 个职位</span>
    </div>

    <!-- Search Bar -->
    <el-input
      v-model="keyword"
      placeholder="搜索职位名称、技能或公司"
      clearable
      size="large"
      class="search-input"
    >
      <template #prefix>
        <el-icon><Search /></el-icon>
      </template>
    </el-input>

    <!-- Filter Section -->
    <el-card class="filter-card" shadow="never">
      <div class="filter-row filter-row--compact">
        <span class="filter-label">城市：</span>
        <el-cascader
          v-model="cityCascader"
          :options="cityOptions"
          :props="{ expandTrigger: 'hover' }"
          placeholder="请选择省/市"
          size="default"
          clearable
          style="width: 220px;"
        />

        <span class="filter-label" style="margin-left: 28px;">薪资：</span>
        <el-select
          v-model="filterSalary"
          placeholder="薪资范围"
          size="default"
          clearable
          style="width: 140px;"
        >
          <el-option label="不限" value="不限" />
          <el-option label="15K以下" value="15K以下" />
          <el-option label="15-25K" value="15-25K" />
          <el-option label="25K以上" value="25K以上" />
        </el-select>

        <span class="filter-label" style="margin-left: 28px;">经验：</span>
        <el-select
          v-model="filterExperience"
          placeholder="经验要求"
          size="default"
          clearable
          style="width: 140px;"
        >
          <el-option label="不限" value="不限" />
          <el-option label="1-3年" value="1-3年" />
          <el-option label="3-5年" value="3-5年" />
          <el-option label="5年以上" value="5年以上" />
        </el-select>
      </div>
    </el-card>

    <!-- Results Count -->
    <div class="results-count">
      找到 <span class="results-count__num">{{ totalCount }}</span> 个职位
    </div>

    <!-- Job List -->
    <div class="job-list" v-if="filteredJobs.length > 0">
      <JobCard
        v-for="job in filteredJobs"
        :key="job.id"
        :job="job"
        :applied="appliedJobs.has(job.id)"
        :match-score="matchScores.get(job.id)"
        class="job-item"
        @apply="handleApply"
      />
    </div>

    <!-- Empty State -->
    <el-empty
      v-if="filteredJobs.length === 0"
      description="未找到匹配的职位，请尝试更换关键词或调整筛选条件"
    ></el-empty>

    <!-- Pagination -->
    <div class="pagination-wrapper" v-if="totalCount > pageSize">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="totalCount"
        :page-size="pageSize"
        v-model:current-page="currentPage"
      ></el-pagination>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import JobCard from '@/components/JobCard.vue'
import { getCities, type CityInfo } from '@/api/city'
import { searchJobs, type Job, getJobMatchScore } from '@/api/job'
import { applyForJob, checkApplied } from '@/api/application'
import { getResumeList as _getResumeList } from '@/api/resume'

const keyword = ref('')
const filterSalary = ref('不限')
const filterExperience = ref('不限')
const cities = ref<CityInfo[]>([])
const cityOptions = ref<any[]>([])
const cityCascader = ref<string[]>([])
const jobs = ref<Job[]>([])
const totalCount = ref(0)
const currentPage = ref(1)
const pageSize = 20
const appliedJobs = ref<Set<number>>(new Set())
const matchScores = ref<Map<number, number>>(new Map())
const loading = ref(false)
const applying = ref(false)
const hasResume = ref(false)

const currentUser = computed(() => {
  try {
    const stored = localStorage.getItem('zhipin_user')
    return stored ? JSON.parse(stored) : null
  } catch {
    return null
  }
})

const currentJobseekerId = computed(() => {
  return currentUser.value?.id || currentUser.value?.userId || null
})

function buildCityOptions(list: CityInfo[]) {
  const map = new Map<string, { value: string; label: string; children: { value: string; label: string }[] }>()
  list.forEach(c => {
    const province = c.province || c.name
    if (!map.has(province)) {
      map.set(province, { value: province, label: province, children: [] })
    }
    map.get(province)!.children.push({ value: c.name, label: c.name })
  })
  return Array.from(map.values())
}

async function loadCities() {
  try {
    const res = await getCities()
    if (res && res.code === 200) {
      cities.value = res.data || []
      cityOptions.value = buildCityOptions(cities.value)
    }
  } catch (e) {
    console.error('加载城市列表失败:', e)
  }
}

async function checkHasResume() {
  if (!currentJobseekerId.value) {
    hasResume.value = false
    return
  }
  try {
    const res = await _getResumeList(currentJobseekerId.value)
    hasResume.value = !!(res?.data && res.data.length > 0)
  } catch (e) {
    console.error('检查简历失败:', e)
    hasResume.value = false
  }
}

async function loadJobs() {
  loading.value = true
  try {
    const params: { keyword?: string; location?: string; experience?: string; minSalary?: number; maxSalary?: number; pageNum?: number; pageSize?: number } = {}
    if (keyword.value && keyword.value.trim() !== '') {
      params.keyword = keyword.value.trim()
    }
    if (cityCascader.value && cityCascader.value.length === 2) {
      params.location = cityCascader.value[1]
    }
    if (filterExperience.value && filterExperience.value !== '不限') {
      params.experience = filterExperience.value
    }
    if (filterSalary.value === '15K以下') {
      params.maxSalary = 15
    } else if (filterSalary.value === '15-25K') {
      params.minSalary = 15
      params.maxSalary = 25
    } else if (filterSalary.value === '25K以上') {
      params.minSalary = 25
    }
    params.pageNum = currentPage.value
    params.pageSize = pageSize

    const res = await searchJobs(params)
    if (res && res.code === 200) {
      jobs.value = (res.data as any)?.list || []
      totalCount.value = (res.data as any)?.total || 0
      await Promise.all([loadAppliedStatus(), loadMatchScores()])
    } else {
      jobs.value = []
    }
  } catch (e) {
    console.error('加载职位列表失败:', e)
    jobs.value = []
  } finally {
    loading.value = false
  }
}

async function loadAppliedStatus() {
  if (!currentJobseekerId.value) return
  try {
    const checks = await Promise.all(
      jobs.value.map(j => checkApplied(currentJobseekerId.value, j.id))
    )
    checks.forEach((res, idx) => {
      if (res && res.code === 200 && res.data) {
        appliedJobs.value.add(jobs.value[idx].id)
      }
    })
  } catch (e) {
    console.error('加载投递状态失败:', e)
  }
}

async function loadMatchScores() {
  matchScores.value = new Map()
  if (!currentJobseekerId.value || !hasResume.value) return
  try {
    const checks = await Promise.all(
      jobs.value.map(j => getJobMatchScore(j.id, currentJobseekerId.value!))
    )
    checks.forEach((res, idx) => {
      if (res && res.code === 200 && res.data) {
        matchScores.value.set(jobs.value[idx].id, res.data.matchScore)
      }
    })
  } catch (e) {
    console.error('加载匹配度失败:', e)
  }
}

onMounted(async () => {
  currentPage.value = 1
  await Promise.all([loadCities(), checkHasResume()])
  await loadJobs()
})

const filteredJobs = computed(() => jobs.value)

watch(keyword, () => {
  currentPage.value = 1
  loadJobs()
})

watch(cityCascader, () => {
  currentPage.value = 1
  loadJobs()
})

watch(filterSalary, () => {
  currentPage.value = 1
  loadJobs()
})

watch(filterExperience, () => {
  currentPage.value = 1
  loadJobs()
})

watch(currentPage, () => {
  loadJobs()
})

async function handleApply(job: Job) {
  if (!currentJobseekerId.value) {
    ElMessage.warning('请先登录')
    return
  }
  if (appliedJobs.value.has(job.id)) {
    ElMessage.info('您已投递过该职位')
    return
  }
  try {
    await ElMessageBox.confirm('确定申请该职位吗？', '申请确认', {
      confirmButtonText: '确定申请',
      cancelButtonText: '取消',
      type: 'info'
    })
  } catch {
    return
  }
  applying.value = true
  try {
    const res = await applyForJob({
      jobseekerId: currentJobseekerId.value,
      jobId: job.id
    })
    if (res && res.code === 200) {
      appliedJobs.value.add(job.id)
      ElMessage.success('申请成功！已提交至 ' + (job.companyName || '该企业'))
    } else {
      ElMessage.error((res && res.message) || '申请失败')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '申请失败')
  } finally {
    applying.value = false
  }
}
</script>

<style scoped>
.job-search {
  padding: 24px;
}

/* ========== Page Header ========== */
.page-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.page-total {
  font-size: 13px;
  color: var(--fg-tertiary);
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

/* ========== Search Bar ========== */
.search-input {
  margin-bottom: 20px;
}

.search-input :deep(.el-input__inner) {
  font-size: 15px;
  border-radius: 8px;
  height: 44px;
  line-height: 44px;
}

/* ========== Filter Section ========== */
.filter-card {
  margin-bottom: 20px;
}

.filter-card :deep(.el-card__body) {
  padding: 16px 20px;
}

.filter-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.filter-row--compact {
  gap: 0;
}

.filter-row + .filter-row {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid var(--border);
}

.filter-label {
  font-size: 14px;
  font-weight: 500;
  color: var(--fg-secondary);
  white-space: nowrap;
  min-width: 80px;
  flex-shrink: 0;
}

.filter-row--compact .filter-label {
  min-width: auto;
  margin-right: 8px;
}

/* ========== Results Count ========== */
.results-count {
  font-size: 14px;
  color: var(--fg-tertiary);
  margin-bottom: 16px;
}

.results-count__num {
  font-weight: 600;
  color: var(--primary);
}

/* ========== Job List ========== */
.job-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.job-item {
  display: block;
}

/* ========== Pagination ========== */
.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 32px;
  padding: 16px 0;
}

/* ========== Responsive ========== */
@media screen and (max-width: 768px) {
  .job-search {
    padding: 16px;
  }

  .filter-row {
    flex-direction: column;
    align-items: flex-start;
  }

  .filter-label {
    margin-bottom: 4px;
  }
}
</style>
