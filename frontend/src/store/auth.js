import { reactive } from 'vue'
import { get, post } from '../api/client.js'

function storedUser() {
  try {
    return JSON.parse(localStorage.getItem('autorepair.user') || 'null')
  } catch {
    localStorage.removeItem('autorepair.user')
    return null
  }
}

export const auth = reactive({
  token: localStorage.getItem('autorepair.token'),
  refreshToken: localStorage.getItem('autorepair.refreshToken'),
  user: storedUser(),
  ready: false,
  can(permission) {
    return Boolean(this.user?.permissions?.includes(permission))
  },
  hasRole(role) {
    return Boolean(this.user?.roles?.includes(role))
  },
  setSession(data) {
    this.token = data.token
    this.refreshToken = data.refreshToken || null
    this.user = data.user
    localStorage.setItem('autorepair.token', data.token)
    if (data.refreshToken) {
      localStorage.setItem('autorepair.refreshToken', data.refreshToken)
    } else {
      localStorage.removeItem('autorepair.refreshToken')
    }
    localStorage.setItem('autorepair.user', JSON.stringify(data.user))
  },
  setUser(user) {
    this.user = user
    localStorage.setItem('autorepair.user', JSON.stringify(user))
  },
  clear() {
    this.token = null
    this.refreshToken = null
    this.user = null
    localStorage.removeItem('autorepair.token')
    localStorage.removeItem('autorepair.refreshToken')
    localStorage.removeItem('autorepair.user')
  },
  async login(credentials) {
    const data = await post('/auth/login', credentials)
    this.setSession(data)
    return data
  },
  async refresh() {
    if (!this.token) {
      this.ready = true
      return
    }
    try {
      this.setUser(await get('/auth/me'))
    } finally {
      this.ready = true
    }
  },
})

window.addEventListener('auth:refreshed', (event) => {
  if (event.detail?.token) {
    auth.setSession(event.detail)
  }
})
