import request from './request'

export function listWebhooks(params = {}) {
  return request.get('/webhook', { params })
}

export function createWebhook(payload) {
  return request.post('/webhook', payload)
}

export function updateWebhook(id, payload) {
  return request.patch(`/webhook/${encodeURIComponent(id)}`, payload)
}

export function deleteWebhook(id) {
  return request.delete(`/webhook/${encodeURIComponent(id)}`)
}

export function listWebhookEvents(id, params = {}) {
  return request.get(`/webhook/${encodeURIComponent(id)}/events`, { params })
}

export function replayWebhookEvent(id, eventId) {
  return request.post(
    `/webhook/${encodeURIComponent(id)}/events/${encodeURIComponent(eventId)}/replay`,
  )
}
