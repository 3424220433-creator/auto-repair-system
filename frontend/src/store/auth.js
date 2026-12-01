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
    this.user = data.user
    localStorage.setItem('autorepair.token', data.token)
    localStorage.setItem('autorepair.user', JSON.stringify(data.user))
  },
  setUser(user) {
    this.user = user
    localStorage.setItem('autorepair.user', JSON.stringify(user))
  },
  clear() {
    this.token = null
    this.user = null
    localStorage.removeItem('autorepair.token')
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
