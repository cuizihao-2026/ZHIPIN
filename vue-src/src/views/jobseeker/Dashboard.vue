<template>
  <div class="dashboard-page animate-in">
    <!-- Page Header -->
    <div class="mb-6">
      <h1 style="font-size: 24px; font-weight: 700; color: var(--fg); margin: 0 0 4px;">工作台</h1>
      <p style="font-size: 14px; color: var(--fg-tertiary); margin: 0;">欢迎回来，{{ nickname }}</p>
    </div>

    <!-- Stat Cards -->
    <div class="card-grid card-grid-4 mb-6">
      <div class="stat-card" v-for="(stat, index) in stats" :key="index">
        <div class="stat-card-icon" :style="{ background: stat.iconBg }">
          <el-icon :size="18"><component :is="stat.icon" /></el-icon>
        </div>
        <div class="stat-card-body">
          <div class="stat-card-label">{{ stat.label }}</div>
          <div class="stat-card-value">{{ stat.value }}</div>
        </div>
        <div class="stat-card-delta" :class="stat.deltaClass">{{ stat.delta }}</div>
      </div>
    </div>

    <!-- Charts Row -->
    <div class="dashboard-chart-row">
      <div class="d-card d-card--chart">
        <div class="d-card-header">
          <span class="d-card-title">申请状态分布</span>
        </div>
        <div class="chart-body">
          <div ref="chartRef" class="chart-container"></div>
          <div class="chart-summary">
            <div class="summary-item summary-total">
              <span class="summary-label">总申请数</span>
              <span class="summary-total-value">{{ totalApps }}</span>
            </div>
            <div
              class="summary-item"
              v-for="item in appSummaryItems"
              :key="item.name"
            >
              <span class="summary-dot" :style="{ background: item.color }"></span>
              <span class="summary-name">{{ item.name }}</span>
              <span class="summary-value">{{ item.value }}</span>
              <span class="summary-pct">{{ item.pct }}</span>
            </div>
          </div>
        </div>
      </div>

      <div class="d-card d-card--chart">
        <div class="d-card-header">
          <span class="d-card-title">近30天投递趋势</span>
        </div>
        <div class="chart-body chart-body--trend">
          <div ref="trendChartRef" class="chart-container chart-container--trend"></div>
        </div>
      </div>
    </div>

    <!-- Recent Recommendations -->
    <div class="card mb-6">
      <div class="flex items-center justify-between mb-4">
        <span style="font-size: 16px; font-weight: 600; color: var(--fg);">最近推荐</span>
        <el-button type="primary" link @click="router.push('/seeker/recommend')">查看全部</el-button>
      </div>
      <div v-if="loadingRecentJobs" class="flex justify-center py-8">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
      </div>
      <el-empty v-else-if="recentJobs.length === 0" description="暂无推荐，请先上传简历" />
      <div v-else class="flex flex-col gap-4">
        <JobCard
          v-for="job in recentJobs"
          :key="job.id"
          :job="job"
          :match-score="(job as any).matchScore"
          :applied="appliedJobIds.has(job.id)"
          @apply="handleApplyJob"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Upload, Loading, StarFilled, Clock } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import JobCard from '@/components/JobCard.vue'
import { recommendJobs, type Job, type JobWithMatch } from '@/api/job'
import { getResumeList } from '@/api/resume'
import { getApplicationsByJobseeker, applyForJob, type ApplicationInfo } from '@/api/application'

const router = useRouter()
const nickname = ref('')
let currentJobseekerId: number | null = null

const resumeCount = ref(0)
const recommendedCount = ref(0)
const applications = ref<ApplicationInfo[]>([])
const appliedJobIds = ref<Set<number>>(new Set())
const avgMatchScore = ref<number | null>(null)
const recentJobs = ref<JobWithMatch[]>([])
const loadingRecentJobs = ref(false)

// Chart refs
const chartRef = ref<HTMLElement | null>(null)
const trendChartRef = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null
let trendChartInstance: echarts.ECharts | null = null

const chartColors: Record<number, string> = {
  1: '#E6A23C', // 待查看
  2: '#909399', // 已查看
  3: '#67C23A', // 面试邀请
  4: '#F56C6C', // 不合适
  5: '#409EFF', // 已录用
  6: '#C0C4CC', // 已取消
}

const STATUS_LABEL_SHORT: Record<number, string> = {
  1: '待查看',
  2: '已查看',
  3: '面试邀请',
  4: '不合适',
  5: '已录用',
  6: '已取消',
}

function loadUserFromStorage() {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      nickname.value = storedUser.nickname || '求职者'
      currentJobseekerId = storedUser.id || storedUser.userId || null
    }
  } catch (e) {
    console.error('Failed to load user from storage:', e)
  }
}

