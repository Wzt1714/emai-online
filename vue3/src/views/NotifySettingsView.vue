<script setup>
import { onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import PageHeader from '../components/PageHeader.vue'
import { getNotifyConfigs, saveNotifyConfig } from '../api/notify'

const channels = [
  {
    key: 'dingtalk',
    label: '钉钉群机器人',
    hint: '在钉钉群中添加自定义机器人后，复制完整 Webhook 地址；若启用“加签”，还需填写加签密钥。',
    placeholder: 'https://oapi.dingtalk.com/robot/send?access_token=...',
  },
]

const configs = ref({
  dingtalk: { webhookUrl: '', secret: '', enabled: false },
})
const loading = ref(false)
const savingKey = ref('')
const loadError = ref('')
const error = ref('')
const success = ref('')

function readUrl(item) {
  return item?.webhookUrl || item?.webhook_url || item?.url || ''
}

function readSecret(item) {
  return item?.secret || item?.signSecret || ''
}

function readEnabled(item) {
  return Boolean(item?.enabled ?? item?.enable)
}

function applyConfig(data) {
  if (!data) return

  if (Array.isArray(data)) {
    data.forEach((item) => {
      const key = item?.channel || item?.type
      if (key && configs.value[key]) {
        configs.value[key] = {
          webhookUrl: readUrl(item),
          secret: readSecret(item),
          enabled: readEnabled(item),
        }
      }
    })
    return
  }

  if (typeof data !== 'object') return

  channels.forEach(({ key }) => {
    const item = data[key] || data[`${key}Config`] || data[key.toUpperCase()]
    if (item) {
      configs.value[key] = {
        webhookUrl: readUrl(item),
        secret: readSecret(item),
        enabled: readEnabled(item),
      }
    }
  })

  if (data.configs) applyConfig(data.configs)
}

async function loadConfigs() {
  loading.value = true
  loadError.value = ''
  try {
    applyConfig(await getNotifyConfigs())
  } catch (requestError) {
    loadError.value = requestError?.message || '通知配置加载失败'
  } finally {
    loading.value = false
  }
}

async function handleSave(channel) {
  error.value = ''
  success.value = ''

  const config = configs.value[channel.key]
  if (!config.webhookUrl.trim()) {
    error.value = `请填写${channel.label}的 Webhook 地址`
    return
  }

  savingKey.value = channel.key
  try {
    await saveNotifyConfig({
      channel: channel.key,
      webhookUrl: config.webhookUrl.trim(),
      secret: (config.secret || '').trim(),
      enabled: config.enabled,
    })
    success.value = `${channel.label}配置已保存`
  } catch (requestError) {
    error.value = requestError?.message || '通知配置保存失败'
  } finally {
    savingKey.value = ''
  }
}

onMounted(loadConfigs)
</script>

<template>
  <div class="stack">
    <PageHeader title="通知设置" subtitle="配置 Resend 事件推送到钉钉机器人。">
      <template #actions>
        <button class="soft-button secondary" type="button" :disabled="loading" @click="loadConfigs">
          <AppIcon :name="loading ? 'spinner' : 'refresh'" :size="20" />
          {{ loading ? '加载中…' : '重新加载' }}
        </button>
      </template>
    </PageHeader>

    <div class="note-card">
      当前仅支持钉钉通知，不提供微信等其他通知。Webhook 地址与钉钉加签密钥均由后端加密保存，不回显明文；已配置时输入框显示 ****** ，只需修改“启用”开关可直接保存。地址需清空后重新填写才能更换，加签密钥可直接覆盖填写新值，清空后保存表示移除加签。
    </div>

    <div v-if="loadError" class="alert-card error" role="alert">{{ loadError }}</div>
    <div v-if="error" class="alert-card error" role="alert">{{ error }}</div>
    <div v-if="success" class="alert-card success" role="status">{{ success }}</div>

    <div v-if="loading" class="state-panel" role="status" aria-busy="true">
      <div class="state-icon"><AppIcon name="spinner" :size="28" /></div>
      <h3 class="state-title">正在读取通知配置…</h3>
      <p class="state-text">请稍候。</p>
    </div>

    <div v-else class="grid">
      <section v-for="channel in channels" :key="channel.key" class="soft-card stack">
        <div class="row">
          <span class="brand-mark"><AppIcon name="bell" :size="24" /></span>
          <div>
            <h2 style="margin: 0">{{ channel.label }}</h2>
            <span class="muted">dingtalk</span>
          </div>
        </div>

        <label class="event-option" :class="{ active: configs[channel.key].enabled }">
          <input v-model="configs[channel.key].enabled" type="checkbox" :disabled="Boolean(savingKey)" />
          <span>启用该渠道通知</span>
        </label>

        <div class="form-field">
          <label class="field-label" :for="`notify-${channel.key}`">Webhook 地址</label>
          <input
            :id="`notify-${channel.key}`"
            v-model="configs[channel.key].webhookUrl"
            class="soft-input"
            type="url"
            :placeholder="channel.placeholder"
            :disabled="Boolean(savingKey)"
          />
          <span class="field-hint">{{ channel.hint }} 显示 ****** 表示已保存地址，保存时不会覆盖；更换请清空后重新填写。</span>
        </div>

        <div class="form-field">
          <label class="field-label" :for="`notify-${channel.key}-secret`">加签密钥（可选）</label>
          <input
            :id="`notify-${channel.key}-secret`"
            v-model="configs[channel.key].secret"
            class="soft-input"
            type="password"
            autocomplete="off"
            placeholder="SEC...（未启用加签可留空）"
            :disabled="Boolean(savingKey)"
          />
          <span class="field-hint">钉钉机器人安全设置启用“加签”时填写 SEC 开头的密钥；仅设置关键词或 IP 白名单可留空。显示 ****** 表示已保存，保存时不会覆盖；更换请直接填写新密钥，清空后保存表示移除加签。</span>
        </div>

        <div class="toolbar">
          <button
            class="soft-button"
            type="button"
            :disabled="Boolean(savingKey)"
            @click="handleSave(channel)"
          >
            <AppIcon :name="savingKey === channel.key ? 'spinner' : 'check'" :size="20" />
            {{ savingKey === channel.key ? '保存中…' : '保存配置' }}
          </button>
        </div>
      </section>
    </div>
  </div>
</template>
