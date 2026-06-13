<template>
  <div class="circle-progress" :class="{ 'circle-progress-lg': size === 'lg' }">
    <svg
      :width="circleSize"
      :height="circleSize"
      :viewBox="'0 0 ' + circleSize + ' ' + circleSize"
    >
      <circle
        :cx="center" :cy="center" :r="radius"
        fill="none" :stroke="trackColor" :stroke-width="strokeWidth"
      />
      <circle
        :cx="center" :cy="center" :r="radius"
        fill="none" :stroke="scoreColor" :stroke-width="strokeWidth"
        :stroke-dasharray="circumference" :stroke-dashoffset="dashOffset"
        stroke-linecap="round"
        style="transform: rotate(-90deg); transform-origin: 50% 50%; transition: stroke-dashoffset 0.6s cubic-bezier(0.4, 0, 0.2, 1), stroke 0.3s ease;"
      />
    </svg>
    <div class="circle-progress-value" :style="{ fontSize: fontSize + 'px' }">
      {{ animatedScore }}<span v-if="size !== 'sm'" style="font-size: 0.55em; font-weight: 500; color: var(--fg-secondary); margin-left: 1px;">分</span>
    </div>
  </div>

  <div v-if="size !== 'sm'" style="font-size: 12px; color: var(--fg-secondary); font-weight: 500; margin-top: 4px; text-align: center;">匹配度</div>

  <!-- Skill detail list -->
  <div v-if="showDetail && skills && skills.length > 0" style="margin-top: 12px; width: 100%; max-width: 260px; border-top: 1px solid var(--border); padding-top: 12px;">
    <div style="font-size: 13px; font-weight: 600; color: var(--fg); margin-bottom: 8px;">技能匹配详情</div>
    <div class="match-detail-grid">
      <div
        v-for="(skill, index) in skills"
        :key="index"
        class="match-skill-item"
      >
        <span class="match-skill-check" :class="skill.matched ? 'matched' : 'unmatched'">
          <el-icon v-if="skill.matched" :size="10"><Check /></el-icon>
          <el-icon v-else :size="10"><Close /></el-icon>
        </span>
        <span style="flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">{{ skill.name }}</span>
      </div>
    </div>
    <div style="margin-top: 8px; font-size: 12px; color: var(--fg-secondary); text-align: center;">
      已匹配 {{ matchedCount }} / {{ skills.length }} 项技能
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { Check, Close } from '@element-plus/icons-vue'
import type { SkillMatch } from '@/types'

const props = withDefaults(defineProps<{
  score?: number
  size?: 'sm' | 'md' | 'lg'
  showDetail?: boolean
  skills?: SkillMatch[]
}>(), {
  score: 0,
  size: 'md',
  showDetail: false,
  skills: () => []
})

const animatedScore = ref(0)
const animationTimer = ref<number | null>(null)

const circleSize = computed(() => {
  const sizes: Record<string, number> = { sm: 48, md: 80, lg: 120 }
  return sizes[props.size] || 80
})

const center = computed(() => circleSize.value / 2)

const strokeWidth = computed(() => {
  const widths: Record<string, number> = { sm: 3, md: 5, lg: 6 }
  return widths[props.size] || 5
})

const radius = computed(() => (circleSize.value - strokeWidth.value) / 2)
const circumference = computed(() => 2 * Math.PI * radius.value)
const dashOffset = computed(() => circumference.value - (animatedScore.value / 100) * circumference.value)

const fontSize = computed(() => {
  const sizes: Record<string, number> = { sm: 12, md: 18, lg: 28 }
  return sizes[props.size] || 18
})

const scoreColor = computed(() => {
  if (props.score >= 80) return 'var(--success)'
  if (props.score >= 60) return 'var(--warn)'
  return 'var(--danger)'
})

const trackColor = computed(() => 'var(--surface-muted)')

const matchedCount = computed(() => {
  if (!props.skills) return 0
  return props.skills.filter((s) => s.matched).length
})

const animateScore = (target: number) => {
  if (animationTimer.value) cancelAnimationFrame(animationTimer.value)
  const start = animatedScore.value
  const diff = target - start
  const duration = 600
  let startTime: number | null = null

  const step = (timestamp: number) => {
    if (!startTime) startTime = timestamp
    const elapsed = timestamp - startTime
    const progress = Math.min(elapsed / duration, 1)
    const eased = progress < 0.5
      ? 2 * progress * progress
      : 1 - Math.pow(-2 * progress + 2, 2) / 2
    animatedScore.value = Math.round(start + diff * eased)
    if (progress < 1) {
      animationTimer.value = requestAnimationFrame(step)
    } else {
      animatedScore.value = target
    }
  }
  animationTimer.value = requestAnimationFrame(step)
}

watch(() => props.score, (newVal) => animateScore(newVal))

onMounted(() => animateScore(props.score))

onBeforeUnmount(() => {
  if (animationTimer.value) cancelAnimationFrame(animationTimer.value)
})
</script>
