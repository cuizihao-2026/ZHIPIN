<template>
  <div class="job-publish-page">
    <div class="page-header">
      <h1 class="page-title">
        <el-icon><Edit /></el-icon>
        发布职位
      </h1>
      <p class="page-subtitle">填写职位信息，智能推荐系统将为您的职位匹配合适的候选人</p>
    </div>

    <el-card shadow="hover" class="form-card" :body-style="{ padding: '24px 28px' }">
      <el-form
        ref="jobFormRef"
        :model="jobForm"
        :rules="formRules"
        label-position="top"
        label-width="120px"
        size="default"
      >
        <!-- 职位名称 -->
        <el-form-item label="职位名称" prop="title">
          <el-input
            v-model="jobForm.title"
            placeholder="例如：高级Java开发工程师"
            maxlength="50"
            show-word-limit
            clearable
            :prefix-icon="Promotion"
          >
          </el-input>
        </el-form-item>

        <!-- 职位描述 -->
        <el-form-item label="职位描述" prop="description">
          <el-input
            v-model="jobForm.description"
            type="textarea"
            :rows="4"
            placeholder="请描述职位的主要职责、工作内容及期望目标..."
            maxlength="1000"
            show-word-limit
            :resize="'none'"
          ></el-input>
          <el-button
            type="primary"
            link
            :icon="MagicStick"
            :loading="aiGenerating"
            :disabled="!jobForm.title"
            style="margin-top: 8px;"
            @click="handleAiGenerate"
          >
            {{ aiGenerating ? 'AI 生成中...' : 'AI 自动生成职位描述' }}
          </el-button>
        </el-form-item>

        <!-- 技能要求 -->
        <el-form-item label="技能要求" prop="skills">
          <el-select
            ref="skillSelectRef"
            v-model="skillsModel"
            multiple
            filterable
            default-first-option
            placeholder="输入关键字搜索技能，仅可选择已有技能"
            class="full-width-select"
            @change="onSkillChange"
          >
            <el-option
              v-for="item in allSkills"
              :key="item"
              :label="item"
              :value="item"
            ></el-option>
          </el-select>
          <div class="selected-skills" v-if="skills.length > 0">
            <span class="selected-skills-label">已选技能：</span>
            <el-tag
              v-for="skill in skills"
              :key="skill"
              closable
              size="small"
              effect="plain"
              class="skill-tag"
              @close="removeSkill(skill)"
            >
              {{ skill }}
            </el-tag>
          </div>
        </el-form-item>

        <!-- 经验要求和学历要求 -->
        <el-row :gutter="24">
          <el-col :xs="24" :sm="12">
            <el-form-item label="经验要求" prop="experience">
              <el-select
                v-model="jobForm.experience"
                placeholder="请选择经验要求"
                class="full-width-select"
              >
                <el-option label="不限" value="不限"></el-option>
                <el-option label="1-3年" value="1-3年"></el-option>
                <el-option label="3-5年" value="3-5年"></el-option>
                <el-option label="5-10年" value="5-10年"></el-option>
                <el-option label="10年以上" value="10年以上"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12">
            <el-form-item label="学历要求" prop="education">
              <el-select
                v-model="jobForm.education"
                placeholder="请选择学历要求"
                class="full-width-select"
              >
                <el-option label="不限" value="不限"></el-option>
                <el-option label="大专" value="大专"></el-option>
                <el-option label="本科" value="本科"></el-option>
                <el-option label="硕士" value="硕士"></el-option>
                <el-option label="博士" value="博士"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 薪资范围 -->
        <el-form-item label="薪资范围" prop="salaryMin" required>
          <div class="salary-range">
            <el-form-item prop="salaryMin" class="salary-item">
              <el-input-number
                v-model="jobForm.salaryMin"
                :min="0"
                :max="jobForm.salaryMax || 999"
                :step="1"
                controls-position="right"
                placeholder="最低薪资"
                class="salary-input"
              ></el-input-number>
            </el-form-item>
            <span class="salary-separator">—</span>
            <el-form-item prop="salaryMax" class="salary-item">
              <el-input-number
                v-model="jobForm.salaryMax"
                :min="jobForm.salaryMin || 0"
                :max="999"
                :step="1"
                controls-position="right"
                placeholder="最高薪资"
                class="salary-input"
              ></el-input-number>
            </el-form-item>
            <span class="salary-unit">K / 月</span>
          </div>
        </el-form-item>

        <!-- 工作地点 -->
        <el-form-item label="工作地点" prop="location">
          <el-cascader
            v-model="cityCascader"
            :options="cityOptions"
            :props="{ expandTrigger: 'hover' }"
            placeholder="请选择省/市"
            clearable
          />
        </el-form-item>

        <!-- 操作按钮 -->
        <el-form-item class="form-actions">
          <div class="action-buttons">
            <el-button type="primary" size="large" :icon="Check" :loading="submitting" @click="submitForm">
              发布职位
            </el-button>
            <el-button plain size="large" :icon="Document" :loading="savingDraft" @click="saveDraft">
              保存草稿
            </el-button>
          </div>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Promotion, Edit, Check, Document, MagicStick } from '@element-plus/icons-vue'
