<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from './AppIcon.vue'
import { useAuthStore } from '../stores/auth'

defineProps({
  title: { type: String, default: 'emai-online' },
})

const router = useRouter()
const auth = useAuthStore()
const displayName = computed(
  () => auth.username || auth.user?.email || auth.user?.userName || '已登录用户',
)

function logout() {
  auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <header class="topbar">
    <div class="topbar-title">{{ title }}</div>
    <div class="topbar-actions">
      <span class="user-pill">
        <AppIcon name="user" :size="18" />
        <span>{{ displayName }}</span>
      </span>
      <button class="soft-button ghost small" type="button" @click="logout">
        <AppIcon name="logout" :size="18" />
        退出
      </button>
    </div>
  </header>
</template>
