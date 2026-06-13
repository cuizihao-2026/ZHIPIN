<template>
  <div class="app-shell">
    <!-- Sidebar -->
    <aside class="sidebar" :class="{ 'sidebar--collapsed': isCollapsed }">
      <!-- Brand -->
      <div class="sidebar-brand">
        <div class="sidebar-brand-logo">ZP</div>
        <span v-show="!isCollapsed" class="sidebar-brand-text">智聘系统</span>
      </div>

      <!-- Navigation -->
      <nav class="sidebar-nav">
        <template v-if="role === 'seeker'">
          <div class="sidebar-section-label" v-show="!isCollapsed">求职者</div>
          <router-link
            v-for="item in seekerMenu"
            :key="item.path"
            :to="item.path"
            class="sidebar-nav-item"
            :class="{ active: isActive(item.path) }"
            :title="isCollapsed ? item.label : ''"
          >
            <component :is="item.icon" />
            <span v-show="!isCollapsed">{{ item.label }}</span>
          </router-link>
        </template>

        <template v-else>
          <div class="sidebar-section-label" v-show="!isCollapsed">招聘方</div>
          <router-link
            v-for="item in employerMenu"
            :key="item.path"
            :to="item.path"
            class="sidebar-nav-item"
            :class="{ active: isActive(item.path) }"
            :title="isCollapsed ? item.label : ''"
          >
            <component :is="item.icon" />
            <span v-show="!isCollapsed">{{ item.label }}</span>
          </router-link>
        </template>
      </nav>

      <!-- Sidebar Footer -->
      <div class="sidebar-footer" v-show="!isCollapsed">
        <div class="sidebar-nav-item" @click="handleLogout" style="color: var(--danger);">
          <el-icon><SwitchButton /></el-icon>
          <span>退出登录</span>
        </div>
      </div>
    </aside>

    <!-- Main Area -->
    <div class="main-area">
      <!-- Topbar -->
      <header class="topbar">
        <div class="topbar-left">
          <button class="btn btn-ghost btn-sm" @click="toggleSidebar" :aria-label="isCollapsed ? '展开侧边栏' : '收起侧边栏'">
            <el-icon :size="18">
              <Expand v-if="isCollapsed" />
              <Fold v-else />
            </el-icon>
          </button>
          <span class="topbar-title">{{ currentPageTitle }}</span>
        </div>
        <div class="topbar-right">
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="flex items-center gap-2" style="cursor: pointer;">
              <div v-if="userAvatar" class="topbar-avatar topbar-avatar--image">
                <img :src="userAvatar" :alt="userNickname" />
              </div>
              <div v-else class="topbar-avatar">{{ avatarInitial }}</div>
              <span class="topbar-user-name">{{ userNickname }}</span>
              <el-icon :size="14" style="color: var(--fg-tertiary);"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="settings">
                  <el-icon><Setting /></el-icon> 设置
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <!-- Content -->
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, h, type Component } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { logout as logoutApi } from '@/api/auth'
import {
  Fold,
  Expand,
  HomeFilled,
  Document,
  Opportunity,
  List,
  Plus,
  User,
  UserFilled,
  SwitchButton,
  ArrowDown,
  Setting,
  Search,
  Histogram,
  MagicStick,
  ChatDotRound,
  Calendar
} from '@element-plus/icons-vue'

interface MenuItem {
  path: string
  label: string
  icon: Component
}

const props = defineProps<{
  role: 'seeker' | 'employer'
  userNickname?: string
  userAvatar?: string
}>()

const emit = defineEmits<{
  'sidebar-toggle': [collapsed: boolean]
  logout: []
}>()

const router = useRouter()
const route = useRoute()

const isCollapsed = ref(false)
const isSmallScreen = ref(false)

const prefix = computed(() => props.role === 'seeker' ? '/seeker' : '/employer')

const seekerMenu: MenuItem[] = [
  { path: '/seeker/dashboard', label: '工作台', icon: HomeFilled },
  { path: '/seeker/resume', label: '我的简历', icon: Document },
  { path: '/seeker/recommend', label: '职位推荐', icon: Opportunity },
  { path: '/seeker/job-search', label: '职位搜索', icon: Search },
  { path: '/seeker/apply-history', label: '投递记录', icon: List },
  { path: '/seeker/ai-chat', label: 'AI 求职顾问', icon: ChatDotRound },
  { path: '/seeker/settings', label: '个人设置', icon: Setting },
]

