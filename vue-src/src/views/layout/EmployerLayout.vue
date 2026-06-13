<template>
  <Layout role="employer" :userNickname="userNickname" :userAvatar="userAvatar" />
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import Layout from '@/components/Layout.vue'

const userNickname = ref('')
const userAvatar = ref('')

function loadUserFromStorage() {
  try {
    const storedUserStr = localStorage.getItem('zhipin_user')
    if (storedUserStr) {
      const storedUser = JSON.parse(storedUserStr)
      userNickname.value = storedUser.companyName || storedUser.phone || ''
      userAvatar.value = storedUser.avatar || ''
    }
  } catch (e) {
    console.error('Failed to load user from storage:', e)
  }
}

onMounted(() => {
  loadUserFromStorage()
})
</script>
