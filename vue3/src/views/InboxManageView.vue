<script setup>
import { onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import PageHeader from '../components/PageHeader.vue'
import StatePanel from '../components/StatePanel.vue'
import { createInbox, deleteInbox, listInboxes } from '../api/inbox'
import { extractList, formatDate } from '../utils/format'

const inboxes = ref([])
const form = ref({ email_address: '', name: '', from_name: '' })
const loadingList = ref(false)
const loadingCreate = ref(false)
const deletingId = ref('')
const listError = ref('')
const error = ref('')
const success = ref('')

async function loadInboxes() {
  loadingList.value = true
  listError.value = ''
  try {
    const data = await listInboxes({ limit: 100 })
    inboxes.value = extractList(data, ['inboxes'])
  } catch (requestError) {
    listError.value = requestError?.message || '收件箱列表加载失败'
  } finally {
    loadingList.value = false
  }
}

async function handleCreate() {
  error.value = ''
  success.value = ''

  if (!form.value.email_address.includes('@')) {
    error.value = '请输入有效的收件箱地址'
    return
  }

  loadingCreate.value = true
  try {
    await createInbox({
      email_address: form.value.email_address.trim(),
      name: form.value.name.trim() || form.value.email_address.trim(),
      from_name: form.value.from_name.trim() || form.value.email_address.trim(),
    })
    success.value = '收件箱创建成功'
    form.value = { email_address: '', name: '', from_name: '' }
    await loadInboxes()
  } catch (requestError) {
    error.value = requestError?.message || '收件箱创建失败'
  } finally {
    loadingCreate.value = false
  }
}

function inboxId(inbox) {
  return inbox.id || inbox.resend_inbox_id
}

async function handleDelete(inbox) {
  const id = inboxId(inbox)
  if (!id) return
  if (!window.confirm(`确认删除收件箱 ${inbox.email_address} 吗？`)) return

  deletingId.value = id
  error.value = ''
  success.value = ''
  try {
    await deleteInbox(id)
    success.value = '收件箱已删除'
    await loadInboxes()
  } catch (requestError) {
    error.value = requestError?.message || '收件箱删除失败'
  } finally {
    deletingId.value = ''
  }
}

onMounted(loadInboxes)
</script>

<template>
  <div class="stack">
    <PageHeader title="收件箱管理" subtitle="创建、查看和删除你的 Resend 收件箱地址。">
      <template #actions>
        <button class="soft-button secondary" type="button" :disabled="loadingList" @click="loadInboxes">
          <AppIcon :name="loadingList ? 'spinner' : 'refresh'" :size="20" />
          {{ loadingList ? '刷新中…' : '刷新列表' }}
        </button>
      </template>
    </PageHeader>

    <div class="note-card">
      创建前置条件：你需要拥有自己的域名，并在 Resend 完成 SPF 与 DKIM 验证。普通收件还需要验证 MX；如使用转发能力，可按 Resend 文档启用 forwarding。地址冲突、额度不足或域名未验证时，后端会返回友好错误。
    </div>

    <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>
    <div v-if="success" class="alert-card success" role="status">{{ success }}</div>

    <section class="soft-card stack">
      <div class="row">
        <h2 style="margin: 0">创建收件箱</h2>
        <span class="badge indigo">Resend Inboxes API</span>
      </div>

      <form class="form-grid" @submit.prevent="handleCreate">
        <div class="grid grid-two">
          <div class="form-field">
            <label class="field-label" for="inbox-address">邮箱地址</label>
            <input
              id="inbox-address"
              v-model.trim="form.email_address"
              class="soft-input"
              type="email"
              placeholder="support@example.com"
              :disabled="loadingCreate"
            />
          </div>
          <div class="form-field">
            <label class="field-label" for="inbox-name">内部名称</label>
            <input
              id="inbox-name"
              v-model.trim="form.name"
              class="soft-input"
              type="text"
              placeholder="客户支持"
              :disabled="loadingCreate"
            />
          </div>
        </div>

        <div class="form-field">
          <label class="field-label" for="inbox-from-name">发件显示名</label>
          <input
            id="inbox-from-name"
            v-model.trim="form.from_name"
            class="soft-input"
            type="text"
            placeholder="Ada from Support"
            :disabled="loadingCreate"
          />
          <span class="field-hint">收件人看到的名称，不能包含冒号、尖括号或换行。</span>
        </div>

        <div class="toolbar">
          <button class="soft-button" type="submit" :disabled="loadingCreate">
            <AppIcon :name="loadingCreate ? 'spinner' : 'plus'" :size="20" />
            {{ loadingCreate ? '创建中…' : '创建收件箱' }}
          </button>
        </div>
      </form>
    </section>

    <section class="stack">
      <div class="row">
        <h2 style="margin: 0">我的收件箱</h2>
        <span class="badge muted">{{ inboxes.length }} 个</span>
      </div>

      <div v-if="listError" class="alert-card error" role="alert">{{ listError }}</div>

      <StatePanel
        v-else-if="loadingList"
        icon="spinner"
        title="正在加载收件箱…"
        description="正在读取当前用户已有的收件箱地址。"
      />

      <StatePanel
        v-else-if="!inboxes.length"
        icon="mail"
        title="还没有收件箱"
        description="完成域名验证后，使用上方表单创建第一个收件箱地址。"
      />

      <div v-else class="inbox-list">
        <article v-for="inbox in inboxes" :key="inbox.id || inbox.email_address" class="inbox-item">
          <div class="inbox-main">
            <div>
              <div class="inbox-title">{{ inbox.name || inbox.email_address }}</div>
              <div class="inbox-meta">
                <span class="badge indigo">{{ inbox.email_address }}</span>
                <span v-if="inbox.from_name" class="badge muted">{{ inbox.from_name }}</span>
                <span v-if="inbox.unread" class="badge amber">{{ inbox.unread }} 封未读</span>
              </div>
            </div>
            <button
              class="soft-button danger small"
              type="button"
              :disabled="Boolean(deletingId)"
              @click="handleDelete(inbox)"
            >
              <AppIcon :name="deletingId === inboxId(inbox) ? 'spinner' : 'trash'" :size="18" />
              {{ deletingId === inboxId(inbox) ? '删除中…' : '删除' }}
            </button>
          </div>
          <div class="row">
            <span class="muted">创建于 {{ formatDate(inbox.created_at || inbox.createdAt) }}</span>
            <span v-if="inbox.last_received" class="muted">
              最近收信 {{ formatDate(inbox.last_received) }}
            </span>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>
