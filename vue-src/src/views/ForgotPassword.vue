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
        <h2 class="auth-form-title">找回密码</h2>
        <p class="auth-form-subtitle">请输入注册时使用的手机号，我们将发送验证码</p>

        <!-- 步骤指示器 -->
        <div class="step-indicator">
          <div
            class="step-item"
            :class="{
              'step-item--active': step === 1,
              'step-item--completed': step > 1
            }"
          >
            <div class="step-circle">
              <el-icon v-if="step > 1"><Check /></el-icon>
              <span v-else>1</span>
            </div>
            <span class="step-label">验证手机</span>
          </div>

          <div
            class="step-line"
            :class="{ 'step-line--completed': step > 1 }"
          ></div>

          <div
            class="step-item"
            :class="{
              'step-item--active': step === 2,
              'step-item--completed': step > 2
            }"
          >
            <div class="step-circle">
              <el-icon v-if="step > 2"><Check /></el-icon>
              <span v-else>2</span>
            </div>
            <span class="step-label">输入验证码</span>
          </div>

          <div
            class="step-line"
            :class="{ 'step-line--completed': step > 2 }"
          ></div>

          <div
            class="step-item"
            :class="{
              'step-item--active': step === 3,
              'step-item--completed': step > 3
            }"
          >
            <div class="step-circle">
              <span>3</span>
            </div>
            <span class="step-label">重设密码</span>
          </div>
        </div>

        <!-- Step 1: 验证手机 -->
        <transition name="step-fade" mode="out-in">
          <div v-if="step === 1" key="step1" class="step-content">
            <el-form
              ref="phoneFormRef"
              :model="phoneForm"
              :rules="phoneRules"
              label-position="top"
              size="large"
              class="auth-form"
              @submit.prevent="handleSendCode"
            >
              <el-form-item label="账户类型" prop="role">
                <el-radio-group v-model="phoneForm.role" class="full-width-radio">
                  <el-radio-button value="jobseeker" size="large">求职者</el-radio-button>
                  <el-radio-button value="employer" size="large">企业</el-radio-button>
                </el-radio-group>
              </el-form-item>

              <el-form-item label="手机号" prop="phone">
                <el-input
                  v-model="phoneForm.phone"
                  placeholder="请输入注册时使用的手机号"
                  :prefix-icon="Iphone"
                  clearable
                  maxlength="11"
                ></el-input>
              </el-form-item>

              <el-form-item class="auth-form-action">
                <el-button
                  type="primary"
                  class="auth-submit-btn"
                  :loading="sendingCode"
                  @click="handleSendCode"
                >
                  {{ sendingCode ? '发送中...' : '发送验证码' }}
                </el-button>
              </el-form-item>
            </el-form>
          </div>

          <!-- Step 2: 输入验证码 -->
          <div v-else-if="step === 2" key="step2" class="step-content">
            <el-alert
              :title="'验证码已发送至 ' + maskedPhone + '，请查收'"
              type="success"
              show-icon
              :closable="false"
              class="step-alert"
            ></el-alert>

            <el-form
              ref="codeFormRef"
              :model="codeForm"
              :rules="codeRules"
              label-position="top"
              size="large"
              class="auth-form"
              @submit.prevent="handleVerifyCode"
            >
              <el-form-item label="验证码" prop="code">
                <div class="code-input-row">
                  <el-input
                    v-model="codeForm.code"
                    placeholder="请输入 6 位验证码"
                    :prefix-icon="Message"
                    clearable
                    maxlength="6"
                    class="code-input"
                  ></el-input>
                  <el-button
                    link
                    class="resend-btn"
                    :disabled="resendCooldown > 0"
                    @click="handleResend"
                  >
                    {{ resendCooldown > 0 ? '重新发送(' + resendCooldown + 's)' : '重新发送' }}
                  </el-button>
                </div>
              </el-form-item>

              <el-form-item class="auth-form-action">
                <el-button
                  type="primary"
                  class="auth-submit-btn"
                  @click="handleVerifyCode"
                >
                  验 证
                </el-button>
              </el-form-item>
            </el-form>
          </div>

          <!-- Step 3: 重设密码 -->
          <div v-else-if="step === 3" key="step3" class="step-content">
            <el-form
              ref="passwordFormRef"
              :model="passwordForm"
              :rules="passwordRules"
              label-position="top"
              size="large"
              class="auth-form"
              @submit.prevent="handleResetPassword"
            >
              <el-form-item label="新密码" prop="newPassword">
                <el-input
                  v-model="passwordForm.newPassword"
                  type="password"
                  placeholder="请输入新密码（至少 6 位）"
                  :prefix-icon="Lock"
                  show-password
                ></el-input>
              </el-form-item>

              <el-form-item label="确认新密码" prop="confirmPassword">
                <el-input
                  v-model="passwordForm.confirmPassword"
                  type="password"
                  placeholder="请再次输入新密码"
                  :prefix-icon="Lock"
                  show-password
                  @keyup.enter="handleResetPassword"
                ></el-input>
              </el-form-item>

              <el-form-item class="auth-form-action">
                <el-button
                  type="primary"
                  class="auth-submit-btn"
                  :loading="reseting"
                  @click="handleResetPassword"
                >
                  {{ reseting ? '重置中...' : '确认重置' }}
                </el-button>
              </el-form-item>
            </el-form>
          </div>
        </transition>

        <!-- 底部链接 -->
        <div class="auth-form-footer">
          <router-link to="/login" class="auth-link">
            <el-icon><ArrowLeft /></el-icon>
            返回登录
          </router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import {
  Lightning, Aim, CircleCheck, Check, Lock,
  Iphone, Message, ArrowLeft, User
} from '@element-plus/icons-vue'
import { ElMessage, ElForm } from 'element-plus'
import type { FormRules } from 'element-plus'
import { sendSmsCode } from '@/api/sms'
import { resetPassword } from '@/api/auth'
import { useCaptcha } from '@/composables/useCaptcha'

