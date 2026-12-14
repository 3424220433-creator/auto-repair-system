<template>
  <Transition name="exposure" appear>
    <div
      v-if="scene"
      :key="scene.name"
      class="workspace-photo"
      :class="scene.name"
      :style="{ '--focus': scene.focus, '--portrait': scene.portrait, '--saturation': scene.saturation }"
      aria-hidden="true"
    >
      <img alt="" :src="'/media/workspace/' + scene.name + '.webp'" fetchpriority="high" />
    </div>
  </Transition>
</template>

<script setup>
import { computed, shallowRef, watch } from 'vue'
import { useRoute } from 'vue-router'

// The router's path pattern keeps filters and order IDs from restarting a scene.
const scenes = {
  '/dashboard': ['dashboard', '50% 51%', '56% 50%', 0.82],
  '/profile': ['profile', '45% 48%', '39% 50%', 0.59],
  '/vehicles': ['vehicles', '52% 68%', '49% 50%', 0.75],
  '/appointments': ['appointments', '50% 56%', '54% 40%', 0.55],
  '/work-orders': ['work-orders', '48% 60%', '42% 52%', 0.6],
  '/work-orders/:id': ['order-detail', '58% 45%', '58% 42%', 0.56],
  '/quality': ['quality', '50% 66%', '51% 54%', 0.28],
  '/requisitions': ['requisitions', '50% 55%', '50% 50%', 0.45],
  '/settlements': ['settlements', '50% 48%', '51% 53%', 0.64],
  '/parts': ['parts', '50% 51%', '55% 50%', 0.29],
  '/inventory': ['inventory', '50% 43%', '50% 45%', 0.42],
  '/users': ['users', '50% 51%', '88% 51%', 0.32],
  '/roles': ['roles', '50% 48%', '60% 50%', 0.48],
  '/audit-logs': ['audit-logs', '50% 52%', '50% 50%', 0.55],
  '/403': ['forbidden', '50% 58%', '50% 55%', 0.38],
}
const route = useRoute()
const current = computed(() => scenes[route.matched.at(-1)?.path])
const scene = shallowRef(null)
watch(
  current,
  async (shot, _, onCleanup) => {
    if (!shot) {
      scene.value = null
      return
    }
    let stale = false
    onCleanup(() => {
      stale = true
    })
    const [name, focus, portrait, saturation] = shot
    const incoming = new Image()
    incoming.src = '/media/workspace/' + name + '.webp'
    try {
      await incoming.decode()
      if (!stale) scene.value = { name, focus, portrait, saturation }
    } catch {
      if (!stale) scene.value = null
    }
  },
  { immediate: true },
)
</script>
<style src="./photography.css"></style>
