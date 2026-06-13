<template>
  <div class="home-page">
    <!-- 顶部导航栏 -->
    <nav class="home-topbar">
      <div class="home-topbar-inner">
        <div class="home-brand" @click="goHome">
          <div class="home-brand-logo">ZP</div>
          <span class="home-brand-text">智聘系统</span>
        </div>
        <div class="home-topbar-actions">
          <template v-if="isLoggedIn">
            <el-button type="primary" @click="goDashboard">
              <el-icon><Monitor /></el-icon>
              进入工作台
            </el-button>
          </template>
          <template v-else>
            <el-button @click="goLogin">登录</el-button>
            <el-button type="primary" @click="goRegister">注册</el-button>
          </template>
        </div>
      </div>
    </nav>

    <!-- 主内容 -->
    <main class="home-main">
      <!-- Hero 区域 -->
      <section class="home-hero animate-in">
        <div class="home-hero-content">
          <h1 class="home-hero-title">
            智能招聘
            <span class="home-hero-highlight">精准匹配</span>
          </h1>
          <p class="home-hero-desc">
            基于人工智能与大数据技术，精准匹配人才与岗位，让求职招聘更高效、更智能
          </p>
          <div class="home-hero-actions">
            <el-button type="primary" size="large" @click="goJobseeker">
              <el-icon><User /></el-icon>
              我要求职
            </el-button>
            <el-button size="large" @click="goEmployer">
              <el-icon><OfficeBuilding /></el-icon>
              我要招聘
            </el-button>
          </div>
        </div>
      </section>

      <!-- 统计数据 -->
      <section class="home-stats animate-in">
        <div class="stat-card" v-for="(stat, index) in stats" :key="index">
          <div class="stat-card-icon" :style="{ background: stat.iconBg }">
            <el-icon :size="20"><component :is="stat.icon" /></el-icon>
          </div>
          <div class="stat-card-body">
            <div class="stat-card-value">{{ stat.value }}</div>
            <div class="stat-card-label">{{ stat.label }}</div>
          </div>
        </div>
      </section>

      <!-- 功能特色 -->
      <section class="home-features animate-in">
        <h2 class="section-title">核心功能</h2>
        <p class="section-desc">全方位智能招聘解决方案，助力企业与人才精准对接</p>
        <div class="features-grid">
          <div class="feature-card" v-for="(feature, index) in features" :key="index">
            <div class="feature-icon" :style="{ background: feature.iconBg }">
              <el-icon :size="24"><component :is="feature.icon" /></el-icon>
            </div>
            <h3 class="feature-title">{{ feature.title }}</h3>
            <p class="feature-desc">{{ feature.desc }}</p>
            <ul class="feature-details">
              <li v-for="(detail, i) in feature.details" :key="i">
                <el-icon><CircleCheck /></el-icon>
                {{ detail }}
              </li>
            </ul>
          </div>
        </div>
      </section>

      <!-- 核心优势 -->
      <section class="home-advantages animate-in">
        <h2 class="section-title">为什么选择智聘</h2>
        <p class="section-desc">相比传统招聘平台，我们有以下核心优势</p>
        <div class="advantages-grid">
          <div class="advantage-card" v-for="(adv, index) in advantages" :key="index">
            <div class="advantage-number">{{ String(index + 1).padStart(2, '0') }}</div>
            <h3 class="advantage-title">{{ adv.title }}</h3>
            <p class="advantage-desc">{{ adv.desc }}</p>
          </div>
        </div>
      </section>

      <!-- 入口引导 -->
      <section class="home-entry animate-in">
        <div class="entry-card entry-card--seeker" @click="goJobseeker">
          <div class="entry-card-icon">
            <el-icon :size="32"><User /></el-icon>
          </div>
          <div class="entry-card-content">
            <h3 class="entry-card-title">求职者入口</h3>
            <p class="entry-card-desc">上传简历，获取智能职位推荐，快速找到理想工作</p>
          </div>
          <el-icon class="entry-card-arrow"><ArrowRight /></el-icon>
        </div>
        <div class="entry-card entry-card--employer" @click="goEmployer">
          <div class="entry-card-icon">
            <el-icon :size="32"><OfficeBuilding /></el-icon>
          </div>
          <div class="entry-card-content">
            <h3 class="entry-card-title">企业入口</h3>
            <p class="entry-card-desc">发布职位，智能匹配人才，高效完成招聘</p>
          </div>
          <el-icon class="entry-card-arrow"><ArrowRight /></el-icon>
        </div>
      </section>
    </main>

    <!-- 页脚 -->
    <footer class="home-footer">
      <div class="home-footer-inner">
        <div class="home-footer-brand">
          <div class="home-brand-logo home-brand-logo--sm">ZP</div>
          <span class="home-footer-text">智聘系统</span>
        </div>
        <p class="home-footer-copyright">
          &copy; {{ currentYear }} 智能招聘职位推荐系统 版权所有
        </p>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import {
  User, OfficeBuilding, Document, Aim, DataAnalysis,
  Monitor, ArrowRight, Opportunity, CircleCheck, MagicStick, ChatDotRound
} from '@element-plus/icons-vue'
import { useRouter, useRoute } from 'vue-router'
import { ref, onMounted, markRaw } from 'vue'