import { publishJob, saveJobDraft, getJobDetail, updateJob } from '@/api/job'
import { getCities, type CityInfo } from '@/api/city'
import { getSkills, type SkillInfo } from '@/api/skill'
import { generateJobDescription } from '@/api/ai'

const router = useRouter()
const route = useRoute()

// ─── 编辑模式 ────────────────────────────────────────────────────────────────
const editId = ref(0)
const isEdit = computed(() => editId.value > 0)

// ─── 企业信息 ────────────────────────────────────────────────────────────────
const employerId = ref(0)
const submitting = ref(false)
const savingDraft = ref(false)
const aiGenerating = ref(false)

onMounted(async () => {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      employerId.value = storedUser.id || 0
    }
  } catch (e) {
    console.error('Failed to load employer info:', e)
  }

  await Promise.all([loadCities(), loadSkills()])

  const editParam = route.query.edit
  if (editParam) {
    editId.value = Number(editParam)
    await loadJobDetail(editId.value)
  }
})

async function loadJobDetail(id: number) {
  try {
    const res = await getJobDetail(id)
    if (res && res.code === 200 && res.data) {
      const job = res.data
      jobForm.title = job.title
      jobForm.description = job.description
      jobForm.experience = job.experience || ''
      jobForm.education = job.education || ''
      jobForm.salaryMin = job.salaryMin
      jobForm.salaryMax = job.salaryMax
      syncCascaderFromCity(job.location || '')
      if (job.skills) {
        try { skills.value = JSON.parse(job.skills) } catch { skills.value = [] }
        jobForm.skills = skills.value
      }
    } else {
      ElMessage.error(res?.message || '加载职位信息失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '加载职位信息失败')
  }
}

// ─── 表单引用 ────────────────────────────────────────────────────────────────
const jobFormRef = ref<FormInstance>()

// ─── 城市级联选择 ─────────────────────────────────────────────────────────────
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

function syncCascaderFromCity(cityName: string) {
  const match = cities.value.find(c => cityName && cityName.includes(c.name))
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
    }
  } catch (e) {
    console.error('加载城市列表失败:', e)
  }
}

watch(cityCascader, (val) => {
  if (val && val.length === 2) {
    jobForm.location = val[1]
  } else {
    jobForm.location = ''
  }
})

// ─── 技能管理 ────────────────────────────────────────────────────────────────
const skills = ref<string[]>([])
const allSkills = ref<string[]>([])
const skillSelectRef = ref<any>(null)

async function loadSkills() {
  try {
    const res = await getSkills()
    if (res && res.code === 200) {
      allSkills.value = (res.data || []).map((s: SkillInfo) => s.name)
    }
  } catch (e) {
    console.error('加载技能列表失败:', e)
  }
}

function onSkillChange() {
  if (skillSelectRef.value) {
    skillSelectRef.value.clearFilter()
  }
}

const skillsModel = computed({
  get: () => skills.value,
  set: (val: string[]) => {
    skills.value = val
    jobForm.skills = val
  },
})

// ─── 表单数据 ────────────────────────────────────────────────────────────────
const jobForm = reactive({
  title: '',
  description: '',
  skills: skills.value,
  experience: '',
  education: '',
  salaryMin: undefined as number | undefined,
  salaryMax: undefined as number | undefined,
  location: '',
})

// ─── 表单校验规则 ────────────────────────────────────────────────────────────
const validateSalaryMin = (_rule: any, value: any, callback: any) => {
  if (value === undefined || value === null || value === '') {
    callback(new Error('请输入最低薪资'))
  } else {
    callback()
  }
}

const validateSalaryMax = (_rule: any, value: any, callback: any) => {
  if (value === undefined || value === null || value === '') {
    callback(new Error('请输入最高薪资'))
  } else {
    callback()
  }
}

const formRules: FormRules = {
  title: [
    { required: true, message: '请输入职位名称', trigger: 'blur' },
    { min: 2, max: 50, message: '职位名称长度为2-50个字符', trigger: 'blur' },
  ],
  description: [
    { required: true, message: '请输入职位描述', trigger: 'blur' },
    { min: 10, message: '职位描述至少10个字符', trigger: 'blur' },
  ],
  skills: [
    { type: 'array', required: true, message: '请至少选择一项技能', trigger: 'change' },
  ],
  experience: [
    { required: true, message: '请选择经验要求', trigger: 'change' },
  ],
  education: [
    { required: true, message: '请选择学历要求', trigger: 'change' },
  ],
  salaryMin: [
    { required: true, validator: validateSalaryMin, trigger: 'blur' },
  ],
  salaryMax: [
    { required: true, validator: validateSalaryMax, trigger: 'blur' },
  ],
  location: [
    { required: true, message: '请选择工作地点', trigger: 'change' },
  ],
}