const router = useRouter()

const phoneFormRef = ref<InstanceType<typeof ElForm>>()
const codeFormRef = ref<InstanceType<typeof ElForm>>()
const passwordFormRef = ref<InstanceType<typeof ElForm>>()

const step = ref(1)
const resendCooldown = ref(0)
const sendingCode = ref(false)
const reseting = ref(false)
let resendTimer: ReturnType<typeof setInterval> | null = null

const { showCaptcha, captchaVerifyParam } = useCaptcha()

const phoneForm = reactive({
  phone: '',
  role: 'jobseeker'
})

const phoneRules: FormRules = {
  phone: [
    { required: true, validator: validatePhone, trigger: 'blur' }
  ],
  role: [
    { required: true, message: '请选择账户类型', trigger: 'change' }
  ]
}

const codeForm = reactive({
  code: ''
})

const codeRules: FormRules = {
  code: [
    { required: true, validator: validateCode, trigger: 'blur' }
  ]
}

const passwordForm = reactive({
  newPassword: '',
  confirmPassword: ''
})

const passwordRules: FormRules = {
  newPassword: [
    { required: true, validator: validateNewPassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const maskedPhone = computed(() => {
  const phone = phoneForm.phone
  if (phone.length === 11) {
    return phone.substring(0, 3) + '****' + phone.substring(7)
  }
  return phone
})

function validatePhone(rule: any, value: string, callback: any) {
  if (value === '') {
    callback(new Error('请输入手机号'))
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('请输入正确的手机号'))
  } else {
    callback()
  }
}

function validateCode(rule: any, value: string, callback: any) {
  if (value === '') {
    callback(new Error('请输入验证码'))
  } else if (value.length !== 6) {
    callback(new Error('验证码为 6 位数字'))
  } else {
    callback()
  }
}

function validateNewPassword(rule: any, value: string, callback: any) {
  if (value === '') {
    callback(new Error('请输入新密码'))
  } else if (value.length < 6) {
    callback(new Error('密码长度不能少于 6 位'))
  } else {
    callback()
  }
}

function validateConfirmPassword(rule: any, value: string, callback: any) {
  if (value === '') {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

onBeforeUnmount(() => {
  if (resendTimer) {
    clearInterval(resendTimer)
  }
})

function handleSendCode() {
  (phoneFormRef.value as any)?.validate(async (valid: boolean) => {
    if (!valid) return
    // 先弹出滑块验证，传入业务验证函数
    try {
      await showCaptcha(async (param: string) => {
        sendingCode.value = true
        try {
          const res = await sendSmsCode({ phone: phoneForm.phone, purpose: 'reset', captchaVerifyParam: param })
          if (res && (res.code === 200 || res.code === 0)) {
            step.value = 2
            startCooldown()
            ElMessage.success('验证码已发送')
            return true
          }
          return false
        } catch {
          return false
        } finally {
          sendingCode.value = false
        }
      })
    } catch {
      // 超时等情况
    }
  })
}

function handleVerifyCode() {
  (codeFormRef.value as any)?.validate((valid: boolean) => {
    if (!valid) return
    step.value = 3
  })
}

function handleResetPassword() {
  (passwordFormRef.value as any)?.validate(async (valid: boolean) => {
    if (!valid) return
    reseting.value = true
    try {
      const res = await resetPassword({
        phone: phoneForm.phone,
        smsCode: codeForm.code,
        newPassword: passwordForm.newPassword,
        role: phoneForm.role
      })
      if (res && (res.code === 200 || res.code === 0)) {
        ElMessage.success('密码重置成功，请重新登录')
        setTimeout(() => router.push('/login'), 1500)
        resetAll()
      } else {
        ElMessage.error(res?.message || '重置失败')
      }
    } catch (e: any) {
      ElMessage.error(e?.message || '重置失败')
    } finally {
      reseting.value = false
    }
  })
}

function handleResend() {
  if (resendCooldown.value > 0) return
  sendSmsCode({ phone: phoneForm.phone, purpose: 'reset' }).then(res => {
    if (res && (res.code === 200 || res.code === 0)) {
      startCooldown()
      ElMessage.success('验证码已重新发送')
    } else {
      ElMessage.error(res?.message || '发送失败')
    }
  }).catch(() => {
    ElMessage.error('发送失败')
  })
}

function startCooldown() {
  resendCooldown.value = 60
  if (resendTimer) {
    clearInterval(resendTimer)
  }
  resendTimer = setInterval(() => {
    resendCooldown.value--
    if (resendCooldown.value <= 0) {
      if (resendTimer) {
        clearInterval(resendTimer)
      }
      resendTimer = null
    }
  }, 1000)
}

function resetAll() {
  step.value = 1
  phoneForm.phone = ''
  codeForm.code = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  if (resendTimer) {
    clearInterval(resendTimer)
    resendTimer = null
  }
  resendCooldown.value = 0
  nextTick(() => {
    phoneFormRef.value?.clearValidate()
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
  color: var(--fg-tertiary);
  margin: 0 0 28px;
}

/* ===== 步骤指示器 ===== */
.step-indicator {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  margin-bottom: 32px;
  padding: 0 8px;
}

.step-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  position: relative;
}

.step-circle {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  background: #e8e8e8;
  color: #bfbfbf;
  transition: all 0.35s ease;
  flex-shrink: 0;
}

.step-item--active .step-circle {
  background: var(--primary);
  color: #fff;
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.35);
}

.step-item--completed .step-circle {
  background: #52c41a;
  color: #fff;
  box-shadow: 0 2px 8px rgba(82, 196, 26, 0.30);
}

.step-label {
  font-size: 12px;
  color: #bfbfbf;
  white-space: nowrap;
  transition: color 0.35s ease;
}

.step-item--active .step-label {
  color: var(--primary);
  font-weight: 600;
}

.step-item--completed .step-label {
  color: #52c41a;
  font-weight: 500;
}

.step-line {
  flex: 1;
  height: 2px;
  background: #e8e8e8;
  margin: 15px 12px 0;
  min-width: 40px;
  transition: background 0.35s ease;
}

.step-line--completed {
  background: #52c41a;
}

/* ===== 步骤内容区域 ===== */
.step-content {
  min-height: 200px;
}

.step-alert {
  margin-bottom: 24px;
}

.step-alert :deep(.el-alert__title) {
  font-size: 13px;
}

/* ===== 验证码输入行 ===== */
.code-input-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.code-input {
  flex: 1;
}

.resend-btn {
  flex-shrink: 0;
  font-size: 14px;
  color: var(--primary);
  padding: 0;
  white-space: nowrap;
}

.resend-btn:hover {
  color: var(--primary-hover);
}

.resend-btn.is-disabled {
  color: #bfbfbf;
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
  margin-bottom: 20px;
}

.auth-form :deep(.el-input__wrapper) {
  height: 46px;
  line-height: 46px;
  border-radius: 8px;
  font-size: 14px;
}

.full-width-radio {
  display: flex;
  width: 100%;
}

.full-width-radio :deep(.el-radio-button) {
  flex: 1;
}

.full-width-radio :deep(.el-radio-button__inner) {
  width: 100%;
  justify-content: center;
}

.auth-form :deep(.el-input__prefix) {
  left: 12px;
}

.auth-form :deep(.el-input--prefix .el-input__inner) {
  padding-left: 40px;
}

/* 提交按钮 */
.auth-form-action {
  margin-bottom: 0 !important;
  margin-top: 8px;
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
  margin-top: 28px;
  font-size: 14px;
  color: var(--fg-tertiary);
}

.auth-link {
  color: var(--primary);
  font-weight: 500;
  text-decoration: none;
  transition: opacity 0.2s;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.auth-link:hover {
  opacity: 0.75;
}

/* ===== 步骤切换过渡动画 ===== */
.step-fade-enter-active,
.step-fade-leave-active {
  transition: all 0.3s ease;
}

.step-fade-enter-from {
  opacity: 0;
  transform: translateX(20px);
}

.step-fade-leave-to {
  opacity: 0;
  transform: translateX(-20px);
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

  .step-indicator {
    padding: 0;
  }

  .step-label {
    font-size: 11px;
  }

  .step-line {
    min-width: 24px;
    margin: 15px 6px 0;
  }
}
</style>
