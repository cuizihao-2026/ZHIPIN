<template>
  <div class="interview-calendar-page">
    <div class="page-header">
      <h1 class="page-title">面试日历</h1>
      <p class="page-subtitle">查看所有面试安排</p>
    </div>

    <el-card class="calendar-card" shadow="never">
      <!-- 日历头部 -->
      <div class="calendar-header">
        <el-button @click="prevMonth" :icon="ArrowLeft" circle />
        <h2 class="calendar-title">{{ currentYear }}年{{ currentMonth }}月</h2>
        <el-button @click="nextMonth" :icon="ArrowRight" circle />
      </div>

      <!-- 日历主体 -->
      <div class="calendar-body">
        <!-- 星期头 -->
        <div class="weekday-header">
          <div v-for="day in weekdays" :key="day" class="weekday-cell">{{ day }}</div>
        </div>

        <!-- 日期格子 -->
        <div class="date-grid">
          <div
            v-for="(cell, index) in calendarCells"
            :key="index"
            class="date-cell"
            :class="{
              'is-other-month': !cell.isCurrentMonth,
              'is-today': cell.isToday,
              'has-interview': cell.interviews.length > 0
            }"
            @click="selectDate(cell)"
          >
            <span class="date-number">{{ cell.day }}</span>
            <div v-if="cell.interviews.length > 0" class="interview-dots">
              <span class="dot" v-for="(item, i) in cell.interviews.slice(0, 3)" :key="i"></span>
              <span v-if="cell.interviews.length > 3" class="more">+{{ cell.interviews.length - 3 }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 选中日期的面试详情 -->
      <div v-if="selectedDate && selectedDate.interviews.length > 0" class="interview-details">
        <h3 class="details-title">{{ formatDate(selectedDate.date) }} 面试安排</h3>
        <div class="interview-list">
          <div v-for="interview in selectedDate.interviews" :key="interview.id" class="interview-item">
            <div class="interview-time">
              <el-icon><Clock /></el-icon>
              <span>{{ interview.time }}</span>
            </div>
            <div class="interview-info">
              <h4>{{ interview.applicantName }}</h4>
              <p class="job-title">{{ interview.jobTitle }}</p>
              <p class="contact" v-if="interview.phone">
                <el-icon><Phone /></el-icon>
                {{ interview.phone }}
              </p>
              <p class="contact" v-if="interview.email">
                <el-icon><Message /></el-icon>
                {{ interview.email }}
              </p>
            </div>
            <div class="interview-status">
              <el-tag type="success" size="small">待面试</el-tag>
            </div>
          </div>
        </div>
      </div>

      <div v-else-if="selectedDate" class="no-interview">
        <el-empty description="该日期暂无面试安排" />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ArrowLeft, ArrowRight, Clock, Phone, Message } from '@element-plus/icons-vue'
import { getInterviewCalendar } from '@/api/application'

interface InterviewData {
  id: number
  applicantName: string
  jobTitle: string
  interviewTime: string
  time: string
  date: string
  phone: string
  email: string
}

interface CalendarCell {
  date: Date
  day: number
  isCurrentMonth: boolean
  isToday: boolean
  interviews: InterviewData[]
}

// 从 localStorage 获取用户信息
const user = ref<any>({})
try {
  const storedUser = localStorage.getItem('zhipin_user')
  if (storedUser) {
    user.value = JSON.parse(storedUser)
  }
} catch (e) {
  console.error('Failed to load user from storage:', e)
}

const weekdays = ['日', '一', '二', '三', '四', '五', '六']
const currentYear = ref(new Date().getFullYear())
const currentMonth = ref(new Date().getMonth() + 1)
const selectedDate = ref<CalendarCell | null>(null)
const interviews = ref<InterviewData[]>([])

// 计算日历格子
const calendarCells = computed(() => {
  const cells: CalendarCell[] = []
  const firstDay = new Date(currentYear.value, currentMonth.value - 1, 1)
  const lastDay = new Date(currentYear.value, currentMonth.value, 0)

  // 上个月的日期
  const firstDayWeekday = firstDay.getDay()
  const prevMonthLastDay = new Date(currentYear.value, currentMonth.value - 1, 0).getDate()

  for (let i = firstDayWeekday - 1; i >= 0; i--) {
    const date = new Date(currentYear.value, currentMonth.value - 2, prevMonthLastDay - i)
    cells.push({
      date,
      day: prevMonthLastDay - i,
      isCurrentMonth: false,
      isToday: isToday(date),
      interviews: getInterviewsForDate(date)
    })
  }

  // 当前月的日期
  for (let day = 1; day <= lastDay.getDate(); day++) {
    const date = new Date(currentYear.value, currentMonth.value - 1, day)
    cells.push({
      date,
      day,
      isCurrentMonth: true,
      isToday: isToday(date),
      interviews: getInterviewsForDate(date)
    })
  }

  // 下个月的日期
  const remainingCells = 42 - cells.length
  for (let day = 1; day <= remainingCells; day++) {
    const date = new Date(currentYear.value, currentMonth.value, day)
    cells.push({
      date,
      day,
      isCurrentMonth: false,
      isToday: isToday(date),
      interviews: getInterviewsForDate(date)
    })
  }

  return cells
})

// 判断是否是今天
function isToday(date: Date): boolean {
  const today = new Date()
  return date.getFullYear() === today.getFullYear() &&
         date.getMonth() === today.getMonth() &&
         date.getDate() === today.getDate()
}

