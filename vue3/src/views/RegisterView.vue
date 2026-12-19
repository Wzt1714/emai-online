<script setup>
import { onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { register as registerRequest } from '../api/auth'

const router = useRouter()

const form = ref({ username: '', password: '', resendApiKey: '' })
const loading = ref(false)
const redirecting = ref(false)
const error = ref('')
const success = ref('')
const redirectTimer = ref(null)

async function handleRegister() {
  error.value = ''
  success.value = ''

  if (!form.value.username.trim() || !form.value.password || !form.value.resendApiKey.trim()) {
    error.value = '请填写用户名、密码和 Resend API Key'
    return
  }
  if (form.value.password.length < 6) {
    error.value = '密码至少需要 6 个字符'
    return
  }

  loading.value = true
  try {
    await registerRequest({
      username: form.value.username.trim(),
      password: form.value.password,
      resendApiKey: form.value.resendApiKey.trim(),
    })
    form.value.password = ''
    form.value.resendApiKey = ''
    success.value = '注册成功，正在前往登录页…'
    redirecting.value = true
    redirectTimer.value = window.setTimeout(() => router.push({ name: 'login' }), 1200)
  } catch (requestError) {
    error.value = requestError?.message || '注册失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

onUnmounted(() => {
  if (redirectTimer.value) {
    window.clearTimeout(redirectTimer.value)
    redirectTimer.value = null
  }
})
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
        <h1 class="auth-title">接入你的域名，<br />开始收发邮件。</h1>
        <p class="auth-lead">
          注册时只需要填写你自己的 Resend API Key。系统会加密保存，不会在页面或日志中明文展示。
        </p>
      </div>

      <div class="note-card">
        创建收件箱前，请使用自有域名并在 Resend 完成验证：SPF、DKIM 必填；普通收件还需要 MX，启用 forwarding 时可省略 MX。
      </div>
    </aside>

    <section class="auth-panel">
      <header class="auth-panel-header">
        <h2 class="auth-panel-title">创建账号</h2>
        <p class="auth-panel-subtitle">邮件能力由你的 Resend 账号提供</p>
      </header>

      <form class="form-grid" @submit.prevent="handleRegister">
        <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>
        <div v-if="success" class="alert-card success" role="status">{{ success }}</div>

        <div class="form-field">
          <label class="field-label" for="register-username">用户名</label>
          <input
            id="register-username"
            v-model.trim="form.username"
            class="soft-input"
            type="text"
            autocomplete="username"
            placeholder="请输入用户名"
            :disabled="loading"
          />
        </div>

        <div class="form-field">
          <label class="field-label" for="register-password">密码</label>
          <input
            id="register-password"
            v-model="form.password"
            class="soft-input"
            type="password"
            autocomplete="new-password"
            placeholder="至少 6 个字符"
            :disabled="loading"
          />
        </div>

        <div class="form-field">
          <label class="field-label" for="register-api-key">Resend API Key</label>
          <input
            id="register-api-key"
            v-model.trim="form.resendApiKey"
            class="soft-input"
            type="password"
            autocomplete="off"
            placeholder="re_..."
            :disabled="loading"
          />
          <span class="field-hint">仅通过 HTTPS 提交给后端，前端不会保存或回显。</span>
        </div>

        <button class="soft-button" type="submit" :disabled="loading || redirecting">
          <AppIcon :name="loading || redirecting ? 'spinner' : 'check'" :size="20" />
          {{ loading ? '注册中…' : redirecting ? '即将跳转…' : '注册' }}
        </button>
      </form>

      <p class="auth-footer">
        已有账号？<RouterLink to="/login">返回登录</RouterLink>
      </p>
    </section>
  </div>
</template>
