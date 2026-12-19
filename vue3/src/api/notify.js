import request from './request'

export function getNotifyConfigs() {
  return request.get('/notify/config')
}

export function saveNotifyConfig(payload) {
  return request.post('/notify/config', payload)
}
