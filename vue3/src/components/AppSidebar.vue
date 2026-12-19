<script setup>
import { useRoute } from 'vue-router'
import AppIcon from './AppIcon.vue'

const route = useRoute()

const navItems = [
  { to: '/mail/inbox', match: '/mail/inbox', icon: 'inbox', label: '收件箱' },
  { to: '/mail/compose', match: '/mail/compose', icon: 'compose', label: '写邮件' },
  { to: '/inbox/manage', match: '/inbox/manage', icon: 'mail', label: '收件箱管理' },
  { to: '/settings/notify', match: '/settings/notify', icon: 'bell', label: '通知设置' },
  { to: '/settings/webhook', match: '/settings/webhook', icon: 'webhook', label: 'Webhook 设置' },
]

function isActive(match) {
  if (match === '/mail/inbox') {
    return route.path === match || route.path.startsWith('/mail/detail/')
  }
  return route.path === match
}
</script>

<template>
  <aside class="sidebar">
    <RouterLink class="brand" to="/mail/inbox">
      <span class="brand-mark"><AppIcon name="mail" :size="26" /></span>
      <span>
        <span class="brand-name">emai-online</span>
        <span class="brand-caption">mail workspace</span>
      </span>
    </RouterLink>

    <nav class="sidebar-nav" aria-label="主导航">
      <RouterLink
        v-for="item in navItems"
        :key="item.to"
        class="nav-item"
        :class="{ active: isActive(item.match) }"
        :to="item.to"
      >
        <AppIcon :name="item.icon" :size="20" />
        <span>{{ item.label }}</span>
      </RouterLink>
    </nav>

    <p class="sidebar-footer">Resend HTTP API · JWT 登录态</p>
  </aside>
</template>
