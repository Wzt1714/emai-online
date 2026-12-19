<script setup>
import { computed, onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import PageHeader from '../components/PageHeader.vue'
import StatePanel from '../components/StatePanel.vue'
import { listInboxes } from '../api/inbox'
import { getReceivedEmails } from '../api/mail'
import { extractList, formatDate, textPreview } from '../utils/format'

const SELECTED_INBOX_KEY = 'emai:selected-inbox'

const inboxOptions = ref([])
const selectedInbox = ref('')
const emails = ref([])
const hasMore = ref(false)
const cursor = ref('')
const cursorMode = ref('')
const pageIndex = ref(0)
const pendingPageIndex = ref(0)
const loadingInboxes = ref(true)
const loadingEmails = ref(false)
const loadingDirection = ref('')
const inboxError = ref('')
const emailError = ref('')

const refreshing = computed(() => loadingInboxes.value || loadingEmails.value)
const previousLoading = computed(() => loadingEmails.value && loadingDirection.value === 'previous')
const nextLoading = computed(() => loadingEmails.value && loadingDirection.value === 'next')
const hasPrevious = computed(() => pageIndex.value > 0)

async function loadInboxes() {
  loadingInboxes.value = true
  inboxError.value = ''
  try {
    const data = await listInboxes({ limit: 100 })
    inboxOptions.value = extractList(data, ['inboxes']).filter((item) => item?.email_address)
    const addresses = inboxOptions.value.map((item) => item.email_address)
    const saved = window.localStorage.getItem(SELECTED_INBOX_KEY)
    selectedInbox.value = addresses.includes(saved) ? saved : addresses[0] || ''
    await loadEmails('reset')
  } catch (error) {
    inboxError.value = error?.message || '收件箱列表加载失败'
  } finally {
    loadingInboxes.value = false
  }
}

async function loadEmails(direction = 'reset') {
  if (!selectedInbox.value) {
    emails.value = []
    hasMore.value = false
    cursor.value = ''
    cursorMode.value = ''
    pageIndex.value = 0
    pendingPageIndex.value = 0
    return
  }

  if (direction === 'reset') {
    cursor.value = ''
    cursorMode.value = ''
    pendingPageIndex.value = 0
  } else if (direction === 'next') {
    const last = emails.value[emails.value.length - 1]
    if (!last?.id) return
    cursor.value = last.id
    cursorMode.value = 'after'
    pendingPageIndex.value = pageIndex.value + 1
  } else if (direction === 'previous') {
    const first = emails.value[0]
    if (!first?.id || pageIndex.value === 0) return
    cursor.value = first.id
    cursorMode.value = 'before'
    pendingPageIndex.value = pageIndex.value - 1
  }

  loadingEmails.value = true
  loadingDirection.value = direction
  emailError.value = ''
  try {
    const params = {
      limit: 20,
      to: selectedInbox.value,
    }
    if (cursor.value) {
      if (cursorMode.value === 'before') params.before = cursor.value
      else params.after = cursor.value
    }

    const data = await getReceivedEmails(params)
    emails.value = extractList(data, ['emails', 'receivedEmails'])
    hasMore.value = Boolean(data?.has_more ?? data?.hasMore)
    pageIndex.value = pendingPageIndex.value
  } catch (error) {
    emailError.value = error?.message || '邮件列表加载失败'
  } finally {
    loadingEmails.value = false
    loadingDirection.value = ''
  }
}

function changeInbox() {
  window.localStorage.setItem(SELECTED_INBOX_KEY, selectedInbox.value)
  loadEmails('reset')
}

onMounted(loadInboxes)
</script>

<template>
  <div class="stack">
    <PageHeader title="收件箱" subtitle="按当前用户的收件箱地址拉取邮件，支持前后游标分页。">
      <template #actions>
        <RouterLink class="soft-button" to="/mail/compose">
          <AppIcon name="compose" :size="20" />
          写邮件
        </RouterLink>
        <button class="soft-button secondary" type="button" :disabled="refreshing" @click="loadInboxes">
          <AppIcon :name="refreshing ? 'spinner' : 'refresh'" :size="20" />
          {{ refreshing ? '刷新中…' : '刷新' }}
        </button>
      </template>
    </PageHeader>

    <div class="soft-card">
      <div class="toolbar">
        <label class="field-label" for="inbox-filter">收件地址</label>
        <select
          id="inbox-filter"
          v-model="selectedInbox"
          class="soft-select"
          :disabled="refreshing || !inboxOptions.length"
          @change="changeInbox"
        >
          <option v-if="!inboxOptions.length" value="">暂无可用收件箱</option>
          <option
            v-for="inbox in inboxOptions"
            :key="inbox.id || inbox.email_address"
            :value="inbox.email_address"
          >
            {{ inbox.email_address }}
          </option>
        </select>
        <span v-if="selectedInbox" class="badge indigo">已连接</span>
        <RouterLink v-else class="badge amber" to="/inbox/manage">请先创建收件箱</RouterLink>
      </div>
    </div>

    <div v-if="inboxError" class="alert-card error" role="alert">{{ inboxError }}</div>

    <StatePanel
      v-else-if="loadingInboxes || (loadingEmails && !emails.length)"
      icon="spinner"
      title="正在整理邮件…"
      description="正在从后端读取最新邮件，请稍候。"
    />

    <StatePanel
      v-else-if="emailError && !emails.length"
      icon="alert"
      tone="error"
      title="邮件加载失败"
      :description="emailError"
      action-label="重新加载"
      @action="loadEmails('reset')"
    />

    <StatePanel
      v-else-if="!emails.length"
      icon="mail"
      title="这里还没有邮件"
      :description="selectedInbox ? '当前收件箱暂无邮件，新的邮件到达后可以重新刷新。' : '创建并验证收件箱地址后即可接收邮件。'"
    >
      <RouterLink class="soft-button secondary small" to="/inbox/manage">
        <AppIcon name="mail" :size="18" />
        管理收件箱
      </RouterLink>
    </StatePanel>

    <div v-else class="stack">
      <div v-if="loadingEmails" class="inline-loading" role="status">
        <AppIcon name="spinner" :size="16" />
        正在更新邮件…
      </div>
      <div v-if="emailError" class="alert-card error" role="alert">{{ emailError }}</div>

      <div class="email-list" :class="{ 'is-busy': loadingEmails }" :aria-busy="loadingEmails">
        <RouterLink
          v-for="email in emails"
          :key="email.id"
          class="email-item"
          :to="{ name: 'mail-detail', params: { id: email.id } }"
        >
          <div>
            <div class="email-from">{{ email.from || '未知发件人' }}</div>
            <div class="email-subject">{{ email.subject || '（无主题）' }}</div>
            <div class="email-preview">{{ textPreview(email.text || email.html) }}</div>
          </div>
          <div class="email-meta">
            <span class="email-time">{{ formatDate(email.created_at || email.createdAt) }}</span>
            <span v-if="email.attachments?.length" class="attachment-flag">
              <AppIcon name="paperclip" :size="16" />
              {{ email.attachments.length }} 个附件
            </span>
          </div>
        </RouterLink>
      </div>

      <div class="toolbar soft-card">
        <button
          class="soft-button secondary small"
          type="button"
          :disabled="!hasPrevious || loadingEmails"
          @click="loadEmails('previous')"
        >
          <AppIcon :name="previousLoading ? 'spinner' : 'back'" :size="18" />
          {{ previousLoading ? '加载中…' : '上一页' }}
        </button>
        <span class="badge indigo">第 {{ pageIndex + 1 }} 页</span>
        <div class="toolbar-spacer" />
        <button
          class="soft-button secondary small"
          type="button"
          :disabled="!hasMore || loadingEmails"
          @click="loadEmails('next')"
        >
          {{ nextLoading ? '加载中…' : '下一页' }}
          <AppIcon :name="nextLoading ? 'spinner' : 'send'" :size="18" />
        </button>
      </div>
    </div>
  </div>
</template>