const employerMenu: MenuItem[] = [
  { path: '/employer/dashboard', label: '工作台', icon: HomeFilled },
  { path: '/employer/publish', label: '发布职位', icon: Plus },
  { path: '/employer/job-manage', label: '职位管理', icon: List },
  { path: '/employer/app-manage', label: '应聘管理', icon: Histogram },
  { path: '/employer/calendar', label: '面试日历', icon: Calendar },
  { path: '/employer/ai-assistant', label: 'AI 寻才助手', icon: MagicStick },
  { path: '/employer/settings', label: '企业设置', icon: Setting },
]

const avatarInitial = computed(() => {
  return (props.userNickname || '用')[0]
})

const currentPageTitle = computed(() => {
  const titleMap: Record<string, string> = {
    'dashboard': '工作台',
    'resume': '我的简历',
    'recommend': '职位推荐',
    'job-search': '职位搜索',
    'apply-history': '投递记录',
    'ai-chat': 'AI 求职顾问',
    'settings': props.role === 'seeker' ? '个人设置' : '企业设置',
    'publish': '发布职位',
    'job-manage': '职位管理',
    'app-manage': '应聘管理',
    'calendar': '面试日历',
    'ai-assistant': 'AI 寻才助手',
  }
  const segments = route.path.split('/')
  const last = segments[segments.length - 1]
  return titleMap[last] || '工作台'
})

function isActive(path: string): boolean {
  return route.path === path
}

function toggleSidebar() {
  isCollapsed.value = !isCollapsed.value
  emit('sidebar-toggle', isCollapsed.value)
}

function handleCommand(command: string) {
  if (command === 'logout') {
    handleLogout()
  } else if (command === 'settings') {
    router.push(`${prefix.value}/settings`)
  }
}

function handleLogout() {
  logoutApi().catch(() => {})
  localStorage.removeItem('zhipin_user')
  localStorage.removeItem('userInfo')
  emit('logout')
  router.push('/login')
}

function checkScreenSize() {
  isSmallScreen.value = window.innerWidth < 768
  if (isSmallScreen.value) {
    isCollapsed.value = true
  }
}

onMounted(() => {
  checkScreenSize()
  window.addEventListener('resize', checkScreenSize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', checkScreenSize)
})
</script>

<style scoped>
/* Sidebar collapse/expand animation */
.sidebar {
  transition: width 280ms cubic-bezier(0.4, 0, 0.2, 1);
}

.sidebar--collapsed {
  width: 64px;
}

.sidebar--collapsed .sidebar-brand-logo {
  margin: 0 auto;
}

.sidebar--collapsed .sidebar-nav-item {
  justify-content: center;
  padding: var(--space-2);
}

.sidebar--collapsed .sidebar-footer {
  padding: var(--space-2);
}

.sidebar--collapsed .sidebar-footer .sidebar-nav-item {
  justify-content: center;
}

/* Brand text animation */
.sidebar-brand-text {
  transition: opacity 200ms ease, transform 200ms ease;
}

.sidebar--collapsed .sidebar-brand-text {
  opacity: 0;
  transform: translateX(-10px);
}

/* Nav item text animation */
.sidebar-nav-item span {
  transition: opacity 200ms ease, transform 200ms ease;
  white-space: nowrap;
  overflow: hidden;
}

.sidebar--collapsed .sidebar-nav-item span {
  opacity: 0;
  width: 0;
  display: none;
}

/* Section label animation */
.sidebar-section-label {
  transition: opacity 200ms ease;
}

.sidebar--collapsed .sidebar-section-label {
  opacity: 0;
  height: 0;
  padding: 0;
  overflow: hidden;
}

/* Footer text animation */
.sidebar-footer .sidebar-nav-item span {
  transition: opacity 200ms ease;
}

.sidebar--collapsed .sidebar-footer .sidebar-nav-item span {
  opacity: 0;
  width: 0;
  display: none;
}

/* Main area transition */
.main-area {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: margin-left 280ms cubic-bezier(0.4, 0, 0.2, 1);
}

.main-area .content {
  flex: 1;
  min-height: 0;
}

.topbar-avatar--image {
  padding: 0;
  overflow: hidden;
}

.topbar-avatar--image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
