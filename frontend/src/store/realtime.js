import { reactive } from 'vue'
import { noticeText, message } from '../i18n.js'
import { notify } from './toast.js'

let socket = null
let reconnectTimer = null
let heartbeatTimer = null
let manualClose = false
let reconnectDelay = 2000

export const realtime = reactive({
  connected: false,
  unreadCount: 0,
  notices: [],
})

function clearTimers() {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

export function disconnectRealtime() {
  manualClose = true
  clearTimers()
  realtime.connected = false
  if (socket) {
    socket.close()
    socket = null
  }
}

export function markNoticesRead() {
  realtime.unreadCount = 0
}

export function connectRealtime(getToken) {
  const token = typeof getToken === 'function' ? getToken() : getToken
  if (!token) {
    disconnectRealtime()
    return
  }
  if (socket && (socket.readyState === WebSocket.OPEN || socket.readyState === WebSocket.CONNECTING)) {
    return
  }
  manualClose = false
  clearTimers()
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  const url = `${protocol}//${window.location.host}/ws/notifications?token=${encodeURIComponent(token)}`
  const ws = new WebSocket(url)
  socket = ws

  ws.onopen = () => {
    realtime.connected = true
    reconnectDelay = 2000
    heartbeatTimer = setInterval(() => {
      if (ws.readyState === WebSocket.OPEN) {
        ws.send('PING')
      }
    }, 30000)
  }

  ws.onmessage = (event) => {
    if (event.data === 'PONG') return
    try {
      const payload = JSON.parse(event.data)
      if (payload.type === 'CONNECTED') return
      realtime.notices.unshift({
        id: `${Date.now()}-${Math.random().toString(16).slice(2, 6)}`,
        ...payload,
      })
      if (realtime.notices.length > 20) {
        realtime.notices.length = 20
      }
      realtime.unreadCount += 1
      notify([message(payload.title), noticeText(payload.content)].join(' · '))
      window.dispatchEvent(new CustomEvent('ws:notice', { detail: payload }))
    } catch {
      // Ignore malformed non-JSON messages
    }
  }

  ws.onclose = () => {
    if (socket === ws) {
      socket = null
    }
    realtime.connected = false
    clearTimers()
    const currentToken = typeof getToken === 'function' ? getToken() : null
    if (!manualClose && currentToken) {
      reconnectTimer = setTimeout(() => {
        reconnectDelay = Math.min(reconnectDelay * 2, 30000)
        connectRealtime(getToken)
      }, reconnectDelay)
    }
  }

  ws.onerror = () => {
    ws.close()
  }
}
