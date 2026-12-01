<template>
  <div class="modal-backdrop" @mousedown.self="$emit('close')">
    <section class="modal" :class="wide ? 'modal-wide' : ''" role="dialog" aria-modal="true" :aria-label="title">
      <header class="modal-header">
        <div>
          <p v-if="eyebrow" class="eyebrow">{{ eyebrow }}</p>
          <h2>{{ title }}</h2>
        </div>
        <button class="icon-button" type="button" aria-label="关闭" @click="$emit('close')">×</button>
      </header>
      <div class="modal-body"><slot /></div>
      <footer v-if="$slots.footer" class="modal-footer"><slot name="footer" /></footer>
    </section>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted } from 'vue'

defineProps({ title: String, eyebrow: String, wide: Boolean })
const emit = defineEmits(['close'])
function onKey(event) {
  if (event.key === 'Escape') emit('close')
}
onMounted(() => {
  document.body.classList.add('modal-open')
  window.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  document.body.classList.remove('modal-open')
  window.removeEventListener('keydown', onKey)
})
</script>
