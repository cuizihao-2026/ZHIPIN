<template>
  <div class="content animate-in">
    <div class="page-header">
      <div>
        <h2 class="page-title">企业设置</h2>
        <p class="page-desc">管理企业信息、联系方式和账户安全</p>
      </div>
    </div>

    <!-- Tab 切换 -->
    <el-tabs v-model="activeTab" class="settings-tabs">
      <!-- 企业信息 -->
      <el-tab-pane label="企业信息" name="company">
        <div class="card">
          <h3 class="card-title">企业信息</h3>

          <!-- 头像区 -->
          <div class="avatar-section">
            <div v-if="logoPreview || company.logo" class="avatar-circle avatar-circle--image">
              <img :src="logoPreview || company.logo" :alt="company.name" />
            </div>
            <div v-else class="avatar-circle">{{ company.name ? company.name[0] : '企' }}</div>
            <div>
              <div class="avatar-name">{{ company.name || '企业名称' }}</div>
              <div class="avatar-role">已认证企业</div>
              <el-upload
                class="avatar-uploader"
                :show-file-list="false"
                accept="image/*"
                :before-upload="handleLogoBeforeUpload"
                :disabled="uploadingLogo"
              >
                <el-button size="small" plain :loading="uploadingLogo">{{ uploadingLogo ? '上传中...' : '更换 Logo' }}</el-button>
              </el-upload>
              <el-button v-if="logoPreview || company.logo" size="small" plain style="margin-left: 8px" @click="handleRemoveLogo">移除 Logo</el-button>
            </div>
          </div>

          <el-form :model="company" label-position="top">
            <el-row :gutter="24">
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="企业名称">
                  <el-input v-model="company.name" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="统一社会信用代码">
                  <el-input v-model="company.creditCode" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="所属行业">
                  <el-select v-model="company.industry" style="width: 100%">
                    <el-option v-for="ind in industries" :key="ind" :label="ind" :value="ind" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="企业规模">
                  <el-select v-model="company.scale" style="width: 100%">
                    <el-option v-for="s in scales" :key="s" :label="s" :value="s" />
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
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="详细地址">
                  <el-input v-model="company.address" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="联系人姓名">
                  <el-input v-model="contact.name" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="联系人职位">
                  <el-input v-model="contact.position" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="企业官网">
                  <el-input v-model="contact.website" placeholder="https://" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="24">
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="联系电话">
                  <el-input v-model="contact.phone" disabled placeholder="请在账户安全中修改" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :sm="12" :md="8">
                <el-form-item label="企业邮箱">
                  <el-input v-model="contact.email" disabled placeholder="请在账户安全中修改" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="企业简介">
              <el-input type="textarea" v-model="company.description" :rows="4" maxlength="200" show-word-limit class="no-resize-textarea" />
            </el-form-item>
            <div class="form-actions">
              <el-button type="primary" :loading="savingCompany" @click="handleSaveCompany">保存修改</el-button>
              <el-button plain @click="handleResetCompany">取消</el-button>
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

          <!-- 企业邮箱 -->
          <div class="security-section" style="border-bottom: none; margin-bottom: 0; padding-bottom: 0">
            <h4 class="section-subtitle">企业邮箱</h4>
            <div class="security-row">
              <div>
                <span>已认证：</span>
                <span v-if="user.email">{{ user.email }}</span>
                <span v-else style="color: #909399">未认证</span>
                <el-tag v-if="user.email" type="success" size="small" style="margin-left: 8px">已认证</el-tag>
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

          <div v-for="(item, i) in notifySettings" :key="i" class="notify-item" :class="{ 'no-border': i === notifySettings.length - 1 }">
            <div>
              <div class="notify-title">{{ item.title }}</div>
              <div class="notify-desc">{{ item.desc }}</div>
            </div>
            <el-switch v-model="item.checked" />
          </div>

          <div style="margin-top: 20px">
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
import type { NotifySetting, Company, CompanyContact } from '@/types'
import { getCities, type CityInfo } from '@/api/city'
import { updateProfile, changePassword, type UserInfo } from '@/api/auth'
import { sendSmsCode, verifySmsCode } from '@/api/sms'
import { useCaptcha } from '@/composables/useCaptcha'
import { uploadImage } from '@/api/upload'

