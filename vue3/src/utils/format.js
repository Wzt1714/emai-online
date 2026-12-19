export function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(date)
}

export function formatFileSize(value) {
  const size = Number(value)
  if (!Number.isFinite(size) || size <= 0) return '未知大小'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

export function parseAddresses(value) {
  if (Array.isArray(value)) {
    return value.map((item) => String(item).trim()).filter(Boolean)
  }
  return String(value || '')
    .split(/[,;\n]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function extractList(data, extraKeys = []) {
  if (Array.isArray(data)) return data
  if (!data || typeof data !== 'object') return []

  const keys = [...extraKeys, 'items', 'records', 'list', 'rows', 'data']
  for (const key of keys) {
    if (Array.isArray(data[key])) return data[key]
  }
  return []
}

export function extractHasMore(data) {
  if (!data || typeof data !== 'object') return false
  return Boolean(data.has_more ?? data.hasMore)
}

export function extractToken(response) {
  if (typeof response === 'string') return response
  if (!response || typeof response !== 'object') return ''
  return response.token || response.accessToken || response.access_token || response.jwt || ''
}

export function textPreview(value, maxLength = 90) {
  const text = String(value || '').replace(/<[^>]*>/g, ' ').replace(/\s+/g, ' ').trim()
  return text.length > maxLength ? `${text.slice(0, maxLength)}…` : text
}