const router = useRouter()
const route = useRoute()

const currentYear = new Date().getFullYear()
const isLoggedIn = ref(false)
const userRole = ref<string | null>(null)

const stats = [
  { value: '100,000+', label: '活跃职位', icon: markRaw(Document), iconBg: 'var(--primary)' },
  { value: '500,000+', label: '注册用户', icon: markRaw(User), iconBg: 'var(--success)' },
  { value: '95%', label: '匹配准确率', icon: markRaw(Opportunity), iconBg: 'var(--warn)' },
  { value: '50,000+', label: '成功匹配', icon: markRaw(CircleCheck), iconBg: 'var(--info)' }
]

const features = [
  {
    icon: markRaw(Document),
    title: '智能简历解析',
    desc: '运用NLP技术，自动提取简历关键信息，实现结构化存储与智能分析',
    details: ['多格式简历自动识别', '关键信息精准提取', '能力画像自动生成'],
    iconBg: 'var(--primary)'
  },
  {
    icon: markRaw(Aim),
    title: '精准职位匹配',
    desc: '基于深度学习算法，多维度分析求职者与岗位需求，精准推荐',
    details: ['AI智能推荐算法', '多维度能力匹配', '实时推荐更新'],
    iconBg: '#722ed1'
  },
  {
    icon: markRaw(MagicStick),
    title: 'AI 智能助手',
    desc: '求职者专属AI顾问，提供简历优化、面试指导、职业规划等智能服务',
    details: ['简历优化建议', '模拟面试训练', '职业发展指导'],
    iconBg: 'var(--accent)'
  },
  {
    icon: markRaw(ChatDotRound),
    title: 'AI 寻才助手',
    desc: '企业端AI助手，智能筛选简历、分析候选人匹配度、生成面试问题',
    details: ['智能简历筛选', '候选人匹配分析', '面试问题生成'],
    iconBg: 'var(--info)'
  },
  {
    icon: markRaw(DataAnalysis),
    title: '数据驱动决策',
    desc: '可视化招聘数据分析，实时追踪招聘进度，助力科学决策',
    details: ['招聘数据可视化', '进度实时追踪', '效果分析报告'],
    iconBg: 'var(--success)'
  },
  {
    icon: markRaw(Opportunity),
    title: '全流程管理',
    desc: '从职位发布到录用决策，一站式数字化管理，提升团队协作效率',
    details: ['职位发布管理', '应聘流程跟踪', '团队协作办公'],
    iconBg: 'var(--warn)'
  }
]

const advantages = [
  {
    title: 'AI 驱动，精准匹配',
    desc: '基于深度学习算法，从技能、经验、学历等多维度分析，匹配准确率高达95%，远超传统关键词搜索'
  },
  {
    title: '智能助手，全程陪伴',
    desc: '求职者有AI求职顾问，企业有AI寻才助手，提供简历优化、面试指导、人才筛选等一站式智能服务'
  },
  {
    title: '数据洞察，科学决策',
    desc: '可视化数据分析面板，实时追踪招聘进度，帮助企业和求职者做出更明智的决策'
  },
  {
    title: '简洁高效，体验优先',
    desc: '去除繁琐流程，专注核心功能，界面简洁直观，操作流畅自然，让招聘求职更轻松'
  }
]

onMounted(() => {
  checkLoginStatus()
})

function checkLoginStatus() {
  const userInfo = localStorage.getItem('zhipin_user')
  if (userInfo) {
    try {
      const user = JSON.parse(userInfo)
      isLoggedIn.value = true
      userRole.value = user.role
    } catch {
      isLoggedIn.value = false
    }
  }
}

function goHome() {
  if (route.path !== '/') {
    router.push('/')
  }
}

function goLogin() {
  router.push('/login')
}

function goRegister() {
  router.push('/register')
}

function goJobseeker() {
  if (isLoggedIn.value && userRole.value === 'jobseeker') {
    router.push('/seeker/dashboard')
  } else {
    router.push('/register?role=jobseeker')
  }
}

function goEmployer() {
  if (isLoggedIn.value && userRole.value === 'employer') {
    router.push('/employer/dashboard')
  } else {
    router.push('/register?role=employer')
  }
}

function goDashboard() {
  if (userRole.value === 'jobseeker') {
    router.push('/seeker/dashboard')
  } else if (userRole.value === 'employer') {
    router.push('/employer/dashboard')
  }
}
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg);
}

/* ===== Topbar ===== */
.home-topbar {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 56px;
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  box-shadow: var(--shadow-sm);
}

