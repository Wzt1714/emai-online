import request from './request'

export function getProfile() {
  return request.get('/user/profile')
}
