/**
 * 智能招聘职位推荐系统 - 路由配置 (Vue Router 4 + TypeScript)
 *
 * 路由结构说明：
 *   /           → 首页（公开）
 *   /login      → 登录（公开）
 *   /register   → 注册（公开）
 *   /seeker/*   → 求职者功能区（需登录，角色 = seeker）
 *   /employer/* → 招聘方功能区（需登录，角色 = employer）
 */

import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

// ─── 类型定义 ────────────────────────────────────────────────────────────────

interface StoredUser {
  role: 'seeker' | 'employer'
  id?: number
  phone?: string
}

// ─── 工具函数 ────────────────────────────────────────────────────────────────

function getStoredUser(): StoredUser | null {
  try {
    const raw = localStorage.getItem('zhipin_user')
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    console.warn('[路由守卫] 解析用户信息失败', e)
    return null
  }
}

function isLoggedIn(): boolean {
  const user = getStoredUser()
  return !!(user && user.role)
}

function getUserRole(): 'seeker' | 'employer' | null {
  const user = getStoredUser()
  return user ? user.role : null
}

// ─── 路由定义 ────────────────────────────────────────────────────────────────

const routes: RouteRecordRaw[] = [
  // ── 公开路由 ──
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '首页', requiresAuth: false },
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', requiresAuth: false },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { title: '注册', requiresAuth: false },
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('@/views/ForgotPassword.vue'),
    meta: { title: '找回密码', requiresAuth: false },
  },

  // ── 求职者路由 ──
  {
    path: '/seeker',
    component: () => import('@/views/layout/SeekerLayout.vue'),
    meta: { requiresAuth: true, role: 'seeker' },
    children: [
      { path: '', redirect: 'dashboard' },
      {
        path: 'dashboard',
        name: 'SeekerDashboard',
        component: () => import('@/views/jobseeker/Dashboard.vue'),
        meta: { title: '求职者工作台', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'resume',
        name: 'SeekerResume',
        component: () => import('@/views/seeker/Resume.vue'),
        meta: { title: '我的简历', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'recommend',
        name: 'SeekerRecommend',
        component: () => import('@/views/seeker/Recommend.vue'),
        meta: { title: '智能职位推荐', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'job-search',
        name: 'SeekerJobSearch',
        component: () => import('@/views/jobseeker/JobSearch.vue'),
        meta: { title: '职位搜索', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'apply-history',
        name: 'SeekerApplyHistory',
        component: () => import('@/views/seeker/ApplyHistory.vue'),
        meta: { title: '投递记录', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'job/:id',
        name: 'SeekerJobDetail',
        component: () => import('@/views/seeker/JobDetail.vue'),
        meta: { title: '职位详情', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'ai-chat',
        name: 'SeekerAiChat',
        component: () => import('@/views/seeker/AiChat.vue'),
        meta: { title: 'AI 求职顾问', requiresAuth: true, role: 'seeker' },
      },
      {
        path: 'settings',
        name: 'SeekerSettings',
        component: () => import('@/views/jobseeker/Settings.vue'),
        meta: { title: '个人设置', requiresAuth: true, role: 'seeker' },
      },
    ],
  },

  // ── 招聘方路由 ──
  {
    path: '/employer',
    component: () => import('@/views/layout/EmployerLayout.vue'),
    meta: { requiresAuth: true, role: 'employer' },
    children: [
      { path: '', redirect: 'dashboard' },
      {
        path: 'dashboard',
        name: 'EmployerDashboard',
        component: () => import('@/views/employer/Dashboard.vue'),
        meta: { title: '招聘方工作台', requiresAuth: true, role: 'employer' },
      },
      {
        path: 'publish',
        name: 'EmployerPublish',
        component: () => import('@/views/employer/Publish.vue'),
        meta: { title: '发布职位', requiresAuth: true, role: 'employer' },
      },
      {
        path: 'job-manage',
        name: 'EmployerJobManage',
        component: () => import('@/views/employer/JobManage.vue'),
        meta: { title: '职位管理', requiresAuth: true, role: 'employer' },
      },
      {
        path: 'app-manage',
        name: 'EmployerAppManage',
        component: () => import('@/views/employer/AppManage.vue'),
        meta: { title: '应聘管理', requiresAuth: true, role: 'employer' },
      },
      {
        path: 'calendar',
        name: 'EmployerCalendar',
        component: () => import('@/views/employer/InterviewCalendar.vue'),
        meta: { title: '面试日历', requiresAuth: true, role: 'employer' },
      },
      {
        path: 'settings',
        name: 'EmployerSettings',
        component: () => import('@/views/employer/Settings.vue'),
        meta: { title: '企业设置', requiresAuth: true, role: 'employer' },
      },
      {
        path: 'ai-assistant',
        name: 'EmployerAiAssistant',
        component: () => import('@/views/employer/AiAssistant.vue'),
        meta: { title: 'AI 寻才助手', requiresAuth: true, role: 'employer' },
      },
    ],
  },

  // ── 兜底路由 ──
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面未找到' },
  },
]

// ─── 创建路由实例 ─────────────────────────────────────────────────────────────

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0 }
  },
})

// ─── 全局前置守卫 ─────────────────────────────────────────────────────────────

router.beforeEach((to, _from, next) => {
  const loggedIn = isLoggedIn()
  const role = getUserRole()

  // 受保护路由的鉴权检查
  if (to.matched.some((record) => record.meta.requiresAuth)) {
    if (!loggedIn) {
      return next({ path: '/login', query: { redirect: to.fullPath } })
    }

    const requiredRole = to.matched.find((record) => record.meta.role)?.meta
      ?.role as string | undefined

    if (requiredRole && role !== requiredRole) {
      const redirectPath =
        role === 'employer' ? '/employer/dashboard' : '/seeker/dashboard'
      console.warn(
        `[路由守卫] 角色不匹配：当前="${role}"，要求="${requiredRole}"，重定向至 ${redirectPath}`
      )
      return next(redirectPath)
    }
  }

  // 已登录用户访问公开认证页面
  const publicAuthPages = ['/login', '/register']
  if (publicAuthPages.includes(to.path) && loggedIn) {
    const redirectPath =
      role === 'employer' ? '/employer/dashboard' : '/seeker/dashboard'
    return next(redirectPath)
  }

  next()
})

// 全局后置钩子
router.afterEach((to, from) => {
  if (import.meta.env.DEV) {
    console.log(`[路由] ${from.fullPath} → ${to.fullPath}`)
  }
})

export default router