// ─── 当前选项卡 ──────────────────────────────────────────────────────────────
const activeTab = ref('company')

// ─── 企业信息 ────────────────────────────────────────────────────────────────
const company = reactive<Company>({
  id: 0,
  name: '',
  creditCode: '',
  industry: '',
  scale: '',
  city: '',
  address: '',
  description: '',
})

// ─── 联系方式 ────────────────────────────────────────────────────────────────
const contact = reactive<CompanyContact>({
  name: '',
  position: '',
  phone: '',
  email: '',
  website: '',
})

const logoPreview = ref('')
const uploadingLogo = ref(false)
const logoFile = ref<File | null>(null)
const removeLogoFlag = ref(false)
const initialCompany = ref('')
const initialContact = ref('')

async function handleLogoBeforeUpload(file: File) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) { ElMessage.error('只能选择图片文件'); return false }
  if (!isLt5M) { ElMessage.error('图片大小不能超过 5MB'); return false }
  const reader = new FileReader()
  reader.onload = (e) => { logoPreview.value = e.target?.result as string }
  reader.readAsDataURL(file)
  logoFile.value = file
  removeLogoFlag.value = false
  ElMessage.success('已选择图片，点击"保存修改"后上传到服务器')
  return false
}

function handleRemoveLogo() {
  logoFile.value = null
  logoPreview.value = ''
  company.logo = ''
  removeLogoFlag.value = true
  ElMessage.info('Logo 已移除，点击"保存修改"后生效')
}

// ─── 保存原始数据用于取消重置

// ─── 当前登录账号（用于账户安全模块） ────────────────────────────────────────
const userId = ref<number>(0)
const user = reactive({
  phone: '',
  email: '',
})
const originalUser = reactive({
  phone: '',
  email: '',
})

function loadUserFromStorage() {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr) as UserInfo
      userId.value = storedUser.id || 0
      user.phone = storedUser.phone || ''
      user.email = storedUser.email || ''
      originalUser.phone = user.phone
      originalUser.email = user.email

      // 企业信息
      company.id = storedUser.id || 0
      company.name = storedUser.companyName || ''
      company.creditCode = storedUser.creditCode || ''
      company.industry = storedUser.industry || ''
      company.scale = storedUser.scale || ''
      company.city = storedUser.companyCity || ''
      company.address = storedUser.address || ''
      company.description = storedUser.description || ''

      // 联系方式
      contact.name = storedUser.contactName || ''
      contact.position = storedUser.contactPosition || ''
      contact.phone = storedUser.phone || ''
      contact.email = storedUser.email || ''
      contact.website = storedUser.website || ''

      // 保存快照用于取消重置
      initialCompany.value = JSON.stringify({ ...company })
      initialContact.value = JSON.stringify({ ...contact })
    }
  } catch (e) {
    console.error('Failed to load user from storage:', e)
  }
}

function handleResetCompany() {
  if (initialCompany.value) {
    Object.assign(company, JSON.parse(initialCompany.value))
  }
  if (initialContact.value) {
    Object.assign(contact, JSON.parse(initialContact.value))
  }
  if (company.city) syncCascaderFromCity(company.city)
}


