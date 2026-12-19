<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import PageHeader from '../components/PageHeader.vue'
import StatePanel from '../components/StatePanel.vue'
import { getReceivedEmail } from '../api/mail'
import { extractList, formatDate, formatFileSize } from '../utils/format'

const route = useRoute()

const email = ref(null)
const loading = ref(false)
const error = ref('')
const bodyMode = ref('html')

const attachments = computed(() => extractList(email.value?.attachments))
const authentication = computed(() => email.value?.authentication || {})
const headerEntries = computed(() => Object.entries(email.value?.headers || {}).slice(0, 8))
const hasHtml = computed(() => Boolean(email.value?.html))
const hasText = computed(() => Boolean(email.value?.text))

const htmlDocument = computed(() => {
  const html = email.value?.html || ''
  if (!html) return ''
  return `<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1"><style>body{margin:0;padding:24px;font-family:Inter,system-ui,sans-serif;color:#1f2937;line-height:1.65}img{max-width:100%;height:auto}a{color:#6366f1}</style></head><body>${html}</body></html>`
})

function authTone(value) {
  if (value === 'pass') return 'mint'
  if (value === 'gray') return 'amber'
  if (value === 'fail') return 'rose'
  return ''
}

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
  <div class="stack">
    <PageHeader title="邮件详情" subtitle="查看正文、附件与邮件认证信息。">
      <template #actions>
        <RouterLink class="soft-button secondary" to="/mail/inbox">
          <AppIcon name="back" :size="20" />
          返回列表
        </RouterLink>
        <button class="soft-button secondary" type="button" :disabled="loading" @click="loadEmail">
          <AppIcon :name="loading ? 'spinner' : 'refresh'" :size="20" />
          {{ loading ? '刷新中…' : '刷新' }}
        </button>
      </template>
    </PageHeader>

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
      <div v-if="loading" class="inline-loading" role="status">
        <AppIcon name="spinner" :size="16" />
        正在更新邮件…
      </div>
      <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>

      <section class="soft-card detail-header">
        <div class="row">
          <span class="badge indigo">邮件 ID</span>
          <span class="mono muted">{{ email.id }}</span>
        </div>
        <h2>{{ email.subject || '（无主题）' }}</h2>
        <div v-if="Object.keys(authentication).length" class="auth-badges">
          <span v-for="(value, key) in authentication" :key="key" class="badge" :class="authTone(value)">
            {{ key.toUpperCase() }}: {{ value }}
          </span>
        </div>
      </section>

      <section class="soft-card">
        <div class="detail-meta-grid">
          <div class="detail-meta-item">
            <span class="detail-meta-label">发件人</span>
            <span class="detail-meta-value">{{ email.from || '—' }}</span>
          </div>
          <div class="detail-meta-item">
            <span class="detail-meta-label">收件人</span>
            <span class="detail-meta-value">{{ addressText(email.to) }}</span>
          </div>
          <div class="detail-meta-item">
            <span class="detail-meta-label">接收时间</span>
            <span class="detail-meta-value">{{ formatDate(email.created_at || email.createdAt) }}</span>
          </div>
          <div class="detail-meta-item">
            <span class="detail-meta-label">转发地址</span>
            <span class="detail-meta-value">{{ addressText(email.received_for) }}</span>
          </div>
        </div>
      </section>

      <section class="soft-card stack">
        <div class="toolbar">
          <h3 style="margin: 0">邮件正文</h3>
          <div class="toolbar-spacer" />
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

        <p v-if="email.html_format === 'cid'" class="field-hint">
          当前邮件使用 cid 内联图片，HTML 中保留原始引用，可结合附件 content_id 查看。
        </p>

        <iframe
          v-if="bodyMode === 'html' && hasHtml"
          class="raw-frame"
          title="邮件 HTML 正文"
          sandbox=""
          :srcdoc="htmlDocument"
        />
        <div v-else class="detail-body">{{ hasText ? email.text : '这封邮件没有正文内容。' }}</div>
      </section>

      <section v-if="attachments.length" class="soft-card stack">
        <div class="row">
          <h3 style="margin: 0">附件（{{ attachments.length }}）</h3>
          <span class="badge muted">仅展示元信息</span>
        </div>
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

      <section class="soft-card stack">
        <h3 style="margin: 0">头部信息与原文</h3>
        <div v-if="headerEntries.length" class="detail-meta-grid">
          <div v-for="[key, value] in headerEntries" :key="key" class="detail-meta-item">
            <span class="detail-meta-label">{{ key }}</span>
            <span class="detail-meta-value">{{ value }}</span>
          </div>
        </div>
        <p v-else class="muted">后端未返回额外邮件头。</p>
        <a
          v-if="email.raw?.download_url"
          class="soft-button secondary"
          :href="email.raw.download_url"
          target="_blank"
          rel="noreferrer"
        >
          <AppIcon name="eye" :size="20" />
          下载原始邮件
        </a>
      </section>
    </template>

    <StatePanel
      v-else
      icon="info"
      title="未找到邮件"
      description="该邮件可能已被删除或链接无效。"
    />
  </div>
</template>
