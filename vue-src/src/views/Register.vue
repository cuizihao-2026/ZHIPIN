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
        <h2 class="auth-form-title">创建账号</h2>
        <p class="auth-form-subtitle">注册账号，开启智能招聘之旅</p>

        <!-- 角色选择器 -->
        <div class="role-selector">
          <div
            class="role-card"
            :class="{ 'role-card--active': registerForm.role === 'jobseeker' }"
            @click="registerForm.role = 'jobseeker'"
          >
            <el-icon><User /></el-icon>
            <span class="role-card-label">求职者</span>
            <el-icon v-if="registerForm.role === 'jobseeker'" class="role-card-check"><Check /></el-icon>
          </div>
          <div
            class="role-card"
            :class="{ 'role-card--active': registerForm.role === 'employer' }"
            @click="registerForm.role = 'employer'"
          >
            <el-icon><OfficeBuilding /></el-icon>
            <span class="role-card-label">企业</span>
            <el-icon v-if="registerForm.role === 'employer'" class="role-card-check"><Check /></el-icon>
          </div>
        </div>

        <!-- 注册表单 -->
        <el-form
          ref="registerFormRef"
          :model="registerForm"
          :rules="registerRules"
          label-position="top"
          size="large"
          class="auth-form"
          @submit.prevent="handleRegister"
        >
          <el-form-item label="手机号" prop="phone">
            <el-input
              v-model="registerForm.phone"
              placeholder="请输入手机号"
              :prefix-icon="Iphone"
              clearable
              maxlength="11"
            ></el-input>
          </el-form-item>

          <el-form-item label="短信验证码" prop="smsCode">
            <div class="sms-code-row">
              <el-input
                v-model="registerForm.smsCode"
                placeholder="请输入 6 位短信验证码"
                :prefix-icon="Message"
                maxlength="6"
                clearable
              ></el-input>
              <el-button
                class="sms-send-btn"
                :disabled="smsCountdown > 0 || sendingSms"
                :loading="sendingSms"
                @click="handleSendSms"
              >
                {{ smsCountdown > 0 ? `${smsCountdown}s 后重试` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="registerForm.password"
              type="password"
              placeholder="请输入密码（至少6个字符）"
              :prefix-icon="Lock"
              show-password
            ></el-input>
          </el-form-item>

          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="registerForm.confirmPassword"
              type="password"
              placeholder="请再次输入密码"
              :prefix-icon="Lock"
              show-password
            ></el-input>
          </el-form-item>

          <!-- 企业额外字段 -->
          <transition name="slide-down">
            <div v-if="registerForm.role === 'employer'" class="employer-fields">
              <div class="employer-fields-header">
                <el-icon><OfficeBuilding /></el-icon>
                <span>企业信息</span>
              </div>

              <div class="employer-fields-row">
                <el-form-item label="企业名称" prop="companyName" class="employer-field-half">
                  <el-input
                    v-model="registerForm.companyName"
                    placeholder="请输入企业全称"
                    :prefix-icon="HomeFilled"
                    clearable
                  ></el-input>
                </el-form-item>

                <el-form-item label="统一社会信用代码" prop="creditCode" class="employer-field-half">
                  <el-input
                    v-model="registerForm.creditCode"
                    placeholder="请输入18位信用代码"
                    :prefix-icon="Postcard"
                    clearable
                    maxlength="18"
                  ></el-input>
                </el-form-item>
              </div>
            </div>
          </transition>

          <el-form-item class="auth-form-actions">
            <el-button
              type="primary"
              class="auth-submit-btn"
              :loading="loading"
              @click="handleRegister"
            >
              {{ loading ? '注册中...' : '注 册' }}
            </el-button>
          </el-form-item>

          <div class="auth-form-footer">
            <span>已有账号？</span>
            <router-link to="/login" class="auth-link">立即登录</router-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch, nextTick, onMounted, onUnmounted } from 'vue'
import {
  User, Lock, Lightning, Aim, CircleCheck,
  OfficeBuilding, Check, Iphone, HomeFilled, Postcard, Message
} from '@element-plus/icons-vue'
import { ElMessage, ElForm } from 'element-plus'
import type { FormRules } from 'element-plus'
import { useRouter, useRoute } from 'vue-router'
import type { RegisterForm } from '@/types'
import { register } from '@/api/auth'
import { sendSmsCode } from '@/api/sms'
import { useCaptcha } from '@/composables/useCaptcha'

const router = useRouter()
const route = useRoute()

const registerFormRef = ref<InstanceType<typeof ElForm>>()
const loading = ref(false)
const sendingSms = ref(false)
const smsCountdown = ref(0)
const smsSentPhone = ref('')
let smsTimer: number | null = null

const { showCaptcha, captchaVerifyParam, captchaLoading } = useCaptcha()

// 从URL参数获取角色
const initialRole = (route.query.role as string) === 'employer' ? 'employer' : 'jobseeker'

const registerForm = reactive<RegisterForm>({
  phone: '',
  password: '',
  confirmPassword: '',
  smsCode: '',
  role: initialRole,
  companyName: '',
  creditCode: ''
})

onMounted(() => {
  // 如果URL有role参数，自动选择对应角色
  if (route.query.role) {
    registerForm.role = route.query.role as 'jobseeker' | 'employer'
  }
})

async function handleSendSms() {
  if (!/^1[3-9]\d{9}$/.test(registerForm.phone)) {
    ElMessage.warning('请先输入正确的手机号')
    return
  }
  // 先弹出滑块验证，传入业务验证函数
  try {
    await showCaptcha(async (param: string) => {
      sendingSms.value = true
      try {
        const res = await sendSmsCode({ phone: registerForm.phone, purpose: 'register', captchaVerifyParam: param })
        if (res && res.code === 200) {
          smsSentPhone.value = registerForm.phone
          ElMessage.success('验证码已发送')
          startCountdown(60)
          return true
        }
        return false
      } catch {
        return false
      } finally {
        sendingSms.value = false
      }
    })
  } catch {
    // 超时等情况
  }
}

function startCountdown(seconds: number) {
  smsCountdown.value = seconds
  if (smsTimer) clearInterval(smsTimer)
  smsTimer = window.setInterval(() => {
    smsCountdown.value--
    if (smsCountdown.value <= 0 && smsTimer) {
      clearInterval(smsTimer)
      smsTimer = null
    }
  }, 1000)
}

onUnmounted(() => {
  if (smsTimer) clearInterval(smsTimer)
})

const validateConfirmPassword = (rule: any, value: string, callback: any) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const validatePhone = (rule: any, value: string, callback: any) => {
  if (value === '') {
    callback(new Error('请输入手机号'))
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('请输入正确的手机号'))
  } else {
    callback()
  }
}

