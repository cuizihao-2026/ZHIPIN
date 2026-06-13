<template>
  <div class="auth-split">
    <!-- 左侧品牌面板 -->
    <div class="auth-brand">
      <div class="auth-brand-inner">
        <!-- Logo 行 -->
        <div class="auth-brand-logo-row">
          <div class="auth-brand-logo-box">ZP</div>
          <span class="auth-brand-name">智聘系统</span>
        </div>

        <!-- 大标题 -->
        <h1 class="auth-brand-title">AI 驱动的智能招聘职位推荐平台</h1>

        <!-- 描述 -->
        <p class="auth-brand-desc">
          基于 Jaccard 相似度算法，对简历技能与职位要求进行多维匹配分析，为求职者与企业搭建高效、精准的双向推荐桥梁。
        </p>

        <!-- 功能亮点 -->
        <div class="auth-brand-features">
          <div class="auth-brand-feature">
            <span class="auth-brand-feature-icon">
              <el-icon><Lightning /></el-icon>
            </span>
            <span>智能解析 PDF/Word 简历，自动提取技能与经验</span>
          </div>
          <div class="auth-brand-feature">
            <span class="auth-brand-feature-icon">
              <el-icon><Aim /></el-icon>
            </span>
            <span>基于技能匹配率精准推荐 Top 5 合适职位</span>
          </div>
          <div class="auth-brand-feature">
            <span class="auth-brand-feature-icon">
              <el-icon><CircleCheck /></el-icon>
            </span>
            <span>企业端实时查看简历匹配度报告与申请管理</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 右侧表单面板 -->
    <div class="auth-form-side">
      <div class="auth-form-wrap">
        <h2 class="auth-form-title">欢迎回来</h2>
        <p class="auth-form-subtitle">请登录您的账号以继续使用智聘系统</p>

        <!-- 角色选择器 -->
        <div class="role-selector">
          <div
            class="role-card"
            :class="{ 'role-card--active': loginForm.role === 'jobseeker' }"
            @click="loginForm.role = 'jobseeker'"
          >
            <el-icon><User /></el-icon>
            <span class="role-card-label">求职者</span>
            <el-icon v-if="loginForm.role === 'jobseeker'" class="role-card-check"><Check /></el-icon>
          </div>
          <div
            class="role-card"
            :class="{ 'role-card--active': loginForm.role === 'employer' }"
            @click="loginForm.role = 'employer'"
          >
            <el-icon><OfficeBuilding /></el-icon>
            <span class="role-card-label">企业</span>
            <el-icon v-if="loginForm.role === 'employer'" class="role-card-check"><Check /></el-icon>
          </div>
        </div>

        <!-- 登录表单 -->
        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          size="large"
          class="auth-form"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="手机号" prop="phone">
            <el-input
              v-model="loginForm.phone"
              placeholder="请输入手机号"
              :prefix-icon="User"
              clearable
            ></el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
              @keyup.enter="handleLogin"
            ></el-input>
          </el-form-item>

          <div class="auth-form-forgot">
            <a href="javascript:;" @click="forgotPassword">忘记密码?</a>
          </div>

          <el-form-item class="auth-form-action">
            <el-button
              type="primary"
              class="auth-submit-btn"
              :loading="loading"
              @click="handleLogin"
            >
              {{ loading ? '登录中...' : '登 录' }}
            </el-button>
          </el-form-item>

          <div class="auth-form-footer">
            <span>还没有账号？</span>
            <router-link to="/register" class="auth-link">立即注册</router-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { User, Lock, Lightning, Aim, CircleCheck, OfficeBuilding, Check } from '@element-plus/icons-vue'
import { ElMessage, ElForm } from 'element-plus'
import type { FormRules } from 'element-plus'
import { useRouter, useRoute } from 'vue-router'
import type { LoginForm, UserRole } from '@/types'
import { login } from '@/api/auth'
import type { UserInfo } from '@/api/auth'
import { getFullUrl } from '@/api/upload'

const router = useRouter()
const route = useRoute()

const loginFormRef = ref<InstanceType<typeof ElForm>>()
const loading = ref(false)

const loginForm = reactive<LoginForm>({
  phone: '',
  password: '',
  role: 'jobseeker'
})

const loginRules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度为6-30个字符', trigger: 'blur' }
  ]
}

// Initialize role from route query (equivalent to created hook)
const role = route.query.role as string
if (role === 'jobseeker' || role === 'employer') {
  loginForm.role = role
}

function forgotPassword() {
  router.push('/forgot-password')
}

