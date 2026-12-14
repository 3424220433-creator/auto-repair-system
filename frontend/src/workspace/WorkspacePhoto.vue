<template>
  <Transition name="exposure" appear>
    <div
      v-if="scene"
      :key="scene.name"
      class="workspace-photo"
      :class="[scene.name, scene.layout]"
      :style="{ '--focus': scene.focus, '--portrait': scene.portrait, '--saturation': scene.saturation }"
      aria-hidden="true"
    >
      <img alt="" :src="'/media/workspace/' + scene.name + '.webp'" fetchpriority="high" />
    </div>
  </Transition>
</template>

<script setup>
import { shallowRef, watch } from 'vue'

const props = defineProps({ shot: Object })
const scene = shallowRef(null)
watch(
  () => props.shot,
  async (shot, _, onCleanup) => {
    if (!shot) {
      scene.value = null
      return
    }
    let stale = false
    onCleanup(() => {
      stale = true
    })
    const incoming = new Image()
    incoming.src = '/media/workspace/' + shot.name + '.webp'
    try {
      await incoming.decode()
      if (!stale) scene.value = shot
    } catch {
      if (!stale) scene.value = null
    }
  },
  { immediate: true },
)
</script>
<style src="./photography.css"></style>
