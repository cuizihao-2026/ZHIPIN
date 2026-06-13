<template>
  <div class="not-found-page">
    <h1>404</h1>
    <p>页面未找到</p>
    <el-button type="primary" @click="router.push('/')">返回首页</el-button>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped>
.not-found-page {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100vh;
  text-align: center;
  color: var(--fg);
}

.not-found-page h1 {
  font-size: 96px;
  font-weight: 700;
  margin: 0;
  color: var(--primary);
  line-height: 1;
}

.not-found-page p {
  font-size: 18px;
  color: var(--fg-secondary);
  margin: 16px 0 32px;
}
</style>