async function handleLogin() {
  (loginFormRef.value as any)?.validate(async (valid: boolean) => {
    if (!valid) {
      return false
    }
    loading.value = true

    try {
      const { phone, password, role } = loginForm
      const res = await login({ phone, password, role })

      const { userInfo } = res.data as { token: string; userInfo: UserInfo }
      
      // 存储格式需与路由守卫一致（key = zhipin_user，role = seeker/employer）
      // token 已通过 httpOnly Cookie 下发，前端不再存储 token
      const storedUser = {
        ...userInfo,
        avatar: getFullUrl(userInfo.avatar || ''),
        role: role === 'jobseeker' ? 'seeker' : 'employer'
      }
      localStorage.setItem('zhipin_user', JSON.stringify(storedUser))
      localStorage.setItem('userInfo', JSON.stringify(userInfo))

      ElMessage.success('登录成功')

      if (role === 'jobseeker') {
        router.push('/seeker/dashboard')
      } else {
        router.push('/employer/dashboard')
      }
    } catch (error: any) {
      console.error('登录失败:', error)
      ElMessage.error(error?.message || '登录失败，请检查手机号和密码')
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
/* ===== 分屏布局 ===== */
.auth-split {
  display: flex;
  min-height: 100vh;
}

/* ===== 左侧品牌面板 ===== */
.auth-brand {
  position: relative;
  width: 480px;
  min-width: 480px;
  background: linear-gradient(135deg, #1E3A5F 0%, #2563EB 50%, #1E40AF 100%);
  padding: 48px 56px;
  display: flex;
  align-items: center;
  overflow: hidden;
  color: #fff;
}

.auth-brand::before {
  content: '';
  position: absolute;
  top: -80px;
  right: -60px;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.10) 0%, transparent 70%);
  pointer-events: none;
}

.auth-brand::after {
  content: '';
  position: absolute;
  bottom: -100px;
  left: -40px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.07) 0%, transparent 70%);
  pointer-events: none;
}

.auth-brand-inner {
  position: relative;
  z-index: 1;
}

/* Logo 行 */
.auth-brand-logo-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 48px;
}

.auth-brand-logo-box {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.18);
  border-radius: 10px;
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: -0.5px;
  backdrop-filter: blur(4px);
}

.auth-brand-name {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 0.02em;
}

/* 标题 */
.auth-brand-title {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.3;
  letter-spacing: -0.03em;
  margin: 0 0 20px;
}

/* 描述 */
.auth-brand-desc {
  font-size: 15px;
  line-height: 1.7;
  opacity: 0.82;
  max-width: 380px;
  margin: 0 0 40px;
}

/* 功能亮点 */
.auth-brand-features {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.auth-brand-feature {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 14px;
  line-height: 1.5;
  opacity: 0.92;
}

.auth-brand-feature-icon {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.15);
  border-radius: 8px;
  font-size: 16px;
}

/* ===== 右侧表单面板 ===== */
.auth-form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 40px;
  background: #F7F8FA;
}

.auth-form-wrap {
  width: 100%;
  max-width: 400px;
}

.auth-form-title {
  font-size: 26px;
  font-weight: 700;
  color: #1a1a2e;
  margin: 0 0 8px;
}

.auth-form-subtitle {
  font-size: 14px;
  color: #8c8c8c;
  margin: 0 0 32px;
}

/* ===== 角色选择器 ===== */
.role-selector {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 28px;
}

.role-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border: 2px solid #e8e8e8;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: all 0.25s ease;
  user-select: none;
}

.role-card:hover {
  border-color: #91caff;
}

.role-card--active {
  border-color: #2563EB;
  background: #EFF6FF;
}

.role-card .el-icon:first-child {
  font-size: 18px;
  color: #8c8c8c;
  transition: color 0.25s;
}

.role-card--active .el-icon:first-child {
  color: #2563EB;
}

.role-card-label {
  font-size: 14px;
  font-weight: 500;
  color: #595959;
  transition: color 0.25s;
}

.role-card--active .role-card-label {
  color: #2563EB;
}

.role-card-check {
  position: absolute;
  top: 6px;
  right: 8px;
  font-size: 12px;
  color: #2563EB;
  font-weight: 700;
}

/* ===== 表单样式 ===== */
.auth-form {
  margin-top: 4px;
}

.auth-form :deep(.el-form-item__label) {
  font-size: 14px;
  font-weight: 500;
  color: #595959;
  padding-bottom: 6px;
}

.auth-form :deep(.el-input__wrapper) {
  height: 46px;
  line-height: 46px;
  border-radius: 8px;
  font-size: 14px;
}

.auth-form :deep(.el-input__prefix) {
  left: 12px;
}

.auth-form :deep(.el-input--prefix .el-input__inner) {
  padding-left: 40px;
}

/* 忘记密码 */
.auth-form-forgot {
  text-align: right;
  margin: -8px 0 16px;
}

.auth-form-forgot a {
  font-size: 13px;
  color: #2563EB;
  text-decoration: none;
  transition: opacity 0.2s;
}

.auth-form-forgot a:hover {
  opacity: 0.75;
}

/* 登录按钮 */
.auth-form-actions {
  margin-bottom: 0 !important;
}

.auth-submit-btn {
  width: 100%;
  height: 48px;
  font-size: 16px;
  font-weight: 600;
  border-radius: 10px;
  letter-spacing: 4px;
}

/* 底部链接 */
.auth-form-footer {
  text-align: center;
  margin-top: 24px;
  font-size: 14px;
  color: #8c8c8c;
}

.auth-link {
  color: #2563EB;
  font-weight: 500;
  text-decoration: none;
  margin-left: 4px;
  transition: opacity 0.2s;
}

.auth-link:hover {
  opacity: 0.75;
}

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .auth-split {
    flex-direction: column;
  }

  .auth-brand {
    width: 100%;
    min-width: unset;
    padding: 32px 24px;
  }

  .auth-brand-title {
    font-size: 22px;
  }

  .auth-brand-desc {
    display: none;
  }

  .auth-brand-features {
    display: none;
  }

  .auth-form-side {
    padding: 32px 20px;
  }
}
</style>
