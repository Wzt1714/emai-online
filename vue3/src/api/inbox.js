import request from './request'

export function listInboxes(params = {}) {
  return request.get('/inbox', { params })
}

export function createInbox(payload) {
  return request.post('/inbox', payload)
}

export function deleteInbox(id) {
  return request.delete(`/inbox/${encodeURIComponent(id)}`)
}
