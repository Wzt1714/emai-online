import axios from 'axios'
import router from '../router'
import { useAuthStore } from '../stores/auth'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
})

const SUCCESS_CODES = [0, 200, '0', '200']

function getErrorMessage(error) {
  const data = error?.response?.data
  return data?.msg || data?.message || error?.message || '请求失败，请稍后重试'
}

request.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const payload = response.data

    if (payload && typeof payload === 'object' && Object.prototype.hasOwnProperty.call(payload, 'code')) {
      if (!SUCCESS_CODES.includes(payload.code)) {
        return Promise.reject(new Error(payload.msg || payload.message || '请求失败'))
      }
      return payload.data
    }

    return payload
  },
  (error) => {
    if (error?.response?.status === 401) {
      const auth = useAuthStore()
      auth.logout()
      const current = router.currentRoute.value
      if (current.name !== 'login') {
        router.push({
          name: 'login',
          query: { redirect: current.fullPath, reason: 'expired' },
        })
      }
    }

    return Promise.reject(new Error(getErrorMessage(error)))
  },
)

export default request
