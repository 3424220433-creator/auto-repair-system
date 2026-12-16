<template>
  <div
    class="workspace-shade"
    :class="{ shown: !!panel || mobileOpen, settings: settingsOpen, drawer: mobileOpen }"
    aria-hidden="true"
    @click="close"
  />
  <header
    ref="header"
    class="topbar"
    :class="{ expanded: mobileOpen, 'nav-away': hidden && !panel && !mobileOpen }"
    @focusin="reveal"
    @keydown.esc.stop="escape"
    @focusout="leaveHeader"
  >
    <RouterLink class="workspace-brand" to="/" aria-label="REVLINE"><Wordmark /></RouterLink>
    <button
      ref="menuToggle"
      class="menu-button"
      type="button"
      aria-controls="workspace-nav"
      :aria-expanded="mobileOpen"
      :aria-label="$t(mobileOpen ? '关闭导航' : '打开导航')"
      @click="toggleMobile"
    >
      <span /><span />
    </button>
    <nav id="workspace-nav" :aria-label="$t('主导航')" class="workspace-nav">
      <RouterLink class="category" to="/dashboard" @click="close" @pointerenter="dismissGroup">{{
        $t('工作台')
      }}</RouterLink>
      <div
        v-for="(group, index) in visibleGroups"
        :key="group.label"
        class="nav-category"
        @pointerenter="hover($event, group.label)"
        @pointerleave="leave($event, group.label)"
        @focusout="leaveGroup($event, group.label)"
      >
        <button
          type="button"
          class="category"
          :class="{ current: group.items.some(active) }"
          :aria-expanded="panel === group.label"
          :aria-controls="'category-' + index"
          @click="toggle(group.label)"
          @keydown.down.prevent="enterGroup($event, group.label)"
        >
          {{ $t(group.label) }} <svg viewBox="0 0 12 8" aria-hidden="true"><path d="m1 1 5 5 5-5" /></svg>
        </button>
        <Transition name="unfold">
          <div
            v-show="panel === group.label"
            :inert="panel !== group.label"
            :id="'category-' + index"
            class="subnav"
          >
            <RouterLink
              v-for="item in group.items"
              :key="item.path"
              :to="item.path"
              :class="{ current: active(item) }"
              @click="close"
              >{{ $t(item.title) }}</RouterLink
            >
          </div>
        </Transition>
      </div>
    </nav>
    <div
      class="user-area"
      @pointerenter="hover($event, 'settings')"
      @pointerleave="leave($event, 'settings')"
      @focusout="leaveGroup($event, 'settings')"
    >
      <button
        ref="settingsButton"
        class="settings-toggle"
        type="button"
        :aria-label="$t('快捷设置') + unreadLabel"
        :aria-expanded="settingsOpen"
        aria-controls="workspace-settings"
        @click="toggle('settings')"
        @keydown.down.prevent="enterGroup($event, 'settings')"
      >
        <LineIcon name="settings" />
        <span v-if="realtime.unreadCount" class="unread-dot" aria-hidden="true" />
      </button>
      <Transition name="unfold">
        <div v-show="settingsOpen" id="workspace-settings" :inert="!settingsOpen" class="settings-flyout">
          <div v-if="panel !== 'notices'" id="workspace-account" class="account-panel">
            <RouterLink
              class="profile-link"
              to="/profile"
              :aria-label="$t('个人中心')"
              :title="$t('个人中心')"
              @click="close"
            >
              <span class="avatar">{{ name.slice(0, 1) }}</span>
              <span class="identity">
                <strong>{{ name }}</strong>
                <small>{{ rolesLabel(auth.user?.roles) || '—' }}</small>
              </span>
              <LineIcon name="arrow" />
            </RouterLink>
            <LocaleSwitch @click="escape">
              <LineIcon name="globe" />
              <span class="setting-label">{{ $t('语言') }}</span>
            </LocaleSwitch>
            <button
              ref="notificationButton"
              class="notifications"
              type="button"
              :aria-label="$t('消息通知{0}', [unreadLabel])"
              @click="showNotifications"
            >
              <LineIcon name="bell" />
              <span class="setting-label">{{ $t('消息通知{0}', ['']) }}</span>
              <span v-if="realtime.unreadCount" class="notice-badge">{{ realtime.unreadCount }}</span>
              <span v-else class="ws-dot" :class="{ online: realtime.connected }" aria-hidden="true" />
            </button>
            <button type="button" :disabled="loggingOut" @click="$emit('logout')">
              <LineIcon name="logout" /> {{ $t(loggingOut ? '退出中' : '退出') }}
            </button>
          </div>
          <div v-else id="realtime-notice-panel" class="notice-panel" role="region" :aria-label="$t('实时消息')">
            <div class="notice-head">
              <button ref="backButton" type="button" :aria-label="$t('返回设置')" @click="escape">
                <LineIcon name="arrow" />
              </button>
              <strong>{{ $t('实时消息（{0}）', [realtime.connected ? $t('已连接') : $t('重连中')]) }}</strong>
            </div>
            <ul v-if="realtime.notices.length" class="notice-list">
              <li v-for="item in realtime.notices" :key="item.id">
                <RouterLink v-if="item.orderId" :to="'/work-orders/' + item.orderId" @click="close">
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
      </Transition>
    </div>
  </header>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { message, noticeText, rolesLabel, tr } from '../i18n.js'