// 获取某天的面试
function getInterviewsForDate(date: Date): InterviewData[] {
  const dateStr = formatDateStr(date)
  return interviews.value.filter(item => item.date === dateStr)
}

// 格式化日期字符串 YYYY-MM-DD
function formatDateStr(date: Date): string {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// 格式化显示日期
function formatDate(date: Date): string {
  return `${date.getMonth() + 1}月${date.getDate()}日`
}

// 上个月
function prevMonth() {
  if (currentMonth.value === 1) {
    currentMonth.value = 12
    currentYear.value--
  } else {
    currentMonth.value--
  }
  selectedDate.value = null
}

// 下个月
function nextMonth() {
  if (currentMonth.value === 12) {
    currentMonth.value = 1
    currentYear.value++
  } else {
    currentMonth.value++
  }
  selectedDate.value = null
}

// 选择日期
function selectDate(cell: CalendarCell) {
  if (cell.isCurrentMonth) {
    selectedDate.value = cell
  }
}

// 加载面试数据
async function loadData() {
  try {
    console.log('Loading interview calendar for employer:', user.value.id)
    const res = await getInterviewCalendar(user.value.id)
    console.log('Interview calendar response:', res)
    if (res.code === 200) {
      interviews.value = res.data.map((item: any) => {
        // 解析面试时间
        const timeStr = item.interviewTime || ''
        let date = ''
        let time = ''

        if (timeStr && typeof timeStr === 'string') {
          // 解析 "2024-01-15 10:00:00" 格式
          const parts = timeStr.split(' ')
          if (parts.length >= 2) {
            date = parts[0] // "2024-01-15"
            time = parts[1].substring(0, 5) // "10:00"
          } else if (parts.length === 1 && parts[0].includes('-')) {
            // 只有日期没有时间
            date = parts[0]
          }
        } else if (Array.isArray(timeStr)) {
          // 兼容数组格式 [2024,1,15,10,0,0]
          const [y, m, d, h, min] = timeStr
          date = `${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')}`
          time = `${String(h).padStart(2, '0')}:${String(min).padStart(2, '0')}`
        }

        return {
          id: item.id,
          applicantName: item.applicantName || '未知',
          jobTitle: item.jobTitle || '未知职位',
          interviewTime: timeStr,
          time,
          date,
          phone: item.phone || '',
          email: item.email || ''
        }
      })
    }
  } catch (error) {
    console.error('加载面试日历失败:', error)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.interview-calendar-page {
  padding: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 8px 0;
}

.page-subtitle {
  font-size: 14px;
  color: var(--text-secondary);
  margin: 0;
}

.calendar-card {
  border-radius: 12px;
}

.calendar-header {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  margin-bottom: 24px;
}

.calendar-title {
  font-size: 20px;
  font-weight: 600;
  margin: 0;
  min-width: 120px;
  text-align: center;
}

.calendar-body {
  border: 1px solid var(--border-light);
  border-radius: 8px;
  overflow: hidden;
}

.weekday-header {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  background: var(--bg-secondary);
  border-bottom: 1px solid var(--border-light);
}

.weekday-cell {
  padding: 12px;
  text-align: center;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-secondary);
}

.date-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
}

.date-cell {
  min-height: 80px;
  padding: 8px;
  border: 1px solid var(--border-light);
  cursor: pointer;
  transition: background-color 0.2s;
}

.date-cell:hover {
  background: var(--bg-secondary);
}

.date-cell.is-other-month {
  background: var(--bg-tertiary);
}

.date-cell.is-other-month .date-number {
  color: var(--text-disabled);
}

.date-cell.is-today {
  background: rgba(24, 144, 255, 0.05);
}

.date-cell.is-today .date-number {
  background: var(--primary);
  color: white;
  border-radius: 50%;
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.date-cell.has-interview {
  background: rgba(24, 144, 255, 0.02);
}

.date-number {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.interview-dots {
  display: flex;
  gap: 4px;
  margin-top: 4px;
  flex-wrap: wrap;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--primary);
}

.more {
  font-size: 10px;
  color: var(--primary);
  font-weight: 500;
}

.interview-details {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid var(--border-light);
}

.details-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 16px 0;
  color: var(--text-primary);
}

.interview-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.interview-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: var(--bg-secondary);
  border-radius: 8px;
  transition: box-shadow 0.2s;
}

.interview-item:hover {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.interview-time {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 80px;
  color: var(--primary);
  font-weight: 500;
}

.interview-time .el-icon {
  font-size: 16px;
}

.interview-info {
  flex: 1;
}

.interview-info h4 {
  margin: 0 0 4px 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.interview-info .job-title {
  margin: 0 0 4px 0;
  font-size: 13px;
  color: var(--text-secondary);
}

.interview-info .contact {
  margin: 2px 0;
  font-size: 12px;
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  gap: 4px;
}

.interview-info .contact .el-icon {
  font-size: 12px;
}

.interview-status {
  min-width: 60px;
  text-align: right;
}

.no-interview {
  margin-top: 24px;
  padding: 40px 0;
}

/* 响应式 */
@media (max-width: 768px) {
  .interview-calendar-page {
    padding: 16px;
  }

  .date-cell {
    min-height: 60px;
    padding: 4px;
  }

  .date-number {
    font-size: 12px;
  }

  .interview-item {
    flex-direction: column;
    align-items: flex-start;
  }

  .interview-status {
    text-align: left;
  }
}
</style>
