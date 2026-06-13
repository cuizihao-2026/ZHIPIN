<!--
  智能招聘职位推荐系统 - 根组件 (Vue 3 + TypeScript)
-->
<template>
  <div id="app" class="app-root">
    <router-view />

    <!-- 全局回到顶部按钮 -->
    <el-backtop :bottom="60" :right="30" :visibility-height="400">
      <el-icon><Top /></el-icon>
    </el-backtop>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Top } from '@element-plus/icons-vue'

const router = useRouter()

onMounted(() => {
  // 监听路由变化，更新页面标题
  router.afterEach((to) => {
    const title = to.meta?.title as string | undefined
    document.title = title
      ? `${title} - 智能招聘职位推荐系统`
      : '智能招聘职位推荐系统'
  })
})
</script>

<style>
.app-root {
  min-height: 100vh;
  background-color: var(--color-bg, #f7f8fa);
  color: var(--color-fg, #1a1d23);
}

.el-backtop {
  background-color: var(--color-primary, #2563eb);
  color: #fff;
  box-shadow: 0 2px 12px rgba(37, 99, 235, 0.3);
}

.el-backtop:hover {
  background-color: var(--color-primary-hover, #1d4ed8);
}
</style>