// ─── 方法 ────────────────────────────────────────────────────────────────────
function removeSkill(skill: string) {
  const index = jobForm.skills.indexOf(skill)
  if (index > -1) {
    jobForm.skills.splice(index, 1)
    skills.value = [...jobForm.skills]
  }
}

async function handleAiGenerate() {
  if (!jobForm.title) {
    ElMessage.warning('请先填写职位名称')
    return
  }
  aiGenerating.value = true
  try {
    const salaryRange = (jobForm.salaryMin && jobForm.salaryMax)
      ? `${jobForm.salaryMin}K-${jobForm.salaryMax}K`
      : ''
    const res = await generateJobDescription({
      title: jobForm.title,
      skills: skills.value.length > 0 ? skills.value.join('、') : '',
      experience: jobForm.experience,
      education: jobForm.education,
      salaryRange,
      location: jobForm.location
    })
    if (res?.code === 200 && res.data?.description) {
      jobForm.description = res.data.description
      ElMessage.success('AI 已生成职位描述')
    } else {
      ElMessage.error(res?.message || '生成失败，请稍后重试')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || 'AI 生成失败')
  } finally {
    aiGenerating.value = false
  }
}

function getFormData() {
  const location = (cityCascader.value && cityCascader.value.length === 2)
    ? cityCascader.value[1]
    : ''
  return {
    employerId: employerId.value,
    title: jobForm.title,
    description: jobForm.description,
    skills: JSON.stringify(skills.value),
    experience: jobForm.experience,
    education: jobForm.education,
    salaryMin: jobForm.salaryMin,
    salaryMax: jobForm.salaryMax,
    location,
  }
}

function submitForm() {
  jobFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      ElMessage.warning('请完善职位信息后再提交')
      return
    }
    if (!employerId.value) {
      ElMessage.error('未获取到企业信息，请重新登录')
      return
    }
    submitting.value = true
    try {
      let res
      if (isEdit.value) {
        res = await updateJob(editId.value, { ...getFormData(), status: 1 })
      } else {
        res = await publishJob(getFormData())
      }
      if (res && res.code === 200) {
        ElMessage.success('职位发布成功')
        setTimeout(() => router.push('/employer/job-manage'), 1500)
      } else {
        ElMessage.error(res?.message || '发布失败')
      }
    } catch (e: any) {
      ElMessage.error(e?.message || '发布失败')
    } finally {
      submitting.value = false
    }
  })
}

function saveDraft() {
  if (!employerId.value) {
    ElMessage.error('未获取到企业信息，请重新登录')
    return
  }
  savingDraft.value = true
  ;(async () => {
    try {
      let res
      if (isEdit.value) {
        res = await updateJob(editId.value, { ...getFormData(), status: 2 })
      } else {
        res = await saveJobDraft(getFormData())
      }
      if (res && res.code === 200) {
        ElMessage.success('草稿已保存')
      } else {
        ElMessage.error(res?.message || '保存失败')
      }
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    } finally {
      savingDraft.value = false
    }
  })()
}
</script>

<style scoped>
.job-publish-page {
  padding: 16px 20px;
}

.page-header {
  margin-bottom: 28px;
}

.page-title {
  font-size: 26px;
  font-weight: 700;
  color: var(--fg);
  margin: 0 0 6px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.page-title i {
  color: var(--primary);
  font-size: 28px;
}

.page-subtitle {
  font-size: 14px;
  color: var(--fg-secondary);
  margin: 0;
  padding-left: 38px;
}

/* ===== 表单卡片 ===== */
.form-card {
  border-radius: 12px;
  border: none;
}

.full-width-select {
  width: 100%;
}

/* ===== 已选技能标签 ===== */
.selected-skills {
  margin-top: 10px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.selected-skills-label {
  font-size: 13px;
  color: var(--fg-secondary);
  font-weight: 500;
}

.skill-tag {
  border-radius: 6px;
}

/* ===== 薪资范围 ===== */
.salary-range {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.salary-item {
  margin-bottom: 0;
}

.salary-input {
  width: 160px;
}

.salary-separator {
  font-size: 18px;
  color: var(--fg-tertiary);
  font-weight: 300;
  line-height: 1;
}

.salary-unit {
  font-size: 14px;
  color: var(--fg-secondary);
  font-weight: 500;
}

/* ===== 操作按钮 ===== */
.form-actions {
  margin-top: 16px;
  padding-top: 24px;
  border-top: 1px solid var(--surface-muted);
}

.action-buttons {
  display: flex;
  gap: 12px;
}

/* ===== 响应式 ===== */
@media (max-width: 768px) {
  .job-publish-page {
    padding: 16px;
  }

  .page-title {
    font-size: 22px;
  }

  .page-subtitle {
    padding-left: 0;
  }

  .salary-range {
    flex-direction: column;
    align-items: flex-start;
  }

  .salary-input {
    width: 100%;
  }

  .action-buttons {
    flex-direction: column;
  }

  .action-buttons .el-button {
    width: 100%;
  }
}
</style>