// ─── 密码修改 ────────────────────────────────────────────────────────────────
const changingPassword = ref(false)
const passwordFormRef = ref<FormInstance>()
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})
const validateNewPassword = (_: any, value: string, callback: any) => {
  if (!value) callback(new Error('请输入新密码'))
  else if (value.length < 6) callback(new Error('新密码至少 6 位'))
  else if (value === passwordForm.oldPassword) callback(new Error('新密码不能与当前密码相同'))
  else callback()
}
const validateConfirmPassword = (_: any, value: string, callback: any) => {
  if (!value) callback(new Error('请再次输入新密码'))
  else if (value !== passwordForm.newPassword) callback(new Error('两次输入的密码不一致'))
  else callback()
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
  if (!userId.value) { ElMessage.error('未获取到用户信息'); return }
  changingPassword.value = true
  try {
    const res = await changePassword({
      id: userId.value,
      role: 'employer',
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    if (res && res.code === 200) {
      ElMessage.success('密码修改成功，请重新登录')
      passwordFormRef.value?.resetFields()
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

// ─── 更换手机 ────────────────────────────────────────────────────────────────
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
    { required: true, message: '请输入手机号', trigger: 'blur' },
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
      role: 'employer',
      phone: phoneForm.phone,
    })
    if (res && res.code === 200) {
      ElMessage.success('手机号已更新')
      user.phone = phoneForm.phone
      originalUser.phone = phoneForm.phone
      if (res.data) {
        const storedUserStr = localStorage.getItem('zhipin_user')
        if (storedUserStr) {
          const storedUser = JSON.parse(storedUserStr)
          storedUser.phone = res.data.phone
          localStorage.setItem('zhipin_user', JSON.stringify(storedUser))
        }
      }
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

// ─── 更换邮箱 ────────────────────────────────────────────────────────────────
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
function openChangeEmailDialog() { emailForm.email = user.email || ''; emailDialogVisible.value = true }
async function handleChangeEmail() {
  if (!emailFormRef.value) return
  const valid = await emailFormRef.value.validate().catch(() => false)
  if (!valid) return
  emailSaving.value = true
  try {
    const res = await updateProfile({
      id: userId.value,
      role: 'employer',
      nickname: '',
      gender: '',
      city: company.city,
      phone: user.phone,
      email: emailForm.email,
    })
    if (res && res.code === 200) {
      ElMessage.success('邮箱已更新')
      user.email = emailForm.email
      originalUser.email = emailForm.email
      if (res.data) {
        const storedUserStr = localStorage.getItem('zhipin_user')
        if (storedUserStr) {
          const storedUser = JSON.parse(storedUserStr)
          storedUser.email = res.data.email
          localStorage.setItem('zhipin_user', JSON.stringify(storedUser))
        }
      }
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

// ─── 保存企业信息 ────────────────────────────────────────────────────────────
const savingCompany = ref(false)
async function handleSaveCompany() {
  if (!userId.value) { ElMessage.error('未获取到用户信息'); return }
  savingCompany.value = true
  try {
    // 先上传 Logo（如果有新文件或要移除）
    let finalLogoUrl = company.logo
    if (logoFile.value) {
      uploadingLogo.value = true
      try {
        const uploadRes = await uploadImage(logoFile.value)
        if (uploadRes && uploadRes.code === 200 && uploadRes.data) {
          finalLogoUrl = uploadRes.data.url
        } else {
          throw new Error(uploadRes?.message || 'Logo 上传失败')
        }
      } finally {
        uploadingLogo.value = false
      }
    } else if (removeLogoFlag.value) {
      finalLogoUrl = ''
    }

    const res = await updateProfile({
      id: userId.value,
      role: 'employer',
      companyName: company.name,
      creditCode: company.creditCode,
      industry: company.industry,
      scale: company.scale,
      companyCity: company.city,
      address: company.address,
      description: company.description,
      contactName: contact.name,
      contactPosition: contact.position,
      website: contact.website,
      logo: finalLogoUrl,
    })
    if (res && res.code === 200) {
      ElMessage.success('企业信息已保存')
      company.logo = finalLogoUrl || ''
      logoFile.value = null
      logoPreview.value = ''
      removeLogoFlag.value = false
      // 更新 localStorage
      const storedUserStr = localStorage.getItem('zhipin_user')
      if (storedUserStr) {
        const storedUser = JSON.parse(storedUserStr)
        Object.assign(storedUser, {
          companyName: company.name,
          creditCode: company.creditCode,
          industry: company.industry,
          scale: company.scale,
          companyCity: company.city,
          address: company.address,
          description: company.description,
          contactName: contact.name,
          contactPosition: contact.position,
          website: contact.website,
          logo: finalLogoUrl,
        })
        localStorage.setItem('zhipin_user', JSON.stringify(storedUser))
      }
      // 更新快照
      initialCompany.value = JSON.stringify({ ...company })
      initialContact.value = JSON.stringify({ ...contact })
    } else {
      ElMessage.error(res?.message || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    savingCompany.value = false
  }
}

// ─── 保存联系方式 ────────────────────────────────────────────────────────────
const savingContact = ref(false)
async function handleSaveContact() {
  if (!userId.value) { ElMessage.error('未获取到用户信息'); return }
  savingContact.value = true
  try {
    const res = await updateProfile({
      id: userId.value,
      role: 'employer',
      contactName: contact.name,
      contactPosition: contact.position,
      website: contact.website,
    })
    if (res && res.code === 200) {
      ElMessage.success('联系方式已保存')
      const storedUserStr = localStorage.getItem('zhipin_user')
      if (storedUserStr) {
        const storedUser = JSON.parse(storedUserStr)
        Object.assign(storedUser, {
          contactName: contact.name,
          contactPosition: contact.position,
          website: contact.website,
        })
        localStorage.setItem('zhipin_user', JSON.stringify(storedUser))
      }
    } else {
      ElMessage.error(res?.message || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    savingContact.value = false
  }
}

// ─── 选项数据 ────────────────────────────────────────────────────────────────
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
    company.city = cityCascader.value[1]
  } else {
    company.city = ''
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
      if (company.city) {
        syncCascaderFromCity(company.city)
      }
    }
  } catch (e) {
    console.error('加载城市列表失败:', e)
  }
}

watch(cityCascader, () => {
  syncCityFromCascader()
})

onMounted(() => {
  loadUserFromStorage()
  loadCities()
})

onUnmounted(() => {
  if (phoneSmsTimer) clearInterval(phoneSmsTimer)
})

const industries: string[] = [
  '互联网/IT',
  '金融',
  '教育',
  '制造业',
  '医疗健康',
  '房地产',
]

const scales: string[] = [
  '1-50人',
  '50-100人',
  '100-500人',
  '500-1000人',
  '1000人以上',
]

// ─── 通知设置 ────────────────────────────────────────────────────────────────
const notifySettings = ref<NotifySetting[]>([
  { title: '新申请通知', desc: '有求职者申请职位时立即通知', checked: true },
  { title: '匹配度报告', desc: '每日推送新申请的匹配度分析报告', checked: true },
  { title: '职位到期提醒', desc: '职位发布超过 30 天时提醒刷新', checked: true },
  { title: '系统公告', desc: '平台政策变更、功能更新等系统消息', checked: false },
  { title: '邮件通知', desc: '同时通过企业邮箱发送重要通知', checked: true },
  { title: '周报摘要', desc: '每周发送招聘数据汇总报告', checked: false },
])
</script>

<style scoped>
.settings-tabs :deep(.el-tabs__header) {
  margin-bottom: 24px;
}
/* ===== Avatar Section ===== */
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
  margin-bottom: 28px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--border);
}
.section-subtitle {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 16px;
}
.security-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.notify-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 0;
  border-bottom: 1px solid var(--border);
}
.notify-item.no-border {
  border-bottom: none;
}
.notify-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--fg);
  margin-bottom: 2px;
}
.notify-desc {
  font-size: 13px;
  color: var(--fg-tertiary);
}
.form-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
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
