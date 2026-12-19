<script setup>
import { onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import PageHeader from '../components/PageHeader.vue'
import StatePanel from '../components/StatePanel.vue'
import {
  createWebhook,
  deleteWebhook,
  listWebhookEvents,
  listWebhooks,
  replayWebhookEvent,
  updateWebhook,
} from '../api/webhook'
import { extractList, formatDate } from '../utils/format'

const EVENT_OPTIONS = [
  { value: 'email.received', label: '邮件已接收' },
  { value: 'email.sent', label: '邮件已发送' },
  { value: 'email.delivered', label: '邮件已送达' },
  { value: 'email.delivery_delayed', label: '投递延迟' },
  { value: 'email.bounced', label: '邮件退信' },
  { value: 'email.complained', label: '垃圾邮件投诉' },
  { value: 'email.failed', label: '发送失败' },
]

const webhooks = ref([])
const createEvents = ref(['email.received', 'email.sent'])
const eventDrafts = ref({})
const loadingList = ref(false)
const creating = ref(false)
const busyId = ref('')
const busyLabel = ref('')
const eventsPanelId = ref('')
const eventsEditorId = ref('')
const eventLogs = ref([])
const loadingEvents = ref(false)
const listError = ref('')
const eventError = ref('')
const error = ref('')
const success = ref('')

function normalizeEvents(value) {
  return Array.isArray(value) ? value : []
}

function webhookId(webhook) {
  return webhook.id || webhook.webhook_id || webhook.resend_webhook_id
}

function eventId(event) {
  return event.id || event.event_id
}

function replayKey(webhook, event) {
  return `${webhookId(webhook)}:${eventId(event)}`
}

function isWebhookBusy(id) {
  if (!id) return false
  const key = String(id)
  const current = String(busyId.value)
  return current === key || current.startsWith(`${key}:`)
}

function statusOf(webhook) {
  return webhook.status || 'enabled'
}

function toggleValue(list, value) {
  const index = list.indexOf(value)
  if (index >= 0) list.splice(index, 1)
  else list.push(value)
}

function toggleCreateEvent(value) {
  toggleValue(createEvents.value, value)
}

function toggleDraftEvent(id, value) {
  if (!eventDrafts.value[id]) eventDrafts.value[id] = []
  toggleValue(eventDrafts.value[id], value)
}

async function loadWebhooks() {
  loadingList.value = true
  listError.value = ''
  try {
    const data = await listWebhooks({ limit: 100 })
    webhooks.value = extractList(data, ['webhooks'])
    eventDrafts.value = webhooks.value.reduce((result, webhook) => {
      const id = webhookId(webhook)
      if (id) result[id] = normalizeEvents(webhook.events)
      return result
    }, {})
  } catch (requestError) {
    listError.value = requestError?.message || 'Webhook 列表加载失败'
  } finally {
    loadingList.value = false
  }
}

async function handleCreate() {
  error.value = ''
  success.value = ''
  if (!createEvents.value.length) {
    error.value = '请至少选择一个订阅事件'
    return
  }

  creating.value = true
  try {
    await createWebhook({ events: [...createEvents.value] })
    success.value = 'Webhook 创建成功，endpoint 已由后端生成并回填'
    createEvents.value = ['email.received']
    await loadWebhooks()
  } catch (requestError) {
    error.value = requestError?.message || 'Webhook 创建失败'
  } finally {
    creating.value = false
  }
}

async function handleToggleStatus(webhook) {
  const id = webhookId(webhook)
  if (!id) return

  error.value = ''
  success.value = ''
  const nextStatus = statusOf(webhook) === 'enabled' ? 'disabled' : 'enabled'
  busyId.value = id
  busyLabel.value = '处理中…'
  try {
    await updateWebhook(id, { status: nextStatus })
    success.value = `Webhook 已${nextStatus === 'enabled' ? '启用' : '停用'}`
    await loadWebhooks()
  } catch (requestError) {
    error.value = requestError?.message || 'Webhook 状态更新失败'
  } finally {
    busyId.value = ''
    busyLabel.value = ''
  }
}

async function handleSaveEvents(webhook) {
  const id = webhookId(webhook)
  if (!id) return

  error.value = ''
  success.value = ''
  const events = eventDrafts.value[id] || []
  if (!events.length) {
    error.value = '请至少保留一个订阅事件'
    return
  }

  busyId.value = id
  busyLabel.value = '保存中…'
  try {
    await updateWebhook(id, { events: [...events] })
    success.value = '订阅事件已更新'
    eventsEditorId.value = ''
    await loadWebhooks()
  } catch (requestError) {
    error.value = requestError?.message || '订阅事件更新失败'
  } finally {
    busyId.value = ''
    busyLabel.value = ''
  }
}

async function handleDelete(webhook) {
  const id = webhookId(webhook)
  if (!id) return
  if (!window.confirm(`确认删除 Webhook ${id} 吗？`)) return

  error.value = ''
  success.value = ''
  busyId.value = id
  busyLabel.value = '删除中…'
  try {
    await deleteWebhook(id)
    success.value = 'Webhook 已删除'
    if (eventsPanelId.value === id) {
      eventsPanelId.value = ''
      eventLogs.value = []
    }
    await loadWebhooks()
  } catch (requestError) {
    error.value = requestError?.message || 'Webhook 删除失败'
  } finally {
    busyId.value = ''
    busyLabel.value = ''
  }
}

async function loadEvents(id) {
  const targetId = id
  eventLogs.value = []
  eventError.value = ''
  loadingEvents.value = true
  try {
    const data = await listWebhookEvents(targetId, { limit: 20 })
    if (eventsPanelId.value === targetId) {
      eventLogs.value = extractList(data, ['events'])
    }
  } catch (requestError) {
    if (eventsPanelId.value === targetId) {
      eventError.value = requestError?.message || '事件列表暂不可用'
    }
  } finally {
    if (eventsPanelId.value === targetId) {
      loadingEvents.value = false
    }
  }
}

async function handleViewEvents(webhook) {
  const id = webhookId(webhook)
  if (!id) return

  if (eventsPanelId.value === id) {
    eventsPanelId.value = ''
    eventLogs.value = []
    eventError.value = ''
    return
  }

  eventsPanelId.value = id
  await loadEvents(id)
}

async function handleReplay(webhook, event) {
  const id = webhookId(webhook)
  const eventKey = eventId(event)
  if (!id || !eventKey) return

  eventError.value = ''
  busyId.value = `${id}:${eventKey}`
  busyLabel.value = '重放中…'
  try {
    await replayWebhookEvent(id, eventKey)
    success.value = '事件已提交重放'
    await loadEvents(id)
  } catch (requestError) {
    eventError.value = requestError?.message || '事件重放失败'
  } finally {
    busyId.value = ''
    busyLabel.value = ''
  }
}

onMounted(loadWebhooks)
</script>

<template>
  <div class="stack">
    <PageHeader title="Webhook 设置" subtitle="订阅 Resend 事件，endpoint 由后端按当前用户生成并回填。">
      <template #actions>
        <button class="soft-button secondary" type="button" :disabled="loadingList" @click="loadWebhooks">
          <AppIcon :name="loadingList ? 'spinner' : 'refresh'" :size="20" />
          {{ loadingList ? '刷新中…' : '刷新列表' }}
        </button>
      </template>
    </PageHeader>

    <div class="note-card">
      可订阅事件：email.received、email.sent、email.delivered、email.delivery_delayed、email.bounced、email.complained、email.failed。事件列表与重放入口依赖后端是否提供对应接口。
    </div>

    <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>
    <div v-if="success" class="alert-card success" role="status">{{ success }}</div>

    <section class="soft-card stack">
      <div class="row">
        <h2 style="margin: 0">创建 Webhook</h2>
        <span class="badge indigo">endpoint 自动生成</span>
      </div>

      <div class="form-field">
        <span class="field-label">订阅事件</span>
        <div class="event-options">
          <label
            v-for="event in EVENT_OPTIONS"
            :key="event.value"
            class="event-option"
            :class="{ active: createEvents.includes(event.value) }"
          >
            <input
              type="checkbox"
              :checked="createEvents.includes(event.value)"
              :disabled="creating"
              @change="toggleCreateEvent(event.value)"
            />
            <span>{{ event.label }}</span>
            <span class="muted">{{ event.value }}</span>
          </label>
        </div>
      </div>

      <div class="toolbar">
        <button class="soft-button" type="button" :disabled="creating" @click="handleCreate">
          <AppIcon :name="creating ? 'spinner' : 'plus'" :size="20" />
          {{ creating ? '创建中…' : '创建 Webhook' }}
        </button>
      </div>
    </section>

    <section class="stack">
      <div class="row">
        <h2 style="margin: 0">我的 Webhook</h2>
        <span class="badge muted">{{ webhooks.length }} 个</span>
      </div>

      <div v-if="listError" class="alert-card error" role="alert">{{ listError }}</div>

      <StatePanel
        v-else-if="loadingList"
        icon="spinner"
        title="正在加载 Webhook…"
        description="正在读取当前用户已创建的 Webhook。"
      />

      <StatePanel
        v-else-if="!webhooks.length"
        icon="webhook"
        title="还没有 Webhook"
        description="创建第一个 Webhook 后，Resend 事件会推送到后端回调地址。"
      />

      <div v-else class="webhook-list">
        <article v-for="webhook in webhooks" :key="webhookId(webhook)" class="webhook-item">
          <div class="webhook-main">
            <div>
              <div class="webhook-title mono">{{ webhookId(webhook) }}</div>
              <div class="webhook-meta">
                <span class="badge" :class="statusOf(webhook) === 'enabled' ? 'mint' : 'amber'">
                  {{ statusOf(webhook) === 'enabled' ? '已启用' : '已停用' }}
                </span>
                <span class="badge muted">创建于 {{ formatDate(webhook.created_at || webhook.createdAt) }}</span>
              </div>
            </div>
            <div class="inline-actions">
              <button
                class="soft-button secondary small"
                type="button"
                :disabled="isWebhookBusy(webhookId(webhook))"
                @click="handleToggleStatus(webhook)"
              >
                <AppIcon
                  :name="busyId === webhookId(webhook) && busyLabel === '处理中…' ? 'spinner' : 'check'"
                  :size="18"
                />
                {{
                  busyId === webhookId(webhook) && busyLabel === '处理中…'
                    ? busyLabel
                    : statusOf(webhook) === 'enabled'
                      ? '停用'
                      : '启用'
                }}
              </button>
              <button
                class="soft-button danger small"
                type="button"
                :disabled="isWebhookBusy(webhookId(webhook))"
                @click="handleDelete(webhook)"
              >
                <AppIcon
                  :name="busyId === webhookId(webhook) && busyLabel === '删除中…' ? 'spinner' : 'trash'"
                  :size="18"
                />
                {{
                  busyId === webhookId(webhook) && busyLabel === '删除中…' ? busyLabel : '删除'
                }}
              </button>
            </div>
          </div>

          <div class="detail-meta-item">
            <span class="detail-meta-label">Endpoint</span>
            <span class="detail-meta-value mono">{{ webhook.endpoint || '后端生成中' }}</span>
          </div>

          <div class="webhook-events">
            <span v-for="event in normalizeEvents(webhook.events)" :key="event" class="badge indigo">
              {{ event }}
            </span>
          </div>

          <div class="inline-actions">
            <button
              class="soft-button ghost small"
              type="button"
              :disabled="isWebhookBusy(webhookId(webhook))"
              @click="eventsEditorId = eventsEditorId === webhookId(webhook) ? '' : webhookId(webhook)"
            >
              <AppIcon name="settings" :size="18" />
              编辑事件
            </button>
            <button
              class="soft-button ghost small"
              type="button"
              :disabled="isWebhookBusy(webhookId(webhook)) || (eventsPanelId === webhookId(webhook) && loadingEvents)"
              @click="handleViewEvents(webhook)"
            >
              <AppIcon
                :name="eventsPanelId === webhookId(webhook) && loadingEvents ? 'spinner' : 'eye'"
                :size="18"
              />
              {{
                eventsPanelId === webhookId(webhook) && loadingEvents
                  ? '加载中…'
                  : eventsPanelId === webhookId(webhook)
                    ? '收起事件'
                    : '查看事件'
              }}
            </button>
          </div>

          <div v-if="eventsEditorId === webhookId(webhook)" class="stack">
            <div class="event-options">
              <label
                v-for="event in EVENT_OPTIONS"
                :key="event.value"
                class="event-option"
                :class="{ active: (eventDrafts[webhookId(webhook)] || []).includes(event.value) }"
              >
                <input
                  type="checkbox"
                  :checked="(eventDrafts[webhookId(webhook)] || []).includes(event.value)"
                  :disabled="isWebhookBusy(webhookId(webhook))"
                  @change="toggleDraftEvent(webhookId(webhook), event.value)"
                />
                <span>{{ event.label }}</span>
              </label>
            </div>
            <div class="toolbar">
              <button
                class="soft-button small"
                type="button"
                :disabled="isWebhookBusy(webhookId(webhook))"
                @click="handleSaveEvents(webhook)"
              >
                <AppIcon
                  :name="busyId === webhookId(webhook) && busyLabel === '保存中…' ? 'spinner' : 'check'"
                  :size="18"
                />
                {{
                  busyId === webhookId(webhook) && busyLabel === '保存中…' ? busyLabel : '保存事件'
                }}
              </button>
              <button
                class="soft-button ghost small"
                type="button"
                :disabled="isWebhookBusy(webhookId(webhook))"
                @click="eventsEditorId = ''"
              >
                取消
              </button>
            </div>
          </div>

          <div v-if="eventsPanelId === webhookId(webhook)" class="stack">
            <div v-if="eventError" class="alert-card error" role="alert">{{ eventError }}</div>
            <div v-else-if="loadingEvents" class="alert-card info inline-loading" role="status">
              <AppIcon name="spinner" :size="16" />
              正在加载事件…
            </div>
            <div v-else-if="!eventLogs.length" class="alert-card info">暂无事件记录。</div>
            <div v-else class="event-log">
              <div v-for="event in eventLogs" :key="eventId(event)" class="event-log-row">
                <div>
                  <strong>{{ event.type || event.event_type || '未知事件' }}</strong>
                  <div class="muted mono">{{ eventId(event) }}</div>
                </div>
                <button
                  class="soft-button secondary small"
                  type="button"
                  :disabled="isWebhookBusy(webhookId(webhook))"
                  @click="handleReplay(webhook, event)"
                >
                  <AppIcon
                    :name="busyId === replayKey(webhook, event) ? 'spinner' : 'refresh'"
                    :size="18"
                  />
                  {{ busyId === replayKey(webhook, event) ? busyLabel : '重放' }}
                </button>
              </div>
            </div>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>
