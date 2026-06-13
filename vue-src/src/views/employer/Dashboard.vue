<template>
  <div class="dashboard-page animate-in">
    <div class="dashboard-header">
      <p class="dashboard-greeting">欢迎回来，{{ companyName }}</p>
    </div>

    <div class="dashboard-chart-row">
      <div class="d-card d-card--chart">
        <div class="d-card-header">
          <span class="d-card-title">职位状态分布</span>
        </div>
        <div class="chart-body">
          <div ref="chartRef" class="chart-container"></div>
          <div class="chart-summary">
            <div class="summary-item summary-total">
              <span class="summary-label">总发布职位</span>
              <span class="summary-total-value">{{ totalCount }}</span>
            </div>
            <div
              class="summary-item"
              v-for="item in summaryItems"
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
    </div>

    <div class="dashboard-chart-row">
      <div class="d-card d-card--chart">
        <div class="d-card-header">
          <span class="d-card-title">近30天申请趋势</span>
        </div>
        <div class="chart-body">
          <div ref="trendChartRef" class="chart-container"></div>
        </div>
      </div>
    </div>

    <div class="dashboard-body">
      <div class="d-card d-card--table">
        <div class="d-card-header">
          <span class="d-card-title">我的职位</span>
          <el-button type="primary" link size="small" @click="goJobManage">
             全部 <el-icon><ArrowRight /></el-icon>
           </el-button>
        </div>
        <el-table :data="previewJobs" stripe size="small" style="width: 100%" :header-cell-style="{ background: '#f8f9fa', color: '#606266', fontWeight: '600', fontSize: '12px' }">
          <el-table-column label="职位名称" prop="title" min-width="180" show-overflow-tooltip>
            <template #default="scope">
              <span style="font-weight: 600; color: var(--fg);">{{ scope.row.title }}</span>
            </template>
          </el-table-column>
          <el-table-column label="薪资" width="100" align="right">
            <template #default="scope">
              <span style="color: var(--warn); font-weight: 600;">{{ scope.row.salaryMin }}-{{ scope.row.salaryMax }}K</span>
            </template>
          </el-table-column>
          <el-table-column label="地点/经验" width="140" show-overflow-tooltip>
            <template #default="scope">
              <span class="d-muted">{{ [scope.row.location, scope.row.experience].filter(Boolean).join(' · ') || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="学历" prop="education" width="70" align="center"></el-table-column>
          <el-table-column label="状态" width="80" align="center">
            <template #default="scope">
              <el-tag
                size="small"
                :type="scope.row.status === 1 ? 'success' : (scope.row.status === 0 ? 'danger' : 'info')"
                effect="light"
              >
                {{ scope.row.status === 1 ? '招聘中' : (scope.row.status === 0 ? '已下架' : '草稿') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="发布时间" prop="createdAt" width="110" align="center">
            <template #default="scope">
              <span class="d-muted">{{ scope.row.createdAt ? scope.row.createdAt.slice(0, 10) : '—' }}</span>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="activeJobs.length === 0" class="d-empty">
          暂无职位，点击右上角发布第一个职位
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight } from '@element-plus/icons-vue'
import { getJobList, type Job } from '@/api/job'
import { getApplicationTrend, type DailyCount } from '@/api/employer'
import * as echarts from 'echarts'

const router = useRouter()
const companyName = ref('')
const employerId = ref(0)
const publishedJobs = ref<Job[]>([])
const chartRef = ref<HTMLElement | null>(null)
const trendChartRef = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null
let trendChartInstance: echarts.ECharts | null = null
const trendData = ref<DailyCount[]>([])

const chartColors = ['#67C23A', '#F56C6C', '#909399']

const activeJobs = computed(() => publishedJobs.value)

const previewJobs = computed(() => activeJobs.value.slice(0, 5))

const totalCount = computed(() => publishedJobs.value.length)

const activeCount = computed(() => publishedJobs.value.filter(j => j.status === 1).length)
const offlineCount = computed(() => publishedJobs.value.filter(j => j.status === 0).length)
const draftCount = computed(() => publishedJobs.value.filter(j => j.status === 2).length)

const summaryItems = computed(() => {
  const total = totalCount.value
  const calcPct = (n: number) => total > 0 ? `${((n / total) * 100).toFixed(0)}%` : '0%'
  return [
    { name: '招聘中', value: activeCount.value, pct: calcPct(activeCount.value), color: chartColors[0] },
    { name: '已下架', value: offlineCount.value, pct: calcPct(offlineCount.value), color: chartColors[1] },
    { name: '草稿', value: draftCount.value, pct: calcPct(draftCount.value), color: chartColors[2] },
  ]
})

function loadUserFromStorage() {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      companyName.value = storedUser.companyName || ''
      employerId.value = storedUser.id || 0
    }
  } catch (e) {
    console.error('Failed to load user from storage:', e)
  }
}

async function loadJobs() {
  if (!employerId.value) return
  try {
    const res = await getJobList(employerId.value)
    if (res && res.code === 200) {
      publishedJobs.value = (res.data as any)?.list || []
    }
  } catch (e) {
    console.error('加载职位列表失败:', e)
  } finally {
    renderChart()
  }
}

async function loadTrend() {
  if (!employerId.value) return
  try {
    const res = await getApplicationTrend(employerId.value)
    if (res && res.code === 200) {
      trendData.value = res.data || []
    }
  } catch (e) {
    console.error('加载申请趋势失败:', e)
  } finally {
    renderTrendChart()
  }
}

function renderChart() {
  if (!chartInstance) {
    if (!chartRef.value) return
    chartInstance = echarts.init(chartRef.value)
  }

  const active = activeCount.value
  const offline = offlineCount.value
  const draft = draftCount.value
  const total = totalCount.value

  let chartData: echarts.PieSeriesOption['data'] = []
  let colors: string[] = []

  if (total > 0) {
    if (active > 0) chartData.push({ name: '招聘中', value: active })
    if (offline > 0) chartData.push({ name: '已下架', value: offline })
    if (draft > 0) chartData.push({ name: '草稿', value: draft })
    colors = chartColors
  } else {
    chartData = [{ name: '暂无数据', value: 1, itemStyle: { color: '#EBEEF5' } }]
    colors = ['#EBEEF5']
  }

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
    },
    series: [
      {
        name: '职位状态',
        type: 'pie',
        radius: ['50%', '75%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderRadius: 6,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}\n{d}%',
          fontSize: 12,
          color: '#303133'
        },
        labelLine: {
          show: true,
          length: 15,
          length2: 10
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold'
          }
        },
        data: chartData,
        color: colors
      }
    ]
  }

  chartInstance.setOption(option, true)
}

