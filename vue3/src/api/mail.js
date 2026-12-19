import request from './request'

export function sendMail(payload) {
  return request.post('/mail/send', payload)
}

export function getReceivedEmails(params = {}) {
  return request.get('/mail/received', { params })
}

export function getReceivedEmail(id) {
  return request.get(`/mail/received/${encodeURIComponent(id)}`)
}
