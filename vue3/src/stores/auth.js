import { defineStore } from 'pinia'

const TOKEN_KEY = 'emai:token'
const USER_KEY = 'emai:user'

function readUser() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readUser(),
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    username: (state) =>
      state.user?.username || state.user?.userName || state.user?.name || '',
  },
  actions: {
    setToken(token) {
      this.token = token || ''
      if (this.token) {
        localStorage.setItem(TOKEN_KEY, this.token)
      } else {
        localStorage.removeItem(TOKEN_KEY)
      }
    },
    setUser(user) {
      this.user = user || null
      if (this.user) {
        localStorage.setItem(USER_KEY, JSON.stringify(this.user))
      } else {
        localStorage.removeItem(USER_KEY)
      }
    },
    logout() {
      this.setToken('')
      this.setUser(null)
    },
  },
})