function renderTrendChart() {
  if (!trendChartRef.value) return
  if (!trendChartInstance) {
    trendChartInstance = echarts.init(trendChartRef.value)
  }

  // 填充近30天完整日期范围，缺失的日期补0
  const dateMap = new Map<string, number>()
  trendData.value.forEach(d => dateMap.set(d.date, d.count))

  const dates: string[] = []
  const counts: number[] = []
  const now = new Date()
  for (let i = 29; i >= 0; i--) {
    const d = new Date(now)
    d.setDate(d.getDate() - i)
    const key = d.toISOString().slice(0, 10)
    dates.push(key.slice(5))
    counts.push(dateMap.get(key) || 0)
  }

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>申请量：{c}'
    },
    grid: { left: 48, right: 20, top: 20, bottom: 32 },
    xAxis: {
      type: 'category',
      data: dates,
      axisLabel: { fontSize: 11, color: '#909399' },
      axisLine: { lineStyle: { color: '#EBEEF5' } }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel: { fontSize: 11, color: '#909399' },
      splitLine: { lineStyle: { color: '#EBEEF5', type: 'dashed' } }
    },
    series: [{
      data: counts,
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { color: '#409EFF', width: 2 },
      itemStyle: { color: '#409EFF' },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(64,158,255,0.25)' },
          { offset: 1, color: 'rgba(64,158,255,0.02)' }
        ])
      }
    }]
  }

  trendChartInstance.setOption(option, true)
}

function handleResize() {
  chartInstance?.resize()
  trendChartInstance?.resize()
}

function goJobManage() {
  router.push('/employer/job-manage')
}

onMounted(async () => {
  loadUserFromStorage()
  await nextTick()
  loadJobs()
  loadTrend()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
  chartInstance = null
  trendChartInstance?.dispose()
  trendChartInstance = null
})
</script>

<style scoped>
.dashboard-page {
  padding: 20px 24px;
}

.dashboard-header {
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 16px;
  margin-bottom: 20px;
}

.dashboard-greeting {
  margin: 0;
  font-size: 14px;
  color: var(--fg-tertiary);
}

.dashboard-chart-row {
  margin-bottom: 20px;
}

.d-card {
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 8px;
  overflow: hidden;
}

.d-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid var(--border);
}

.d-card-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--fg);
}

.chart-body {
  display: flex;
  align-items: stretch;
  padding: 16px;
  gap: 20px;
}

.chart-container {
  flex: 1;
  height: 280px;
  min-width: 0;
}

.chart-summary {
  width: 240px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 14px;
  padding: 8px 0;
}

.summary-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.summary-total {
  padding-bottom: 12px;
  margin-bottom: 4px;
  border-bottom: 1px solid var(--border);
  justify-content: space-between;
}

.summary-label {
  font-size: 13px;
  color: var(--fg-secondary);
}

.summary-total-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--fg);
}

.summary-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.summary-name {
  font-size: 13px;
  color: var(--fg-secondary);
  flex: 1;
}

.summary-value {
  font-size: 18px;
  font-weight: 700;
  color: var(--fg);
}

.summary-pct {
  font-size: 12px;
  color: var(--fg-tertiary);
  min-width: 36px;
  text-align: right;
}

.d-muted {
  font-size: 13px;
  color: var(--fg-secondary);
}

.d-empty {
  padding: 40px 16px;
  text-align: center;
  font-size: 13px;
  color: var(--fg-tertiary);
}

.dashboard-body :deep(.el-table th.el-table__cell) {
  background: #f8f9fa;
  font-weight: 600;
  font-size: 12px;
  color: var(--fg-secondary);
}

.dashboard-body :deep(.el-table .cell) {
  padding-left: 12px;
  padding-right: 12px;
}
</style>
