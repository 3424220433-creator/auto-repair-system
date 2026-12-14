<template>
  <header ref="header" class="mast" :class="{ 'nav-away': hidden && !open }" @focusin="reveal" @focusout="leaveHeader">
    <a href="#overview" @click.prevent="jump('overview')" aria-label="REVLINE"><Wordmark /></a>
    <button
      ref="menu"
      class="mobile-menu"
      type="button"
      aria-controls="sections"
      :aria-expanded="open === 'menu'"
      :aria-label="$t(open === 'menu' ? '关闭导航' : '打开导航')"
      @click="toggle('menu')"
    >
      <i /><i />
    </button>
    <nav :class="{ expanded: open === 'menu' }" id="sections" :aria-label="$t('主导航')">
      <a
        v-for="(label, id) in sections"
        :key="id"
        :href="'#' + id"
        :aria-current="active === id ? 'location' : null"
        @click.prevent="jump(id)"
        >{{ $t(label) }}</a
      >
      <RouterLink
        class="sign-link"
        :to="auth.token ? '/dashboard' : { path: '/login', query: { redirect: route.query.redirect } }"
        :aria-current="active === 'account' ? 'location' : null"
        @click="close"
        >{{ $t(auth.token ? '工作台' : '登录') }}</RouterLink
      >
    </nav>
    <div class="user-area" @pointerenter="hover" @pointerleave="leave">
      <button
        ref="gear"
        class="settings-toggle"
        type="button"
        :aria-label="$t('快捷设置')"
        :aria-expanded="settingsOpen"
        aria-controls="site-settings"
        @click="toggle('settings')"
        @keydown.down.prevent="enterSettings"
      >
        <LineIcon name="settings" />
      </button>
      <Transition name="unfold">
        <div v-show="settingsOpen" id="site-settings" :inert="!settingsOpen" class="settings-flyout">
          <div class="account-panel">
            <LocaleSwitch @click="escape">
              <LineIcon name="globe" />
              <span class="setting-label">{{ $t('语言') }}</span>
            </LocaleSwitch>
          </div>
        </div>
      </Transition>
    </div>
  </header>
</template>

<script setup>
import { ref, computed, nextTick, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute } from 'vue-router'
import { auth } from '../store/auth.js'
import LocaleSwitch from '../components/LocaleSwitch.vue'
import Wordmark from '../components/Wordmark.vue'
import LineIcon from '../components/LineIcon.vue'
import { useHeaderScroll } from '../components/useHeaderScroll.js'

const sections = { overview: '概览', services: '服务项目', process: '服务流程' }
const active = ref('overview')
const emit = defineEmits(['jump'])
const route = useRoute()
const header = ref(null)
const gear = ref(null)
const menu = ref(null)
const { hidden, reveal } = useHeaderScroll()
const open = ref('')
const settingsOpen = computed(() => open.value === 'settings' || open.value === 'hover')
let timer
function close() {
  clearTimeout(timer)
  open.value = ''
}
function toggle(key) {
  const wasOpen = open.value === key
  close()
  if (!wasOpen) open.value = key
}
function jump(id) {
  close()
  emit('jump', id)
}
function hover(event) {
  if (event.pointerType !== 'mouse') return
  clearTimeout(timer)
  if (!open.value) timer = setTimeout(() => (open.value = 'hover'), 90)
}
function leave(event) {
  if (event.pointerType !== 'mouse') return
  clearTimeout(timer)
  if (open.value === 'hover' && !event.currentTarget.querySelector(':focus-visible')) timer = setTimeout(close, 160)
}
async function enterSettings() {
  clearTimeout(timer)
  open.value = 'settings'
  await nextTick()
  header.value.querySelector('.locale-switch').focus()
}
function escape() {
  if (!open.value) return
  const trigger = open.value === 'menu' ? menu : gear
  close()
  trigger.value.focus({ preventScroll: true })
}
function onKey(event) {
  if (event.key !== 'Escape') return
  if (open.value === 'hover') close()
  else escape()
}
function outside(event) {
  if (!header.value.contains(event.target)) close()
}
function leaveHeader(event) {
  if (event.relatedTarget && !header.value.contains(event.relatedTarget)) close()
}
watch(hidden, (away) => {
  if (away && open.value !== 'menu') close()
})
// Keep language settings within reach on arrival, then yield to tall forms.
function updateNav() {
  const accountTop = document.getElementById('account')?.getBoundingClientRect().top
  if (accountTop <= innerHeight * 0.32) {
    active.value = 'account'
    if (accountTop >= -1 && accountTop <= 1) reveal()
    return
  }
  active.value =
    Object.keys(sections)
      .filter((id) => document.getElementById(id).getBoundingClientRect().top <= innerHeight * 0.32)
      .at(-1) || 'overview'
}
onMounted(() => {
  updateNav()
  document.addEventListener('pointerdown', outside)
  document.addEventListener('keydown', onKey)
  window.addEventListener('scroll', updateNav, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', updateNav)
  clearTimeout(timer)
  document.removeEventListener('pointerdown', outside)
  document.removeEventListener('keydown', onKey)
})
</script>
