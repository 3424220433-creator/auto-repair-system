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

export async function api(path, { method = 'GET', body, params, signal } = {}) {
  const token = localStorage.getItem('autorepair.token')
  const headers = { Accept: 'application/json' }
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal,
    })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new ApiError('无法连接服务器，请检查网络或后端服务状态')
  }

  let payload
  try {
    payload = await response.json()
  } catch {
    throw new ApiError(`服务器返回了无法解析的响应（HTTP ${response.status}）`, response.status)
  }

  if (response.status === 401) {
    localStorage.removeItem('autorepair.token')
    localStorage.removeItem('autorepair.user')
    window.dispatchEvent(new CustomEvent('auth:expired'))
  }

  if (!response.ok || payload.code !== 0) {
    throw new ApiError(payload.message || `请求失败（HTTP ${response.status}）`, response.status, payload.code)
  }
  return payload.data
}

export const get = (path, params, options = {}) => api(path, { ...options, params })
export const post = (path, body) => api(path, { method: 'POST', body })
export const put = (path, body) => api(path, { method: 'PUT', body })
export const del = (path) => api(path, { method: 'DELETE' })