async function loadDashboardData() {
  if (!currentJobseekerId) return

  try {
    const [resumeRes, appRes, recommendRes] = await Promise.allSettled([
      getResumeList(currentJobseekerId),
      getApplicationsByJobseeker(currentJobseekerId),
      recommendJobs(currentJobseekerId, 5)
    ])

    if (resumeRes.status === 'fulfilled' && resumeRes.value?.code === 200) {
      resumeCount.value = (resumeRes.value.data || []).length
    }

    if (appRes.status === 'fulfilled' && appRes.value?.code === 200) {
      const apps: ApplicationInfo[] = (appRes.value.data as any)?.list || []
      applications.value = apps
      appliedJobIds.value = new Set(apps.map(a => a.jobId))
    }

    if (recommendRes.status === 'fulfilled' && recommendRes.value?.code === 200) {
      const recs: JobWithMatch[] = recommendRes.value.data || []
      recentJobs.value = recs.slice(0, 3)
      recommendedCount.value = recs.length
      if (recs.length > 0) {
        const total = recs.reduce((sum, r) => sum + (r.matchScore || 0), 0)
        avgMatchScore.value = Math.round(total / recs.length)
      } else {
        avgMatchScore.value = null
      }
    }
  } catch (e) {
    console.error('加载工作台数据失败:', e)
  }

  nextTick(() => {
    renderChart()
    renderTrendChart()
  })
}

const totalApps = computed(() => applications.value.length)

const appSummaryItems = computed(() => {
  const counts: Record<number, number> = {}
  applications.value.forEach(a => {
    counts[a.status] = (counts[a.status] || 0) + 1
  })
  const total = totalApps.value
  const calcPct = (n: number) => total > 0 ? `${((n / total) * 100).toFixed(0)}%` : '0%'
  return Object.entries(counts)
    .filter(([_, v]) => v > 0)
    .map(([k, v]) => ({
      name: STATUS_LABEL_SHORT[Number(k)] || '未知',
      value: v,
      pct: calcPct(v),
      color: chartColors[Number(k)] || '#909399'
    }))
    .sort((a, b) => b.value - a.value)
})

const stats = computed(() => {
  const hasResume = resumeCount.value > 0
  return [
    {
      icon: Document,
      iconBg: '#ecf5ff',
      value: String(resumeCount.value),
      label: '已上传简历',
      delta: hasResume ? '已就绪' : '待补充',
      deltaClass: hasResume ? 'positive' : 'neutral'
    },
    {
      icon: StarFilled,
      iconBg: '#fdf6ec',
      value: String(recommendedCount.value),
      label: '职位推荐',
      delta: recommendedCount.value > 0 ? '持续更新' : '暂无',
      deltaClass: recommendedCount.value > 0 ? 'positive' : 'neutral'
    },
    {
      icon: Upload,
      iconBg: '#f0f9eb',
      value: String(totalApps.value),
      label: '已申请',
      delta: totalApps.value > 0 ? '继续加油' : '未申请',
      deltaClass: totalApps.value > 0 ? 'positive' : 'neutral'
    },
    {
      icon: Clock,
      iconBg: '#f5f7fa',
      value: avgMatchScore.value !== null ? avgMatchScore.value + '%' : '--',
      label: '平均匹配度',
      delta: avgMatchScore.value !== null && avgMatchScore.value >= 60 ? '表现良好' : '待完善简历',
      deltaClass: avgMatchScore.value !== null && avgMatchScore.value >= 60 ? 'positive' : 'neutral'
    }
  ]
})

// ═══ Chart: 申请状态分布 ═══
function renderChart() {
  if (!chartRef.value) return
  if (!chartInstance) chartInstance = echarts.init(chartRef.value)

  const counts: Record<number, number> = {}
  applications.value.forEach(a => {
    counts[a.status] = (counts[a.status] || 0) + 1
  })

  const data = Object.entries(counts)
    .filter(([_, v]) => v > 0)
    .map(([k, v]) => ({
      name: STATUS_LABEL_SHORT[Number(k)] || '未知',
      value: v,
      itemStyle: { color: chartColors[Number(k)] || '#909399' }
    }))

  const option: echarts.EChartsOption = {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, textStyle: { fontSize: 12 } },
    series: [{
      type: 'pie',
      radius: ['40%', '65%'],
      center: ['50%', '42%'],
      avoidLabelOverlap: true,
      label: { show: false },
      emphasis: {
        label: { show: true, fontSize: 13, fontWeight: 'bold' }
      },
      data: data.length > 0 ? data : [{ name: '暂无数据', value: 1, itemStyle: { color: '#EBEEF5' } }]
    }]
  }

  chartInstance.setOption(option, true)
}

