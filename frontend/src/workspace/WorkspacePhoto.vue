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
  '/dashboard': ['dashboard', '50% 54%', '60% 50%', 0.42],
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
<style>
.workspace-photo {
  position: absolute;
  z-index: -1;
  inset: 0 0 auto;
  height: clamp(430px, 58svh, 640px);
  overflow: hidden;
  pointer-events: none;
}
.workspace-photo img {
  position: absolute;
  right: 0;
  width: 74%;
  height: 100%;
  object-fit: cover;
  object-position: var(--focus);
  filter: saturate(var(--saturation));
  mask-image: linear-gradient(90deg, transparent, black 45%);
}
.workspace-photo::after {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(180deg, #030405cf, #03040522 32%, #03040514 43%, #090a0ca8 71%, var(--canvas) 98%),
    linear-gradient(90deg, #07080ac9 20%, #0506095e 53%, #05060928 94%);
}
.workspace-photo.dashboard,
.workspace-photo.forbidden {
  height: max(100svh, 650px);
}
.workspace-photo.dashboard img {
  width: 82%;
  mask-image: linear-gradient(90deg, transparent 4%, #000 60%);
}
.workspace-photo.dashboard::after {
  background:
    linear-gradient(180deg, #030405c4, #03040510 27%, #03040518 58%, #090a0c92 75%, var(--canvas) 100%),
    linear-gradient(90deg, #07080ad9 16%, #07080a78 42%, transparent 71%);
}
.workspace-photo.order-detail {
  height: clamp(490px, 68svh, 680px);
}
.workspace-photo.forbidden img {
  width: 100%;
}
.exposure-enter-active,
.exposure-leave-active {
  transition: opacity 0.45s ease;
}
.exposure-enter-from,
.exposure-leave-to {
  opacity: 0;
}
@supports (animation-timeline: scroll()) {
  @media (prefers-reduced-motion: no-preference) {
    .workspace-photo.dashboard img {
      animation: workshop-shift linear both;
      animation-timeline: scroll(root);
      animation-range: 0 95svh;
    }
    @keyframes workshop-shift {
      to {
        transform: translateY(10%);
        opacity: 0.5;
      }
    }
  }
}
@media (max-width: 980px) {
  .workspace-photo img,
  .workspace-photo.dashboard img {
    width: 100%;
    object-position: var(--portrait);
    mask-image: none;
  }
  .workspace-photo::after {
    background:
      linear-gradient(#040506c9, #05060942 28%, #090a0c94 56%, var(--canvas) 96%),
      linear-gradient(90deg, #060709c9 4%, transparent 100%);
  }
  .workspace-photo.dashboard::after {
    background:
      linear-gradient(#040506cc, transparent 32%, #090a0c22 55%, var(--canvas) 98%),
      linear-gradient(90deg, #07080ae6, #07080ab0 44%, transparent 81%);
  }
  .workspace-photo.dashboard img {
    object-position: 47% 50%;
  }
}
@media (max-width: 620px) {
  .workspace-photo {
    height: 410px;
  }
  .workspace-photo img {
    height: 85%;
  }
  .workspace-photo::after {
    background:
      linear-gradient(#030405a6, #05060922 26%, #090a0cba 59%, var(--canvas) 84%),
      linear-gradient(90deg, #06070990, transparent);
  }
  .workspace-photo.dashboard img {
    height: 85%;
    object-position: var(--portrait);
  }
  .workspace-photo.dashboard::after {
    background:
      linear-gradient(#050609df, #05060938 17%, #090a0c50 36%, #090a0cd6 64%, var(--canvas) 85%),
      linear-gradient(90deg, #06070950, transparent);
  }
}
</style>