const validateCreditCode = (rule: any, value: string, callback: any) => {
  if (registerForm.role === 'employer') {
    if (value === '') {
      callback(new Error('请输入统一社会信用代码'))
    } else if (!/^[A-Z0-9]{18}$/.test(value)) {
      callback(new Error('请输入正确的18位统一社会信用代码'))
    } else {
      callback()
    }
  } else {
    callback()
  }
}

const registerRules: FormRules = {
  phone: [
    { required: true, validator: validatePhone, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 30, message: '密码长度为6-30个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ],
  companyName: [
    { required: true, message: '请输入企业名称', trigger: 'blur' },
    { min: 2, max: 50, message: '企业名称长度为2-50个字符', trigger: 'blur' }
  ],
  creditCode: [
    { required: true, validator: validateCreditCode, trigger: 'blur' }
  ]
}

watch(() => registerForm.role, (newRole) => {
  if (newRole === 'jobseeker') {
    nextTick(() => {
      registerFormRef.value?.clearValidate(['companyName', 'creditCode'])
    })
  }
})

watch(() => registerForm.phone, (newPhone) => {
  if (smsSentPhone.value && smsSentPhone.value !== newPhone) {
    smsSentPhone.value = ''
    registerForm.smsCode = ''
  }
})

async function handleRegister() {
  (registerFormRef.value as any)?.validate(async (valid: boolean) => {
    if (!valid) {
      return false
    }
    if (smsSentPhone.value !== registerForm.phone) {
      ElMessage.warning('验证码与当前手机号不匹配，请重新获取')
      return false
    }
    loading.value = true

    try {
      const { phone, password, smsCode, role, companyName, creditCode } = registerForm

      const registerData: any = {
        phone,
        password,
        smsCode,
        role
      }

      if (role === 'employer') {
        registerData.companyName = companyName
        registerData.creditCode = creditCode
      }

      await register(registerData)

      ElMessage.success('注册成功，请登录')
      router.push('/login')
    } catch (error: any) {
      console.error('注册失败:', error)
      ElMessage.error(error?.response?.data?.message || error?.message || '注册失败')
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
  padding: 36px 40px;
  background: #F7F8FA;
  overflow-y: auto;
}

.auth-form-wrap {
  width: 100%;
  max-width: 580px;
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
  margin: 0 0 24px;
}

/* ===== 短信验证码输入框 + 按钮 ===== */
.sms-code-row {
  display: flex;
  gap: 12px;
  width: 100%;
}

.sms-code-row :deep(.el-input) {
  flex: 1;
  min-width: 0;
}

.sms-send-btn {
  flex-shrink: 0;
  height: 44px;
  padding: 0 18px;
  font-size: 14px;
  white-space: nowrap;
  border-radius: 8px;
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

.auth-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.auth-form :deep(.el-input__wrapper) {
  height: 44px;
  line-height: 44px;
  border-radius: 8px;
  font-size: 14px;
}

.auth-form :deep(.el-input__prefix) {
  left: 8px;
}

.auth-form :deep(.el-input--prefix .el-input__inner) {
  padding-left: 34px;
}

/* ===== 企业额外字段 ===== */
.employer-fields {
  margin-top: 0;
  margin-bottom: 8px;
  padding: 16px 20px 8px;
  background: #f9fbff;
  border: 1px dashed #d6e4ff;
  border-radius: 10px;
}

.employer-fields-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #2563EB;
  margin-bottom: 12px;
}

.employer-fields-header .el-icon {
  font-size: 16px;
}

.employer-fields-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.employer-field-half {
  min-width: 0;
}

.employer-field-half :deep(.el-input--prefix .el-input__inner) {
  padding-left: 32px;
}

/* 过渡动画 */
.slide-down-enter-active,
.slide-down-leave-active {
  transition: all 0.35s ease;
  max-height: 300px;
  overflow: hidden;
  opacity: 1;
}

.slide-down-enter-from,
.slide-down-leave-to {
  max-height: 0;
  opacity: 0;
  margin-top: 0;
  margin-bottom: 0;
  padding: 0;
}

/* 注册按钮 */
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

  .employer-fields {
    padding: 12px 14px 6px;
  }

  .employer-fields-row {
    grid-template-columns: 1fr;
  }
}
</style>
