<template>
  <ToastHost />
  <RouterView v-if="isPublic" />
  <div v-else-if="auth.token" class="app-shell">
    <a class="skip-link" href="#main-content">{{ $t('跳转到主要内容') }}</a>
    <aside class="sidebar" :class="{ 'sidebar-open': mobileOpen }">
      <RouterLink to="/" class="sidebar-brand" aria-label="REVLINE"><Wordmark /></RouterLink>
      <nav class="sidebar-nav" :aria-label="$t('主导航')">
        <template v-for="group in visibleGroups" :key="group.label">
          <p class="nav-section">{{ message(group.label) }}</p>
          <RouterLink
            v-for="item in group.items"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ active: item.path === '/work-orders' && route.path.startsWith('/work-orders/') }"
            active-class="active"
            @click="mobileOpen = false"
          >
            <LineIcon :name="item.path" /><span>{{ message(item.title) }}</span>
          </RouterLink>
        </template>
      </nav>
      <div class="sidebar-foot">
        <span class="status-dot" :class="{ online: realtime.connected }" />{{
          realtime.connected ? $t('实时消息已连接') : $t('正在连接…')
        }}
      </div>
    </aside>
    <button v-if="mobileOpen" class="sidebar-shade" :aria-label="$t('关闭导航')" @click="mobileOpen = false" />
    <div class="app-main">
      <header class="topbar">
        <div class="topbar-left">
          <button class="menu-button" type="button" :aria-label="$t('打开导航')" @click="mobileOpen = !mobileOpen">
            <span /><span /><span />
          </button>
          <div>
            <p class="topbar-kicker">{{ $t('驰修 · 运营中心') }}</p>
            <strong>{{ message(route.meta.title || $t('驰修管理')) }}</strong>
          </div>
        </div>
        <div class="user-area">
          <LocaleSwitch />
          <div class="notice-anchor">
            <button
              class="utility"
              type="button"
              :aria-expanded="String(noticeOpen)"
              aria-controls="realtime-notice-panel"
              :aria-label="$t('消息通知{0}', [realtime.unreadCount ? tr('（{0}条未读）', [realtime.unreadCount]) : ''])"
              @click="toggleNotices"
            >
              <span class="ws-dot" :class="{ online: realtime.connected }" aria-hidden="true" />
              <LineIcon name="bell" />
              <span v-if="realtime.unreadCount" class="notice-badge">{{ realtime.unreadCount }}</span>
            </button>
            <div
              v-if="noticeOpen"
              id="realtime-notice-panel"
              class="notice-panel card"
              role="region"
              :aria-label="$t('实时消息')"
            >
              <div class="notice-head">
                <strong>{{ $t('实时消息（{0}）', [realtime.connected ? $t('已连接') : $t('重连中')]) }}</strong>
                <button class="link-button" type="button" @click="noticeOpen = false">{{ $t('关闭') }}</button>
              </div>
              <ul v-if="realtime.notices.length" class="notice-list">
                <li v-for="item in realtime.notices" :key="item.id">
                  <RouterLink v-if="item.orderId" :to="`/work-orders/${item.orderId}`" @click="noticeOpen = false">
                    <strong>{{ message(item.title) }}</strong>
                    <p>{{ noticeText(item.content) }}</p>
                  </RouterLink>
                  <div v-else>
                    <strong>{{ message(item.title) }}</strong>
                    <p>{{ noticeText(item.content) }}</p>
                  </div>
                </li>
              </ul>
              <p v-else class="muted">{{ $t('暂无实时推送消息。') }}</p>
            </div>
          </div>
          <div class="user-copy">
            <strong>{{ auth.user?.realName || auth.user?.username }}</strong
            ><span>{{ roleText }}</span>
          </div>
          <RouterLink to="/profile" class="avatar" :aria-label="$t('个人中心')">{{ avatarText }}</RouterLink>
          <button
            class="utility"
            type="button"
            :aria-label="loggingOut ? $t('退出中') : $t('退出')"
            :title="$t('退出')"
            :disabled="loggingOut"
            @click="logout"
          >
            <LineIcon name="logout" />
          </button>
        </div>
      </header>
      <main id="main-content" class="page-content" tabindex="-1"><RouterView /></main>
    </div>
  </div>
  <div v-else class="boot-screen"><span class="spinner" />{{ $t('正在恢复登录状态') }}</div>
</template>

<script setup>
import { tr, message, noticeText, rolesLabel } from './i18n.js'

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
  {
    label: '总览',
    items: [
      { path: '/dashboard', title: '工作台' },
      { path: '/profile', title: '个人中心' },
    ],
  },
  {
    label: '客户服务',
    items: [
      { path: '/vehicles', title: '车辆管理', permission: 'vehicle:read' },
      { path: '/appointments', title: '预约管理', permission: 'appointment:read' },
      { path: '/work-orders', title: '维修工单', permission: 'work-order:read' },
    ],
  },
  {
    label: '维修协同',
    items: [
      { path: '/requisitions', title: '领料管理', permission: 'requisition:read' },
      { path: '/quality', title: '质检管理', permission: 'quality:read' },
      { path: '/settlements', title: '结算管理', permission: 'settlement:read' },
    ],
  },
  {
    label: '配件库存',
    items: [
      { path: '/parts', title: '配件档案', permission: 'part:read' },
      { path: '/inventory', title: '库存流水', permission: 'inventory:read' },
    ],
  },
  {
    label: '系统设置',
    items: [
      { path: '/users', title: '用户管理', permission: 'user:read' },
      { path: '/roles', title: '角色权限', permission: 'role:read' },
      { path: '/audit-logs', title: '审计日志', permission: 'audit-log:read' },
    ],
  },
]
const visibleGroups = computed(() =>
  groups
    .map((group) => ({ ...group, items: group.items.filter((item) => !item.permission || auth.can(item.permission)) }))
    .filter((group) => group.items.length),
)
const isPublic = computed(() => route.meta.public)
const roleText = computed(() => rolesLabel(auth.user?.roles) || '—')
const avatarText = computed(() => (auth.user?.realName || auth.user?.username || tr('用户')).slice(0, 1))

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
    notify(tr('已安全退出登录'))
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
    notify(tr('登录状态已失效，请重新登录'), 'error')
    router.replace({ path: '/login', query: { redirect: route.fullPath } })
  }
}
watch(
  () => auth.token,
  (token) => {
    if (token) connectRealtime(() => auth.token)
    else disconnectRealtime()
  },
  { immediate: true },
)
watch(
  () => route.path,
  () => {
    mobileOpen.value = false
    noticeOpen.value = false
  },
)
function onGlobalKeydown(event) {
  if (event.key === 'Escape') {
    noticeOpen.value = false
    mobileOpen.value = false
  }
}
onMounted(() => {
  window.addEventListener('auth:expired', expired)
  window.addEventListener('keydown', onGlobalKeydown)
  auth.refresh().catch((error) => {
    if (auth.token) notify(error.message, 'error')
  })
})
onBeforeUnmount(() => {
  window.removeEventListener('auth:expired', expired)
  window.removeEventListener('keydown', onGlobalKeydown)
  disconnectRealtime()
})
</script>
