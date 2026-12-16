<template>
  <ToastHost />
  <RouterView v-if="isPublic" />
  <div v-else-if="auth.token" class="app-shell" :data-layout="scene?.layout">
    <a class="skip-link" href="#main-content">{{ $t('跳转到主要内容') }}</a>
    <WorkspacePhoto :shot="scene" />
    <WorkspaceHeader :logging-out="loggingOut" @logout="logout" />
    <main id="main-content" class="page-content" tabindex="-1">
      <RouterView />
      <ServiceNote :page="scene?.name" />
    </main>
  </div>
  <div v-else class="boot-screen"><span class="spinner" />{{ $t('正在恢复登录状态') }}</div>
</template>

<script setup>
import { tr } from './i18n.js'

import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { auth } from './store/auth.js'
import { connectRealtime, disconnectRealtime } from './store/realtime.js'
import { post } from './api/client.js'
import { notify, toasts } from './store/toast.js'
import { scenes } from './workspace/scenes.js'
import ServiceNote from './workspace/ServiceNote.vue'
import WorkspacePhoto from './workspace/WorkspacePhoto.vue'
import WorkspaceHeader from './workspace/WorkspaceHeader.vue'
import ToastHost from './components/ToastHost.vue'

const route = useRoute()
const router = useRouter()
const scene = computed(() => scenes[route.matched.at(-1)?.path])
const loggingOut = ref(false)
const isPublic = computed(() => route.meta.public)

async function logout() {
  loggingOut.value = true
  try {
    await post('/auth/logout')
    disconnectRealtime()
    auth.clear()
    toasts.splice(0)
    await router.replace('/')
  } catch (error) {
    if (auth.token) notify(error.message, 'error')
    else await router.replace('/')
  } finally {
    loggingOut.value = false
  }
}
function expired() {
  disconnectRealtime()
  auth.clear()
  if (loggingOut.value) {
    toasts.splice(0)
    return
  }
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
onMounted(() => {
  window.addEventListener('auth:expired', expired)
  auth.refresh().catch((error) => {
    if (auth.token) notify(error.message, 'error')
  })
})
onBeforeUnmount(() => {
  window.removeEventListener('auth:expired', expired)
  disconnectRealtime()
})
</script>
