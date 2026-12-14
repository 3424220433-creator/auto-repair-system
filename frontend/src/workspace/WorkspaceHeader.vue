<template>
  <div
    class="workspace-shade"
    :class="{ shown: !!panel || mobileOpen, account: panel === 'account', drawer: mobileOpen }"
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
    <div class="user-area">
      <LocaleSwitch />
      <div class="notice-anchor">
        <button
          type="button"
          class="utility"
          :aria-expanded="panel === 'notices'"
          aria-controls="realtime-notice-panel"
          :aria-label="$t('消息通知{0}', [realtime.unreadCount ? $t('（{0}条未读）', [realtime.unreadCount]) : ''])"
          @click="toggle('notices')"
        >
          <span class="ws-dot" :class="{ online: realtime.connected }" aria-hidden="true" />
          <LineIcon name="bell" />
          <span v-if="realtime.unreadCount" class="notice-badge">{{ realtime.unreadCount }}</span>
        </button>
        <Transition name="unfold">
          <div
            v-show="panel === 'notices'"
            :inert="panel !== 'notices'"
            id="realtime-notice-panel"
            class="notice-panel"
            role="region"
            :aria-label="$t('实时消息')"
          >
            <div class="notice-head">
              <strong>{{ $t('实时消息（{0}）', [realtime.connected ? $t('已连接') : $t('重连中')]) }}</strong>
              <button class="link-button" type="button" @click="escape">{{ $t('关闭') }}</button>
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
        </Transition>
      </div>
      <div class="account-anchor">
        <button
          type="button"
          class="avatar"
          :aria-label="$t('账户菜单')"
          :aria-expanded="panel === 'account'"
          aria-controls="workspace-account"
          @click="toggle('account')"
        >
          {{ name.slice(0, 1) }}
        </button>
        <Transition name="unfold">
          <div
            v-show="panel === 'account'"
            :inert="panel !== 'account'"
            id="workspace-account"
            class="account-panel"
          >
            <strong>{{ name }}</strong><span>{{ rolesLabel(auth.user?.roles) || '—' }}</span>
            <RouterLink to="/profile" @click="close">{{ $t('个人中心') }} <LineIcon name="/profile" /></RouterLink>
            <button type="button" :disabled="loggingOut" @click="$emit('logout')">
              {{ $t(loggingOut ? '退出中' : '退出') }} <LineIcon name="logout" />
            </button>
          </div>
        </Transition>
      </div>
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
  if (key === 'account' || key === 'notices') mobileOpen.value = false
  setPanel(panel.value === key && !hovered ? '' : key)
  if (panel.value === 'notices') markNoticesRead()
}
function toggleMobile() {
  setPanel()
  reveal()
  mobileOpen.value = !mobileOpen.value
}
function dismissGroup() {
  if (!narrow.matches && hovered) setPanel()
}
function hover(e, key) {
  if (narrow.matches || e.pointerType !== 'mouse') return
  clearTimeout(timer)
  if (panel.value === key) return
  timer = setTimeout(() => {
    setPanel(key)
    hovered = true
  }, 90)
}
function leave(e, key) {
  if (narrow.matches || e.pointerType !== 'mouse') return
  clearTimeout(timer)
  if (panel.value === key && hovered) timer = setTimeout(dismissGroup, 160)
}
async function enterGroup(event, key) {
  const group = event.currentTarget.parentElement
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
function escape() {
  if (panel.value) {
    const trigger = header.value.querySelector('button[aria-expanded=true]:not(.menu-button)')
    setPanel()
    trigger?.focus()
  } else if (mobileOpen.value) {
    close()
    menuToggle.value.focus()
  }
}
function onKey(e) {
  if (e.key === 'Escape' && panel.value) close()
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
