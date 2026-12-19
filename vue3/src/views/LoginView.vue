<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { login as loginRequest } from '../api/auth'
import { getProfile } from '../api/user'
import { useAuthStore } from '../stores/auth'
import { extractToken } from '../utils/format'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const form = ref({ username: '', password: '' })
const loading = ref(false)
const error = ref('')
const sessionExpired = computed(() => route.query.reason === 'expired')

async function handleLogin() {
  error.value = ''

  if (!form.value.username.trim() || !form.value.password) {
    error.value = '请输入用户名和密码'
    return
  }

  loading.value = true
  try {
    const response = await loginRequest({
      username: form.value.username.trim(),
      password: form.value.password,
    })
    const token = extractToken(response)
    if (!token) throw new Error('登录响应中未找到 Token')

    auth.setToken(token)
    auth.setUser({
      username: form.value.username.trim(),
      ...(response && typeof response === 'object' ? response.user || {} : {}),
    })

    try {
      const profile = await getProfile()
      if (profile && typeof profile === 'object') {
        auth.setUser({ ...auth.user, ...profile })
      }
    } catch {
      // 登录已成功，profile 接口失败不阻塞进入系统。
    }

    const redirect =
      typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
        ? route.query.redirect
        : '/mail/inbox'
    router.replace(redirect)
  } catch (requestError) {
    error.value = requestError?.message || '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-layout">
    <aside class="auth-aside">
      <RouterLink class="brand" to="/login">
        <span class="brand-mark"><AppIcon name="mail" :size="26" /></span>
        <span>
          <span class="brand-name">emai-online</span>
          <span class="brand-caption">mail workspace</span>
        </span>
      </RouterLink>

      <div>
        <h1 class="auth-title">让每一封邮件<br />都柔软抵达。</h1>
        <p class="auth-lead">
          用你自己的 Resend API Key 连接域名，集中收发邮件、配置 Webhook，并将重要事件推送到钉钉。
        </p>
      </div>

      <div class="stack">
        <div class="auth-feature">
          <span class="brand-mark"><AppIcon name="inbox" :size="22" /></span>
          <span>统一收件箱与邮件详情</span>
        </div>
        <div class="auth-feature">
          <span class="brand-mark"><AppIcon name="webhook" :size="22" /></span>
          <span>实时事件与 Webhook 管理</span>
        </div>
      </div>
    </aside>

    <section class="auth-panel">
      <header class="auth-panel-header">
        <h2 class="auth-panel-title">欢迎回来</h2>
        <p class="auth-panel-subtitle">登录后继续管理你的邮件工作区</p>
      </header>

      <form class="form-grid" @submit.prevent="handleLogin">
        <div v-if="sessionExpired" class="alert-card info" role="status">登录状态已过期，请重新登录。</div>
        <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>

        <div class="form-field">
          <label class="field-label" for="login-username">用户名</label>
          <input
            id="login-username"
            v-model.trim="form.username"
            class="soft-input"
            type="text"
            autocomplete="username"
            placeholder="请输入用户名"
            :disabled="loading"
          />
        </div>

        <div class="form-field">
          <label class="field-label" for="login-password">密码</label>
          <input
            id="login-password"
            v-model="form.password"
            class="soft-input"
            type="password"
            autocomplete="current-password"
            placeholder="请输入密码"
            :disabled="loading"
          />
        </div>

        <button class="soft-button" type="submit" :disabled="loading">
          <AppIcon :name="loading ? 'spinner' : 'send'" :size="20" />
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="auth-footer">
        还没有账号？<RouterLink to="/register">立即注册</RouterLink>
      </p>
    </section>
  </div>
</template>
