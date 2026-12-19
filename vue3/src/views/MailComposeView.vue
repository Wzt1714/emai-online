<script setup>
import { onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import PageHeader from '../components/PageHeader.vue'
import StatePanel from '../components/StatePanel.vue'
import { listInboxes } from '../api/inbox'
import { sendMail } from '../api/mail'
import { extractList, parseAddresses } from '../utils/format'

const SELECTED_INBOX_KEY = 'emai:selected-inbox'

const inboxes = ref([])
const form = ref({
  from: '',
  to: '',
  cc: '',
  bcc: '',
  subject: '',
  text: '',
  html: '',
})
const bodyMode = ref('text')
const loadingInboxes = ref(true)
const loading = ref(false)
const inboxError = ref('')
const error = ref('')
const sentId = ref('')

function resetMessage() {
  form.value.to = ''
  form.value.cc = ''
  form.value.bcc = ''
  form.value.subject = ''
  form.value.text = ''
  form.value.html = ''
}

async function loadInboxes() {
  loadingInboxes.value = true
  inboxError.value = ''
  try {
    const data = await listInboxes({ limit: 100 })
    inboxes.value = extractList(data, ['inboxes']).filter((item) => item?.email_address)
    const addresses = inboxes.value.map((item) => item.email_address)
    const saved = window.localStorage.getItem(SELECTED_INBOX_KEY)
    form.value.from = addresses.includes(saved) ? saved : addresses[0] || ''
  } catch (requestError) {
    inboxError.value = requestError?.message || '收件箱列表加载失败'
  } finally {
    loadingInboxes.value = false
  }
}

function extractSentId(response) {
  if (typeof response === 'string') return response
  return response?.id || response?.emailId || ''
}

async function handleSend() {
  error.value = ''
  sentId.value = ''

  const to = parseAddresses(form.value.to)
  const cc = parseAddresses(form.value.cc)
  const bcc = parseAddresses(form.value.bcc)
  const body = bodyMode.value === 'html' ? form.value.html.trim() : form.value.text.trim()

  if (!form.value.from) {
    error.value = '请先选择发件地址'
    return
  }
  if (!to.length) {
    error.value = '请至少填写一个收件人'
    return
  }
  if (!form.value.subject.trim()) {
    error.value = '请填写邮件主题'
    return
  }
  if (!body) {
    error.value = '请填写邮件正文'
    return
  }

  const payload = {
    from: form.value.from,
    to,
    subject: form.value.subject.trim(),
  }
  if (cc.length) payload.cc = cc
  if (bcc.length) payload.bcc = bcc
  if (bodyMode.value === 'html') payload.html = body
  else payload.text = body

  loading.value = true
  try {
    const response = await sendMail(payload)
    sentId.value = extractSentId(response)
    resetMessage()
  } catch (requestError) {
    error.value = requestError?.message || '邮件发送失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadInboxes)
</script>

<template>
  <div class="stack">
    <PageHeader title="写邮件" subtitle="使用已验证的收件箱地址发送邮件，支持多个收件人、抄送与密送。">
      <template #actions>
        <RouterLink class="soft-button secondary" to="/mail/inbox">
          <AppIcon name="back" :size="20" />
          返回收件箱
        </RouterLink>
      </template>
    </PageHeader>

    <div v-if="inboxError" class="alert-card error" role="alert">{{ inboxError }}</div>

    <StatePanel
      v-else-if="loadingInboxes"
      icon="spinner"
      title="正在读取发件地址…"
      description="正在获取当前用户可用的收件箱。"
    />

    <StatePanel
      v-else-if="!inboxes.length"
      icon="mail"
      title="还没有可用的发件地址"
      description="请先在收件箱管理中创建地址，并完成 Resend 域名验证。"
    >
      <RouterLink class="soft-button secondary small" to="/inbox/manage">
        <AppIcon name="plus" :size="18" />
        创建收件箱
      </RouterLink>
    </StatePanel>

    <form v-else class="soft-card stack" :aria-busy="loading" @submit.prevent="handleSend">
      <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>
      <div v-if="sentId" class="alert-card success" role="status">
        邮件已提交发送，Resend ID：{{ sentId }}
      </div>

      <div class="form-grid">
        <div class="form-field">
          <label class="field-label" for="compose-from">发件地址</label>
          <select id="compose-from" v-model="form.from" class="soft-select" :disabled="loading">
            <option v-for="inbox in inboxes" :key="inbox.id || inbox.email_address" :value="inbox.email_address">
              {{ inbox.email_address }}
            </option>
          </select>
          <span class="field-hint">由后端校验地址归属；也可以由后端按当前用户自动选择。</span>
        </div>

        <div class="form-field">
          <label class="field-label" for="compose-to">收件人</label>
          <input
            id="compose-to"
            v-model="form.to"
            class="soft-input"
            type="text"
            placeholder="alice@example.com, bob@example.com"
            autocomplete="off"
            :disabled="loading"
          />
          <span class="field-hint">多个地址可用逗号、分号或换行分隔。</span>
        </div>

        <div class="grid grid-two">
          <div class="form-field">
            <label class="field-label" for="compose-cc">抄送（可选）</label>
            <input
              id="compose-cc"
              v-model="form.cc"
              class="soft-input"
              type="text"
              placeholder="cc@example.com"
              :disabled="loading"
            />
          </div>
          <div class="form-field">
            <label class="field-label" for="compose-bcc">密送（可选）</label>
            <input
              id="compose-bcc"
              v-model="form.bcc"
              class="soft-input"
              type="text"
              placeholder="bcc@example.com"
              :disabled="loading"
            />
          </div>
        </div>

        <div class="form-field">
          <label class="field-label" for="compose-subject">主题</label>
          <input
            id="compose-subject"
            v-model="form.subject"
            class="soft-input"
            type="text"
            placeholder="请输入邮件主题"
            :disabled="loading"
          />
        </div>

        <div class="form-field">
          <div class="toolbar">
            <span class="field-label" style="margin: 0">正文</span>
            <div class="toolbar-spacer" />
            <div class="tabs" role="tablist" aria-label="正文格式">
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
            </div>
          </div>
          <textarea
            v-if="bodyMode === 'text'"
            v-model="form.text"
            class="soft-textarea"
            placeholder="请输入邮件正文…"
            :disabled="loading"
          />
          <textarea
            v-else
            v-model="form.html"
            class="soft-textarea mono"
            placeholder="<p>请输入 HTML 正文…</p>"
            :disabled="loading"
          />
        </div>
      </div>

      <div class="toolbar">
        <button class="soft-button" type="submit" :disabled="loading">
          <AppIcon :name="loading ? 'spinner' : 'send'" :size="20" />
          {{ loading ? '发送中…' : '发送邮件' }}
        </button>
        <button class="soft-button ghost" type="button" :disabled="loading" @click="resetMessage">
          清空内容
        </button>
      </div>
    </form>
  </div>
</template>
