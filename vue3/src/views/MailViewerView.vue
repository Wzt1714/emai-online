<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import StatePanel from '../components/StatePanel.vue'
import { getReceivedEmail } from '../api/mail'
import { extractList, formatDate, formatFileSize } from '../utils/format'

const route = useRoute()

const email = ref(null)
const loading = ref(false)
const error = ref('')
const bodyMode = ref('html')

const attachments = computed(() => extractList(email.value?.attachments))
const hasHtml = computed(() => Boolean(email.value?.html))
const hasText = computed(() => Boolean(email.value?.text))

const htmlDocument = computed(() => {
  const html = email.value?.html || ''
  if (!html) return ''
  return `<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><style>body{margin:0;padding:20px;font-family:Inter,system-ui,sans-serif;color:#1f2937;line-height:1.65;overflow-wrap:anywhere}img{max-width:100%;height:auto}a{color:#6366f1}pre{white-space:pre-wrap}</style></head><body>${html}</body></html>`
})

function addressText(value) {
  if (Array.isArray(value)) return value.join(', ')
  return value || '—'
}

async function loadEmail() {
  const id = route.params.id
  if (!id) return

  loading.value = true
  error.value = ''
  try {
    const data = await getReceivedEmail(id)
    email.value = data || null
    bodyMode.value = data?.html ? 'html' : 'text'
  } catch (requestError) {
    error.value = requestError?.message || '邮件详情加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadEmail)
watch(() => route.params.id, loadEmail)
</script>

<template>
  <div class="viewer-wrap">
    <header class="viewer-topbar">
      <div class="viewer-brand">
        <span class="viewer-brand-mark"><AppIcon name="mail" :size="22" /></span>
        <span class="viewer-brand-name">emai-online</span>
        <span class="viewer-brand-caption">邮件查看</span>
      </div>
      <button class="soft-button secondary small" type="button" :disabled="loading" @click="loadEmail">
        <AppIcon :name="loading ? 'spinner' : 'refresh'" :size="18" />
        {{ loading ? '刷新中…' : '刷新' }}
      </button>
    </header>

    <main class="viewer-main">
      <StatePanel
        v-if="loading && !email"
        icon="spinner"
        title="正在读取邮件…"
        description="正在从 Resend 获取邮件正文与附件信息。"
      />

      <StatePanel
        v-else-if="error && !email"
        icon="alert"
        tone="error"
        title="邮件详情加载失败"
        :description="error"
        action-label="重新加载"
        @action="loadEmail"
      />

      <template v-else-if="email">
        <div v-if="loading" class="viewer-inline-loading" role="status">
          <AppIcon name="spinner" :size="16" />
          正在更新邮件…
        </div>
        <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>

        <section class="soft-card viewer-heading">
          <h1 class="viewer-subject">{{ email.subject || '（无主题）' }}</h1>
          <div class="viewer-meta-grid">
            <div class="viewer-meta-item">
              <span class="viewer-meta-label">发件人</span>
              <span class="viewer-meta-value">{{ addressText(email.from) }}</span>
            </div>
            <div class="viewer-meta-item">
              <span class="viewer-meta-label">收件人</span>
              <span class="viewer-meta-value">{{ addressText(email.to) }}</span>
            </div>
            <div class="viewer-meta-item">
              <span class="viewer-meta-label">接收时间</span>
              <span class="viewer-meta-value">{{ formatDate(email.created_at || email.createdAt) }}</span>
            </div>
            <div class="viewer-meta-item">
              <span class="viewer-meta-label">转发地址</span>
              <span class="viewer-meta-value">{{ addressText(email.received_for) }}</span>
            </div>
          </div>
        </section>

        <section class="soft-card viewer-body-card">
          <div class="viewer-toolbar">
            <h2 style="margin: 0">邮件正文</h2>
            <div class="viewer-toolbar-spacer" />
            <div v-if="hasHtml && hasText" class="tabs" role="tablist" aria-label="正文格式">
              <button
                class="tab"
                :class="{ active: bodyMode === 'html' }"
                type="button"
                role="tab"
                :aria-selected="bodyMode === 'html'"
                @click="bodyMode = 'html'"
              >
                HTML
              </button>
              <button
                class="tab"
                :class="{ active: bodyMode === 'text' }"
                type="button"
                role="tab"
                :aria-selected="bodyMode === 'text'"
                @click="bodyMode = 'text'"
              >
                纯文本
              </button>
            </div>
          </div>

          <iframe
            v-if="bodyMode === 'html' && hasHtml"
            class="raw-frame"
            title="邮件 HTML 正文"
            sandbox=""
            :srcdoc="htmlDocument"
          />
          <div v-else class="detail-body">{{ hasText ? email.text : '这封邮件没有正文内容。' }}</div>
        </section>

        <section v-if="attachments.length" class="soft-card viewer-body-card">
          <h2 style="margin: 0 0 var(--spacing-16)">附件（{{ attachments.length }}）</h2>
          <div class="attachment-list">
            <div v-for="attachment in attachments" :key="attachment.id || attachment.filename" class="attachment-item">
              <span>
                <strong>{{ attachment.filename || '未命名附件' }}</strong>
                <span class="muted"> · {{ attachment.content_type || '未知类型' }}</span>
              </span>
              <span class="badge muted">{{ formatFileSize(attachment.size) }}</span>
            </div>
          </div>
        </section>
      </template>

      <StatePanel
        v-else
        icon="info"
        title="未找到邮件"
        description="该邮件可能已被删除或链接无效。"
      />
    </main>
  </div>
</template>

<style scoped>
.viewer-wrap {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.viewer-topbar {
  position: sticky;
  top: 0;
  z-index: 5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-16);
  padding: var(--spacing-16) var(--spacing-24);
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(99, 102, 241, 0.08);
}

.viewer-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.viewer-brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 999px;
  background: rgba(99, 102, 241, 0.1);
  color: var(--color-indigo);
  flex-shrink: 0;
}

.viewer-brand-name {
  font-weight: 600;
  color: var(--text-primary);
}

.viewer-brand-caption {
  font-size: var(--text-label);
  color: var(--text-muted);
  letter-spacing: 0.02em;
}

.viewer-main {
  width: 100%;
  max-width: 880px;
  margin: 0 auto;
  padding: var(--spacing-24) var(--spacing-16) var(--spacing-64);
  display: flex;
  flex-direction: column;
  gap: var(--spacing-24);
}

.viewer-heading h1 {
  font-size: var(--text-subheading);
  font-weight: 600;
  color: var(--text-primary);
  margin: 0 0 var(--spacing-24);
  overflow-wrap: anywhere;
}

.viewer-meta-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--spacing-16) var(--spacing-24);
}

.viewer-meta-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.viewer-meta-label {
  font-size: var(--text-label);
  color: var(--text-muted);
  letter-spacing: 0.02em;
}

.viewer-meta-value {
  font-size: var(--text-body);
  color: var(--text-primary);
  overflow-wrap: anywhere;
}

.viewer-body-card {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-16);
}

.viewer-toolbar {
  display: flex;
  align-items: center;
  gap: var(--spacing-16);
}

.viewer-toolbar-spacer {
  flex: 1;
}

.viewer-inline-loading {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-muted);
  font-size: var(--text-label);
}

@media (max-width: 640px) {
  .viewer-heading,
  .viewer-body-card {
    padding: var(--spacing-24);
  }

  .viewer-meta-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .viewer-brand-caption {
    display: none;
  }
}
</style>
