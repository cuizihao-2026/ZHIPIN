<template>
  <div class="content animate-in">
    <div class="page-header">
      <div>
        <h2 class="page-title">个人设置</h2>
        <p class="page-desc">管理您的个人信息和账户安全</p>
      </div>
    </div>

    <!-- Tab 切换 -->
    <el-tabs v-model="activeTab" class="settings-tabs">
      <!-- 基本信息 -->
      <el-tab-pane label="基本信息" name="profile">
        <div class="card">
          <h3 class="card-title">基本信息</h3>

          <!-- 头像区 -->
          <div class="avatar-section">
            <div v-if="pendingAvatarPreview || user.avatar" class="avatar-circle avatar-circle--image">
              <img :src="pendingAvatarPreview || user.avatar" :alt="user.nickname" />
            </div>
            <div v-else class="avatar-circle">{{ user.nickname ? user.nickname[0] : '' }}</div>
            <div>
              <div class="avatar-name">{{ user.nickname }}</div>
              <div class="avatar-role">求职者 · 已认证</div>
              <el-upload
                class="avatar-uploader"
                :show-file-list="false"
                accept="image/*"
                :before-upload="handleAvatarBeforeUpload"
                :disabled="uploadingAvatar"
              >
                <el-button size="small" plain :loading="uploadingAvatar">{{ uploadingAvatar ? '上传中...' : '更换头像' }}</el-button>
              </el-upload>
              <el-button v-if="pendingAvatarPreview || user.avatar" size="small" plain style="margin-left: 8px" @click="handleRemoveAvatar">移除头像</el-button>
            </div>
          </div>

          <el-form :model="user" label-position="top">
            <el-row :gutter="24">
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="昵称">
                  <el-input v-model="user.nickname" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="性别">
                  <el-select v-model="user.gender" style="width: 100%">
                    <el-option label="未知" value="未知" />
                    <el-option label="男" value="男" />
                    <el-option label="女" value="女" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="所在城市">
                  <el-cascader
                    v-model="cityCascader"
                    :options="cityOptions"
                    :props="{ expandTrigger: 'hover' }"
                    placeholder="请选择省/市"
                    clearable
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="手机号">
                  <el-input v-model="user.phone" disabled placeholder="请在账户安全中修改" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="邮箱">
                  <el-input v-model="user.email" disabled placeholder="请在账户安全中修改" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="个人简介">
              <el-input type="textarea" v-model="user.bio" :rows="5" maxlength="200" show-word-limit class="no-resize-textarea" />
            </el-form-item>
            <div class="form-actions">
              <el-button type="primary" :loading="saving" @click="handleSave">保存修改</el-button>
              <el-button plain @click="handleReset">取消</el-button>
            </div>
          </el-form>
        </div>
      </el-tab-pane>

      <!-- 账户安全 -->
      <el-tab-pane label="账户安全" name="security">
        <div class="card">
          <h3 class="card-title">账户安全</h3>

          <!-- 密码修改 -->
          <div class="security-section">
            <h4 class="section-subtitle">修改密码</h4>
            <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top">
              <el-row :gutter="24">
                <el-col :xs="24" :sm="12" :md="8">
                  <el-form-item label="当前密码" prop="oldPassword">
                    <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
                  </el-form-item>
                </el-col>
                <el-col :xs="24" :sm="12" :md="8">
                  <el-form-item label="新密码" prop="newPassword">
                    <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="至少 6 位" />
                  </el-form-item>
                </el-col>
                <el-col :xs="24" :sm="12" :md="8">
                  <el-form-item label="确认新密码" prop="confirmPassword">
                    <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-button type="primary" size="small" :loading="changingPassword" @click="handleChangePassword">更新密码</el-button>
            </el-form>
          </div>

          <!-- 绑定手机 -->
          <div class="security-section">
            <h4 class="section-subtitle">绑定手机</h4>
            <div class="security-row">
              <div>
                <span>已绑定：</span>
                <span v-if="user.phone">{{ maskedPhone(user.phone) }}</span>
                <span v-else style="color: #909399">未绑定</span>
                <el-tag v-if="user.phone" type="success" size="small" style="margin-left: 8px">已验证</el-tag>
              </div>
              <el-button size="small" plain @click="openChangePhoneDialog">更换手机</el-button>
            </div>
          </div>

          <!-- 绑定邮箱 -->
          <div class="security-section" style="border-bottom: none; margin-bottom: 0; padding-bottom: 0">
            <h4 class="section-subtitle">绑定邮箱</h4>
            <div class="security-row">
              <div>
                <span>已绑定：</span>
                <span v-if="user.email">{{ user.email }}</span>
                <span v-else style="color: #909399">未绑定</span>
                <el-tag v-if="user.email" type="success" size="small" style="margin-left: 8px">已验证</el-tag>
              </div>
              <el-button size="small" plain @click="openChangeEmailDialog">更换邮箱</el-button>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- 通知设置 -->
      <el-tab-pane label="通知设置" name="notify">
        <div class="card">
          <h3 class="card-title">通知设置</h3>

          <div class="notify-list">
            <div v-for="(item, i) in notifySettings" :key="i" class="notify-item" :class="{ 'no-border': i === notifySettings.length - 1 }">
              <div>
                <div class="notify-title">{{ item.title }}</div>
                <div class="notify-desc">{{ item.desc }}</div>
              </div>
              <el-switch v-model="item.checked" />
            </div>
          </div>

          <div style="margin-top: 24px">
            <el-button type="primary" size="small">保存设置</el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 更换手机弹窗 -->
    <el-dialog v-model="phoneDialogVisible" title="更换手机" width="420px" @close="handlePhoneDialogClose">
      <el-form ref="phoneFormRef" :model="phoneForm" :rules="phoneRules" label-width="80px">
        <el-form-item label="新手机号" prop="phone">
          <el-input v-model="phoneForm.phone" placeholder="请输入新手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="验证码" prop="smsCode">
          <div class="sms-code-row">
            <el-input
              v-model="phoneForm.smsCode"
              placeholder="请输入 6 位验证码"
              maxlength="6"
              clearable
            />
            <el-button
              class="sms-send-btn"
              :disabled="phoneSmsCountdown > 0 || phoneSendingSms"
              :loading="phoneSendingSms"
              @click="handlePhoneSendSms"
            >
              {{ phoneSmsCountdown > 0 ? `${phoneSmsCountdown}s 后重试` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="phoneDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="phoneSaving" @click="handleChangePhone">确定</el-button>
      </template>
    </el-dialog>

    <!-- 更换邮箱弹窗 -->
    <el-dialog v-model="emailDialogVisible" title="更换邮箱" width="420px">
      <el-form ref="emailFormRef" :model="emailForm" :rules="emailRules" label-width="80px">
        <el-form-item label="新邮箱" prop="email">
          <el-input v-model="emailForm.email" placeholder="请输入新邮箱" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="emailDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="emailSaving" @click="handleChangeEmail">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import type { NotifySetting } from '@/types'
import { updateProfile, changePassword, type UserInfo } from '@/api/auth'
import { uploadImage, getFullUrl } from '@/api/upload'
import { getCities, type CityInfo } from '@/api/city'
import { sendSmsCode, verifySmsCode } from '@/api/sms'
import { useCaptcha } from '@/composables/useCaptcha'

const activeTab = ref('profile')
const saving = ref(false)
const uploadingAvatar = ref(false)

const userId = ref<number>(0)

const pendingAvatarFile = ref<File | null>(null)
const pendingAvatarPreview = ref<string>('')
const removeAvatarFlag = ref<boolean>(false)

const user = reactive({
  nickname: '',
  gender: '未知',
  city: '北京',
  phone: '',
  email: '',
  avatar: '',
  bio: '',
})

const originalUser = reactive({
  nickname: '',
  gender: '未知',
  city: '北京',
  phone: '',
  email: '',
  avatar: '',
  bio: '',
})

function loadUserFromStorage() {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      userId.value = storedUser.id || 0
      user.nickname = storedUser.nickname || storedUser.phone || ''
      user.gender = storedUser.gender || '未知'
      user.city = storedUser.city || '北京'
      user.phone = storedUser.phone || ''
      user.email = storedUser.email || ''
      user.avatar = storedUser.avatar || ''
      user.bio = storedUser.bio || ''

      originalUser.nickname = user.nickname
      originalUser.gender = user.gender
      originalUser.city = user.city
      originalUser.phone = user.phone
      originalUser.email = user.email
      originalUser.avatar = user.avatar
      originalUser.bio = user.bio
    }
  } catch (e) {
    console.error('Failed to load user from storage:', e)
  }
}