// ═══ Chart: 近30天投递趋势 ═══
function renderTrendChart() {
  if (!trendChartRef.value) return
  if (!trendChartInstance) trendChartInstance = echarts.init(trendChartRef.value)

  const now = new Date()
  const dates: string[] = []
  const counts: number[] = []
  for (let i = 29; i >= 0; i--) {
    const d = new Date(now)
    d.setDate(d.getDate() - i)
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    dates.push(key.slice(5))
    counts.push(0)
  }

  applications.value.forEach(a => {
    if (!a.createdAt) return
    const key = a.createdAt.slice(0, 10)
    const idx = dates.findIndex(d => key.endsWith(d))
    if (idx >= 0) counts[idx]++
  })

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'axis',
      formatter: (params: any) => {
        const p = Array.isArray(params) ? params[0] : params
        return `${p.axisValue}<br/>申请次数: ${p.value}`
      }
    },
    grid: { left: 36, right: 16, top: 12, bottom: 32 },
    xAxis: {
      type: 'category',
      data: dates,
      boundaryGap: false,
      axisLabel: { fontSize: 11, color: '#909399', interval: 6 },
      axisLine: { show: false },
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#f0f0f0', type: 'dashed' } },
      axisLabel: { fontSize: 11, color: '#909399' },
    },
    series: [{
      type: 'line',
      smooth: true,
      data: counts,
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(64,158,255,0.25)' },
          { offset: 1, color: 'rgba(64,158,255,0.02)' }
        ])
      },
      lineStyle: { color: '#409EFF', width: 2 },
      itemStyle: { color: '#409EFF' },
      symbol: 'circle',
      symbolSize: 5,
    }]
  }

  trendChartInstance.setOption(option, true)
}

// ═══ Window resize ═══
function handleResize() {
  chartInstance?.resize()
  trendChartInstance?.resize()
}

onMounted(async () => {
  loadUserFromStorage()
  loadingRecentJobs.value = true
  try {
    await loadDashboardData()
  } finally {
    loadingRecentJobs.value = false
  }
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
  trendChartInstance?.dispose()
})

async function handleApplyJob(job: Job) {
  if (!currentJobseekerId) {
    ElMessage.warning('请先登录')
    return
  }
  if (appliedJobIds.value.has(job.id)) {
    ElMessage.info('您已申请过该职位')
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
  try {
    const res = await applyForJob({
      jobseekerId: currentJobseekerId,
      jobId: job.id
    })
    if (res?.code === 200 || res?.code === 0) {
      appliedJobIds.value.add(job.id)
      ElMessage.success('申请成功！')
    } else {
      ElMessage.error(res?.message || '申请失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '申请失败')
  }
}
</script>

<style scoped>
.stat-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 12px;
  position: relative;
}

.stat-card-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--primary);
}

.stat-card-body {
  flex: 1;
  min-width: 0;
}

.stat-card-label {
  font-size: 12px;
  color: var(--fg-tertiary);
  margin-bottom: 2px;
}

.stat-card-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--fg);
  line-height: 1.2;
}

.stat-card-delta {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
  flex-shrink: 0;
}

.stat-card-delta.positive {
  background: #f0f9eb;
  color: #67C23A;
}

.stat-card-delta.neutral {
  background: #f5f7fa;
  color: #909399;
}

/* Chart */
.dashboard-chart-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 24px;
}

.d-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 20px;
}

.d-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.d-card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--fg);
}

.chart-body {
  display: flex;
}

.d-card--chart .chart-body {
  gap: 20px;
}

.chart-container {
  width: 180px;
  height: 200px;
  flex-shrink: 0;
}

.chart-body--trend {
  flex: 1;
}

.chart-container--trend {
  width: 100%;
  height: 200px;
  flex-shrink: 0;
}

.chart-summary {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
}

.summary-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.summary-total {
  margin-bottom: 4px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--border);
}

.summary-label {
  color: var(--fg-tertiary);
  flex: 1;
}

.summary-total-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--fg);
}

.summary-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.summary-name {
  width: 56px;
  color: var(--fg-secondary);
}

.summary-value {
  font-weight: 600;
  color: var(--fg);
  min-width: 20px;
  text-align: right;
}

.summary-pct {
  color: var(--fg-tertiary);
  font-size: 12px;
  min-width: 32px;
  text-align: right;
}

@media (max-width: 900px) {
  .dashboard-chart-row {
    grid-template-columns: 1fr;
  }
}
</style>