import { auth } from '../store/auth.js'
import { markNoticesRead, realtime } from '../store/realtime.js'
import LocaleSwitch from '../components/LocaleSwitch.vue'
import Wordmark from '../components/Wordmark.vue'
import LineIcon from '../components/LineIcon.vue'
import { useHeaderScroll } from '../components/useHeaderScroll.js'
import { visibleGroups } from './navigation.js'
import './header.css'

defineProps({ loggingOut: Boolean })
defineEmits(['logout'])
const name = computed(() => auth.user?.realName || auth.user?.username || tr('用户'))
const route = useRoute()
const active = (item) => route.path === item.path || route.path.startsWith(item.path + '/')
const header = ref(null)
const menuToggle = ref(null)
const { hidden, reveal } = useHeaderScroll()
const panel = ref('')
const mobileOpen = ref(false)
const settingsButton = ref(null)
const notificationButton = ref(null)
const backButton = ref(null)
const settingsOpen = computed(() => panel.value === 'settings' || panel.value === 'notices')
const unreadLabel = computed(() => realtime.unreadCount ? tr('（{0}条未读）', [realtime.unreadCount]) : '')
const narrow = matchMedia('(max-width: 980px)')
let timer
let hovered = false

function setPanel(key = '') {
  clearTimeout(timer)
  hovered = false
  if (key) reveal()
  panel.value = key
}
function close() {
  setPanel()
  mobileOpen.value = false
}
function toggle(key) {
  if (key === 'settings') mobileOpen.value = false
  const open = key === 'settings' ? settingsOpen.value : panel.value === key
  setPanel(open && !hovered ? '' : key)
}
async function showNotifications() {
  setPanel('notices')
  markNoticesRead()
  await nextTick()
  backButton.value?.focus()
}
function toggleMobile() {
  setPanel()
  reveal()
  mobileOpen.value = !mobileOpen.value
}
function dismissGroup() {
  if (hovered) setPanel()
}
function hover(e, key) {
  if (e.pointerType !== 'mouse' || (narrow.matches && key !== 'settings')) return
  clearTimeout(timer)
  if (panel.value === key || (key === 'settings' && settingsOpen.value)) return
  timer = setTimeout(() => {
    if (key === 'settings') mobileOpen.value = false
    setPanel(key)
    hovered = true
  }, 90)
}
function leave(e, key) {
  if (e.pointerType !== 'mouse' || (narrow.matches && key !== 'settings')) return
  clearTimeout(timer)
  if (e.currentTarget.querySelector(':focus-visible')) return
  if (panel.value === key && hovered) timer = setTimeout(dismissGroup, 160)
}
async function enterGroup(event, key) {
  const group = event.currentTarget.parentElement
  if (key === 'settings') mobileOpen.value = false
  setPanel(key)
  await nextTick()
  group.querySelector('a')?.focus()
}
function leaveGroup(e, key) {
  if (panel.value === key && e.relatedTarget && !e.currentTarget.contains(e.relatedTarget)) setPanel()
}
function leaveHeader(e) {
  if (e.relatedTarget && !header.value.contains(e.relatedTarget)) close()
}
async function escape() {
  if (panel.value === 'notices') {
    setPanel('settings')
    await nextTick()
    notificationButton.value?.focus()
  } else if (panel.value) {
    const trigger = settingsOpen.value ? settingsButton.value : header.value.querySelector('.category[aria-expanded=true]')
    setPanel()
    trigger?.focus()
  } else if (mobileOpen.value) {
    close()
    menuToggle.value.focus()
  }
}
function onKey(e) {
  if (e.key === 'Escape' && (panel.value || mobileOpen.value)) escape()
}
watch(hidden, (away) => {
  if (!away) return
  if (!panel.value) clearTimeout(timer)
  if (hovered) dismissGroup()
  else if (panel.value || mobileOpen.value) reveal()
})
watch(() => route.fullPath, () => {
  close()
  reveal()
})
watch(mobileOpen, (open) => document.body.classList.toggle('workspace-menu-open', open))
onMounted(() => {
  window.addEventListener('keydown', onKey)
  narrow.addEventListener('change', close)
})
onBeforeUnmount(() => {
  clearTimeout(timer)
  document.body.classList.remove('workspace-menu-open')
  window.removeEventListener('keydown', onKey)
  narrow.removeEventListener('change', close)
})
</script>