async function handleAvatarBeforeUpload(file: File) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能选择图片文件')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }

  const reader = new FileReader()
  reader.onload = (e) => {
    pendingAvatarPreview.value = e.target?.result as string
  }
  reader.readAsDataURL(file)
  pendingAvatarFile.value = file
  removeAvatarFlag.value = false
  ElMessage.success('已选择图片，点击"保存修改"后上传到服务器')

  return false
}

function handleRemoveAvatar() {
  pendingAvatarFile.value = null
  pendingAvatarPreview.value = ''
  user.avatar = ''
  removeAvatarFlag.value = true
  ElMessage.info('头像已移除，点击"保存修改"后生效')
}

function updateLocalStorage(userInfo: UserInfo) {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      const updatedUser = {
        ...storedUser,
        id: userInfo.id,
        nickname: userInfo.nickname,
        gender: userInfo.gender,
        city: userInfo.city,
        phone: userInfo.phone,
        email: userInfo.email,
        avatar: getFullUrl(userInfo.avatar || ''),
        bio: userInfo.bio || '',
      }
      localStorage.setItem('zhipin_user', JSON.stringify(updatedUser))
    }
  } catch (e) {
    console.error('Failed to update localStorage:', e)
  }
}

async function handleSave() {
  if (!userId.value) {
    ElMessage.error('用户信息异常，请重新登录')
    return
  }

  saving.value = true
  try {
    let finalAvatarUrl = user.avatar

    if (pendingAvatarFile.value) {
      uploadingAvatar.value = true
      const uploadRes = await uploadImage(pendingAvatarFile.value)
      uploadingAvatar.value = false
      if (uploadRes && uploadRes.data && uploadRes.data.url) {
        finalAvatarUrl = getFullUrl(uploadRes.data.url)
      } else {
        ElMessage.error('头像上传失败，请重试')
        return
      }
    } else if (removeAvatarFlag.value) {
      finalAvatarUrl = ''
    }

    const res = await updateProfile({
      id: userId.value,
      role: 'jobseeker',
      nickname: user.nickname,
      gender: user.gender,
      city: user.city,
      avatar: finalAvatarUrl,
      bio: user.bio,
    })

    if (res && res.code === 200) {
      ElMessage.success('保存成功')
      user.avatar = finalAvatarUrl
      pendingAvatarFile.value = null
      pendingAvatarPreview.value = ''
      removeAvatarFlag.value = false

      if (res.data) {
        updateLocalStorage(res.data)
      }

      originalUser.nickname = user.nickname
      originalUser.gender = user.gender
      originalUser.city = user.city
      originalUser.phone = user.phone
      originalUser.email = user.email
      originalUser.avatar = user.avatar
      originalUser.bio = user.bio
    } else {
      ElMessage.error(res?.message || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
    uploadingAvatar.value = false
  }
}

function handleReset() {
  user.nickname = originalUser.nickname
  user.gender = originalUser.gender
  user.city = originalUser.city
  user.phone = originalUser.phone
  user.email = originalUser.email
  user.avatar = originalUser.avatar
  user.bio = originalUser.bio
  pendingAvatarFile.value = null
  pendingAvatarPreview.value = ''
  removeAvatarFlag.value = false
}

// ===== 密码修改 =====
const changingPassword = ref(false)
const passwordFormRef = ref<FormInstance>()
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const validateNewPassword = (rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请输入新密码'))
  } else if (value.length < 6) {
    callback(new Error('新密码至少 6 位'))
  } else if (value === passwordForm.oldPassword) {
    callback(new Error('新密码不能与当前密码相同'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [{ required: true, validator: validateNewPassword, trigger: 'blur' }],
  confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }],
}

async function handleChangePassword() {
  if (!passwordFormRef.value) return
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) return

  if (!userId.value) {
    ElMessage.error('未获取到用户信息')
    return
  }

  changingPassword.value = true
  try {
    const res = await changePassword({
      id: userId.value,
      role: 'jobseeker',
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    if (res && res.code === 200) {
      ElMessage.success('密码修改成功，请重新登录')
      passwordForm.oldPassword = ''
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
      passwordFormRef.value?.resetFields()
      // 1.5 秒后跳登录
      setTimeout(() => {
        localStorage.removeItem('zhipin_token')
        localStorage.removeItem('zhipin_user')
        window.location.href = '/login'
      }, 1500)
    } else {
      ElMessage.error(res?.message || '密码修改失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '密码修改失败')
  } finally {
    changingPassword.value = false
  }
}

// ===== 更换手机 =====
const phoneDialogVisible = ref(false)
const phoneSaving = ref(false)
const phoneSendingSms = ref(false)
const phoneSmsCountdown = ref(0)
let phoneSmsTimer: number | null = null
const phoneFormRef = ref<FormInstance>()
const phoneForm = reactive({ phone: '', smsCode: '' })

const { showCaptcha, captchaVerifyParam } = useCaptcha()
const phoneRules: FormRules = {
  phone: [
    { required: true, message: '请输入新手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
  ],
  smsCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { len: 6, message: '验证码为 6 位数字', trigger: 'blur' },
  ],
}

function openChangePhoneDialog() {
  phoneForm.phone = user.phone || ''
  phoneForm.smsCode = ''
  if (phoneSmsTimer) clearInterval(phoneSmsTimer)
  phoneSmsCountdown.value = 0
  phoneDialogVisible.value = true
}

function handlePhoneDialogClose() {
  if (phoneSmsTimer) clearInterval(phoneSmsTimer)
  phoneSmsCountdown.value = 0
}

function startPhoneCountdown(seconds: number) {
  phoneSmsCountdown.value = seconds
  if (phoneSmsTimer) clearInterval(phoneSmsTimer)
  phoneSmsTimer = window.setInterval(() => {
    phoneSmsCountdown.value--
    if (phoneSmsCountdown.value <= 0 && phoneSmsTimer) {
      clearInterval(phoneSmsTimer)
      phoneSmsTimer = null
    }
  }, 1000)
}

async function handlePhoneSendSms() {
  if (!/^1[3-9]\d{9}$/.test(phoneForm.phone)) {
    ElMessage.warning('请先输入正确的新手机号')
    return
  }
  // 先弹出滑块验证，传入业务验证函数
  try {
    await showCaptcha(async (param: string) => {
      phoneSendingSms.value = true
      try {
        const res = await sendSmsCode({ phone: phoneForm.phone, purpose: 'change_phone', captchaVerifyParam: param })
        if (res && res.code === 200) {
          ElMessage.success('验证码已发送')
          startPhoneCountdown(60)
          return true
        }
        return false
      } catch {
        return false
      } finally {
        phoneSendingSms.value = false
      }
    })
  } catch {
    // 超时等情况
  }
}

async function handleChangePhone() {
  if (!phoneFormRef.value) return
  const valid = await phoneFormRef.value.validate().catch(() => false)
  if (!valid) return

  phoneSaving.value = true
  try {
    // 先校验验证码
    await verifySmsCode({
      phone: phoneForm.phone,
      purpose: 'change_phone',
      code: phoneForm.smsCode,
    })

    const res = await updateProfile({
      id: userId.value,
      role: 'jobseeker',
      phone: phoneForm.phone,
    })
    if (res && res.code === 200) {
      ElMessage.success('手机号已更新')
      user.phone = phoneForm.phone
      originalUser.phone = phoneForm.phone
      if (res.data) updateLocalStorage(res.data)
      phoneDialogVisible.value = false
    } else {
      ElMessage.error(res?.message || '更新失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '更新失败')
  } finally {
    phoneSaving.value = false
  }
}

// ===== 更换邮箱 =====
const emailDialogVisible = ref(false)
const emailSaving = ref(false)
const emailFormRef = ref<FormInstance>()
const emailForm = reactive({ email: '' })
const emailRules: FormRules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' },
  ],
}

function openChangeEmailDialog() {
  emailForm.email = user.email || ''
  emailDialogVisible.value = true
}

async function handleChangeEmail() {
  if (!emailFormRef.value) return
  const valid = await emailFormRef.value.validate().catch(() => false)
  if (!valid) return

  emailSaving.value = true
  try {
    const res = await updateProfile({
      id: userId.value,
      role: 'jobseeker',
      email: emailForm.email,
    })
    if (res && res.code === 200) {
      ElMessage.success('邮箱已更新')
      user.email = emailForm.email
      originalUser.email = emailForm.email
      if (res.data) updateLocalStorage(res.data)
      emailDialogVisible.value = false
    } else {
      ElMessage.error(res?.message || '更新失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '更新失败')
  } finally {
    emailSaving.value = false
  }
}

// 手机号脱敏
function maskedPhone(phone: string): string {
  if (!phone || phone.length !== 11) return phone
  return phone.slice(0, 3) + '****' + phone.slice(7)
}

onMounted(async () => {
  loadUserFromStorage()
  loadCities()
})

onUnmounted(() => {
  if (phoneSmsTimer) clearInterval(phoneSmsTimer)
})

const cities = ref<CityInfo[]>([])
const cityOptions = ref<any[]>([])
const cityCascader = ref<string[]>([])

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

function syncCityFromCascader() {
  if (cityCascader.value && cityCascader.value.length === 2) {
    user.city = cityCascader.value[1]
  } else {
    user.city = ''
  }
}

function syncCascaderFromCity(cityName: string) {
  const match = cities.value.find(c => c.name === cityName)
  if (match) {
    const province = match.province || match.name
    cityCascader.value = [province, match.name]
  } else {
    cityCascader.value = []
  }
}

async function loadCities() {
  try {
    const res = await getCities()
    if (res && res.code === 200) {
      cities.value = res.data || []
      cityOptions.value = buildCityOptions(cities.value)
      if (user.city) {
        syncCascaderFromCity(user.city)
      }
    }
  } catch (e) {
    console.error('加载城市列表失败:', e)
  }
}

watch(cityCascader, (val) => {
  syncCityFromCascader()
})

const notifySettings = ref<NotifySetting[]>([
  { title: '职位推荐通知', desc: '当有新的匹配职位推荐时通知您', checked: true },
  { title: '申请状态更新', desc: '当您的申请被企业查看或回复时通知', checked: true },
  { title: '面试邀请通知', desc: '收到面试邀请时立即通知', checked: true },
  { title: '系统公告', desc: '平台活动、功能更新等系统消息', checked: false },
  { title: '邮件通知', desc: '同时通过邮件发送重要通知', checked: false },
])
</script>

<style scoped>
.settings-tabs :deep(.el-tabs__header) {
  margin-bottom: 24px;
}

.card {
  width: 100%;
}

.card-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--fg);
  margin-bottom: 20px;
}

.avatar-section {
  display: flex;
  align-items: center;
  gap: 24px;
  margin-bottom: 32px;
  padding-bottom: 28px;
  border-bottom: 1px solid var(--border);
}

.avatar-circle {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: var(--primary-soft);
  color: var(--primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  font-size: 32px;
  flex-shrink: 0;
  overflow: hidden;
}

.avatar-circle--image {
  padding: 0;
  background: transparent;
}

.avatar-circle--image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-name {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 6px;
}

.avatar-role {
  font-size: 14px;
  color: var(--fg-tertiary);
  margin-bottom: 12px;
}

.avatar-uploader {
  display: inline-block;
}

.security-section {
  margin-bottom: 32px;
  padding-bottom: 28px;
  border-bottom: 1px solid var(--border);
}

.section-subtitle {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 20px;
}

.security-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notify-list {
  width: 100%;
}

.notify-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0;
  border-bottom: 1px solid var(--border);
}

.notify-item.no-border {
  border-bottom: none;
}

.notify-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--fg);
  margin-bottom: 4px;
}

.notify-desc {
  font-size: 14px;
  color: var(--fg-tertiary);
}

.form-actions {
  display: flex;
  gap: 16px;
  margin-top: 16px;
}

.no-resize-textarea :deep(textarea) {
  resize: none;
}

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
  height: 40px;
  padding: 0 16px;
  font-size: 14px;
  white-space: nowrap;
  border-radius: 8px;
}
</style>
