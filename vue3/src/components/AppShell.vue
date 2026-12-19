<script setup>
import { onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppSidebar from './AppSidebar.vue'
import AppTopbar from './AppTopbar.vue'

const route = useRoute()
const router = useRouter()
const navigationPending = ref(false)

const removeBeforeGuard = router.beforeEach(() => {
  navigationPending.value = true
})
const removeAfterHook = router.afterEach(() => {
  navigationPending.value = false
})
const removeErrorHook = router.onError(() => {
  navigationPending.value = false
})

onUnmounted(() => {
  removeBeforeGuard?.()
  removeAfterHook?.()
  removeErrorHook?.()
})
</script>

<template>
  <div class="app-shell">
    <div class="route-progress" :class="{ active: navigationPending }" aria-hidden="true" />
    <AppSidebar />
    <div class="app-main">
      <AppTopbar :title="route.meta.title || 'emai-online'" />
      <main class="page-content">
        <RouterView v-slot="{ Component }">
          <Transition name="page" mode="out-in">
            <component :is="Component" />
          </Transition>
        </RouterView>
      </main>
    </div>
  </div>
</template>