.home-topbar-inner {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  padding: 0 var(--space-6);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.home-brand {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  cursor: pointer;
}

.home-brand-logo {
  width: 32px;
  height: 32px;
  background: var(--primary);
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 14px;
}

.home-brand-logo--sm {
  width: 28px;
  height: 28px;
  font-size: 12px;
  border-radius: var(--radius-sm);
}

.home-brand-text {
  font-size: 15px;
  font-weight: 600;
  color: var(--fg);
}

.home-topbar-actions {
  display: flex;
  gap: var(--space-2);
}

/* ===== Main ===== */
.home-main {
  flex: 1;
  max-width: 1200px;
  margin: 0 auto;
  padding: var(--space-8) var(--space-6);
  width: 100%;
}

/* ===== Hero ===== */
.home-hero {
  text-align: center;
  padding: var(--space-16) 0;
}

.home-hero-content {
  max-width: 600px;
  margin: 0 auto;
}

.home-hero-title {
  font-size: 36px;
  font-weight: 700;
  color: var(--fg);
  margin: 0 0 var(--space-4);
  line-height: 1.2;
}

.home-hero-highlight {
  color: var(--primary);
}

.home-hero-desc {
  font-size: 16px;
  color: var(--fg-tertiary);
  margin: 0 0 var(--space-8);
  line-height: 1.6;
}

.home-hero-actions {
  display: flex;
  gap: var(--space-4);
  justify-content: center;
}

/* ===== Stats ===== */
.home-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-4);
  margin-bottom: var(--space-12);
}

.home-stats .stat-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: var(--space-5);
  display: flex;
  align-items: center;
  gap: var(--space-4);
  transition: all var(--duration) var(--ease);
}

.home-stats .stat-card:hover {
  box-shadow: var(--shadow-md);
  border-color: var(--primary);
}

.stat-card-icon {
  width: 44px;
  height: 44px;
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  flex-shrink: 0;
}

.stat-card-body {
  flex: 1;
  min-width: 0;
}

.stat-card-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--fg);
  line-height: 1.2;
}

.stat-card-label {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin-top: var(--space-1);
}

/* ===== Features ===== */
.home-features {
  margin-bottom: var(--space-12);
}

.section-title {
  font-size: 24px;
  font-weight: 700;
  color: var(--fg);
  margin: 0 0 var(--space-2);
  text-align: center;
}

.section-desc {
  font-size: 14px;
  color: var(--fg-tertiary);
  margin: 0 0 var(--space-8);
  text-align: center;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-4);
}

.feature-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: var(--space-6);
  transition: all var(--duration) var(--ease);
}

.feature-card:hover {
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.feature-icon {
  width: 48px;
  height: 48px;
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  margin-bottom: var(--space-4);
}

.feature-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 var(--space-2);
}

.feature-desc {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin: 0;
  line-height: 1.6;
}

.feature-details {
  list-style: none;
  padding: 0;
  margin: var(--space-4) 0 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.feature-details li {
  font-size: 12px;
  color: var(--fg-secondary);
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.feature-details li .el-icon {
  color: var(--success);
  font-size: 14px;
  flex-shrink: 0;
}

/* ===== Advantages ===== */
.home-advantages {
  margin-bottom: var(--space-12);
}

.advantages-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--space-4);
}

.advantage-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: var(--space-6);
  position: relative;
  transition: all var(--duration) var(--ease);
}

.advantage-card:hover {
  box-shadow: var(--shadow-md);
  border-color: var(--primary);
}

.advantage-number {
  font-size: 32px;
  font-weight: 700;
  color: var(--primary-soft);
  margin-bottom: var(--space-3);
  line-height: 1;
}

.advantage-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 var(--space-2);
}

.advantage-desc {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin: 0;
  line-height: 1.6;
}

/* ===== Entry Cards ===== */
.home-entry {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--space-4);
  margin-bottom: var(--space-8);
}

.entry-card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: var(--space-6);
  display: flex;
  align-items: center;
  gap: var(--space-4);
  cursor: pointer;
  transition: all var(--duration) var(--ease);
}

.entry-card:hover {
  box-shadow: var(--shadow-md);
  border-color: var(--primary);
}

.entry-card-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.entry-card--seeker .entry-card-icon {
  background: var(--primary-soft);
  color: var(--primary);
}

.entry-card--employer .entry-card-icon {
  background: var(--success-soft);
  color: var(--success);
}

.entry-card-content {
  flex: 1;
  min-width: 0;
}

.entry-card-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--fg);
  margin: 0 0 var(--space-1);
}

.entry-card-desc {
  font-size: 13px;
  color: var(--fg-tertiary);
  margin: 0;
  line-height: 1.5;
}

.entry-card-arrow {
  color: var(--fg-tertiary);
  flex-shrink: 0;
}

/* ===== Footer ===== */
.home-footer {
  background: var(--fg);
  padding: var(--space-6);
}

.home-footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.home-footer-brand {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.home-footer-text {
  font-size: 14px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.85);
}

.home-footer-copyright {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
  margin: 0;
}

/* ===== Responsive ===== */
@media (max-width: 768px) {
  .home-hero-title {
    font-size: 28px;
  }

  .home-stats {
    grid-template-columns: repeat(2, 1fr);
  }

  .features-grid {
    grid-template-columns: 1fr;
  }

  .home-entry {
    grid-template-columns: 1fr;
  }

  .home-footer-inner {
    flex-direction: column;
    gap: var(--space-2);
    text-align: center;
  }
}
</style>
