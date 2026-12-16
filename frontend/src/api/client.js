import { tr } from '../i18n.js'
const API_PREFIX = '/api'

export class ApiError extends Error {
  constructor(message, status = 0, code = -1) {
    super(message)
    this.status = status
    this.code = code
  }
}

function buildUrl(path, params) {
  const url = new URL(`${API_PREFIX}${path}`, window.location.origin)
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) {
      url.searchParams.set(key, value)
    }
  })
  return `${url.pathname}${url.search}`
}

let refreshPromise = null

async function tryRefreshSession() {
  const refreshToken = localStorage.getItem('autorepair.refreshToken')
  if (!refreshToken) return false
  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const res = await fetch(`${API_PREFIX}/auth/refresh`, {
          method: 'POST',
          headers: { Accept: 'application/json', 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken }),
        })
        const payload = await res.json().catch(() => null)
        if (!res.ok || !payload || payload.code !== 0 || !payload.data?.token) {
          return false
        }
        localStorage.setItem('autorepair.token', payload.data.token)
        if (payload.data.refreshToken) {
          localStorage.setItem('autorepair.refreshToken', payload.data.refreshToken)
        }
        if (payload.data.user) {
          localStorage.setItem('autorepair.user', JSON.stringify(payload.data.user))
        }
        window.dispatchEvent(new CustomEvent('auth:refreshed', { detail: payload.data }))
        return true
      } catch {
        return false
      } finally {
        refreshPromise = null
      }
    })()
  }
  return refreshPromise
}

function clearStoredAuth() {
  localStorage.removeItem('autorepair.token')
  localStorage.removeItem('autorepair.refreshToken')
  localStorage.removeItem('autorepair.user')
  window.dispatchEvent(new CustomEvent('auth:expired'))
}

export async function api(path, { method = 'GET', body, formData, params, signal, _retried = false } = {}) {
  const token = localStorage.getItem('autorepair.token')
  const headers = { Accept: 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: formData !== undefined ? formData : body === undefined ? undefined : JSON.stringify(body),
      signal,
    })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new ApiError(tr('无法连接服务器，请检查网络或后端服务状态'))
  }

  if (
    response.status === 401 &&
    !_retried &&
    !['/auth/login', '/auth/register', '/auth/refresh', '/auth/logout'].includes(path)
  ) {
    const refreshed = await tryRefreshSession()
    if (refreshed) {
      return api(path, { method, body, formData, params, signal, _retried: true })
    }
  }

  let payload
  try {
    payload = await response.json()
  } catch {
    if (response.status === 401) clearStoredAuth()
    throw new ApiError(tr('服务器返回了无法解析的响应（HTTP {0}）', [response.status]), response.status)
  }

  if (response.status === 401) {
    clearStoredAuth()
  }

  if (!response.ok || payload.code !== 0) {
    throw new ApiError(payload.message || tr('请求失败（HTTP {0}）', [response.status]), response.status, payload.code)
  }
  return payload.data
}

export const get = (path, params, options = {}) => api(path, { ...options, params })
export const post = (path, body) => api(path, { method: 'POST', body })
export const put = (path, body) => api(path, { method: 'PUT', body })
export const del = (path) => api(path, { method: 'DELETE' })
export const upload = (path, formData) => api(path, { method: 'POST', formData })
