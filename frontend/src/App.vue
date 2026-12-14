<template>
  <ToastHost />
  <RouterView v-if="isPublic" />
  <div v-else-if="auth.token" class="app-shell">
    <a class="skip-link" href="#main-content">跳转到主要内容</a>
    <aside class="sidebar" :class="{ 'sidebar-open': mobileOpen }">
      <RouterLink to="/" class="sidebar-brand" aria-label="REVLINE"><Wordmark/></RouterLink>
      <nav class="sidebar-nav" aria-label="主导航">
        <template v-for="group in visibleGroups" :key="group.label">
          <p class="nav-section">{{ group.label }}</p>
          <RouterLink v-for="item in group.items" :key="item.path" :to="item.path" class="nav-link" active-class="active" @click="mobileOpen = false">
            <LineIcon :name="item.path"/><span>{{ item.title }}</span>
          </RouterLink>
        </template>
      </nav>
      <div class="sidebar-foot"><span class="status-dot" :class="{online: realtime.connected}" />{{ realtime.connected ? '实时消息已连接' : '正在连接…' }}</div>
    </aside>
    <button v-if="mobileOpen" class="sidebar-shade" aria-label="关闭导航" @click="mobileOpen = false" />
    <div class="app-main">
      <header class="topbar">
        <div class="topbar-left">
          <button class="menu-button" type="button" aria-label="打开导航" @click="mobileOpen = !mobileOpen"><span /><span /><span /></button>
          <div><p class="topbar-kicker">驰修 · 运营中心</p><strong>{{ route.meta.title || '驰修管理' }}</strong></div>
        </div>
        <div class="user-area">
          <LocaleSwitch/><div class="notice-anchor">
            <button class="utility" type="button" :aria-expanded="String(noticeOpen)" aria-controls="realtime-notice-panel" :aria-label="`消息通知${realtime.unreadCount ? `（${realtime.unreadCount}条未读）` : ''}`" @click="toggleNotices">
              <span class="ws-dot" :class="{ online: realtime.connected }" aria-hidden="true" />
              <LineIcon name="bell"/>
              <span v-if="realtime.unreadCount" class="notice-badge">{{ realtime.unreadCount }}</span>
            </button>
            <div v-if="noticeOpen" id="realtime-notice-panel" class="notice-panel card" role="region" aria-label="实时消息">
              <div class="notice-head">
                <strong>实时消息（{{ realtime.connected ? '已连接' : '重连中' }}）</strong>
                <button class="link-button" type="button" @click="noticeOpen = false">关闭</button>
              </div>
              <ul v-if="realtime.notices.length" class="notice-list">
                <li v-for="item in realtime.notices" :key="item.id">
                  <RouterLink v-if="item.orderId" :to="`/work-orders/${item.orderId}`" @click="noticeOpen = false">
                    <strong>{{ item.title }}</strong>
                    <p>{{ item.content }}</p>
                  </RouterLink>
                  <div v-else>
                    <strong>{{ item.title }}</strong>
                    <p>{{ item.content }}</p>
                  </div>
                </li>
              </ul>
              <p v-else class="muted">暂无实时推送消息。</p>
            </div>
          </div>
          <div class="user-copy"><strong>{{ auth.user?.realName || auth.user?.username }}</strong><span>{{ roleText }}</span></div>
          <RouterLink to="/profile" class="avatar" aria-label="个人中心">{{ avatarText }}</RouterLink>
          <button class="utility" type="button" :aria-label="loggingOut ? '退出中' : '退出'" title="退出" :disabled="loggingOut" @click="logout"><LineIcon name="logout"/></button>
        </div>
      </header>
      <main id="main-content" class="page-content" tabindex="-1"><RouterView /></main>
    </div>
  </div>
  <div v-else class="boot-screen"><span class="spinner" />正在恢复登录状态</div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { auth } from './store/auth.js'
import { connectRealtime, disconnectRealtime, markNoticesRead, realtime } from './store/realtime.js'
import { post } from './api/client.js'
import { notify } from './store/toast.js'
import Wordmark from './components/Wordmark.vue'
import LocaleSwitch from './components/LocaleSwitch.vue'
import LineIcon from './components/LineIcon.vue'
import ToastHost from './components/ToastHost.vue'

const route = useRoute()
const router = useRouter()
const mobileOpen = ref(false)
const loggingOut = ref(false)
const noticeOpen = ref(false)
const groups = [
  { label: '总览', items: [
    { path: '/dashboard', title: '工作台' },
    { path: '/profile', title: '个人中心' },
  ] },
  { label: '客户服务', items: [
    { path: '/vehicles', title: '车辆管理', permission: 'vehicle:read' },
    { path: '/appointments', title: '预约管理', permission: 'appointment:read' },
    { path: '/work-orders', title: '维修工单', permission: 'work-order:read' },
  ] },
  { label: '维修协同', items: [
    { path: '/requisitions', title: '领料管理', permission: 'requisition:read' },
    { path: '/quality', title: '质检管理', permission: 'quality:read' },
    { path: '/settlements', title: '结算管理', permission: 'settlement:read' },
  ] },
  { label: '配件库存', items: [
    { path: '/parts', title: '配件档案', permission: 'part:read' },
    { path: '/inventory', title: '库存流水', permission: 'inventory:read' },
  ] },
  { label: '系统设置', items: [
    { path: '/users', title: '用户管理', permission: 'user:read' },
    { path: '/roles', title: '角色权限', permission: 'role:read' },
    { path: '/audit-logs', title: '审计日志', permission: 'audit-log:read' },
  ] },
]
const visibleGroups = computed(() => groups.map((group) => ({ ...group, items: group.items.filter((item) => !item.permission || auth.can(item.permission)) })).filter((group) => group.items.length))
const isPublic = computed(() => route.meta.public)
const roleText = computed(() => auth.user?.roles?.join(' / ') || '—')
const avatarText = computed(() => (auth.user?.realName || auth.user?.username || '用户').slice(0, 1))

function toggleNotices() {
  noticeOpen.value = !noticeOpen.value
  if (noticeOpen.value) markNoticesRead()
}
async function logout() {
  loggingOut.value = true
  try {
    await post('/auth/logout')
    disconnectRealtime()
    auth.clear()
    notify('已安全退出登录')
    await router.replace('/')
  } catch (error) {
    if (auth.token) notify(error.message, 'error')
  } finally {
    loggingOut.value = false
  }
}
function expired() {
  disconnectRealtime()
  auth.clear()
  if (!route.meta.public) {
    notify('登录状态已失效，请重新登录', 'error')
    router.replace({ path: '/login', query: { redirect: route.fullPath } })
  }
}
watch(() => auth.token, (token) => {
  if (token) connectRealtime(() => auth.token)
  else disconnectRealtime()
}, { immediate: true })
watch(() => route.path, () => { mobileOpen.value = false; noticeOpen.value = false })
function onGlobalKeydown(event) {
  if (event.key === 'Escape') {
    noticeOpen.value = false
    mobileOpen.value = false
  }
}
onMounted(() => {
  window.addEventListener('auth:expired', expired)
  window.addEventListener('keydown', onGlobalKeydown)
  auth.refresh().catch((error) => { if (auth.token) notify(error.message, 'error') })
})
onBeforeUnmount(() => {
  window.removeEventListener('auth:expired', expired)
  window.removeEventListener('keydown', onGlobalKeydown)
  disconnectRealtime()
})
</script>
