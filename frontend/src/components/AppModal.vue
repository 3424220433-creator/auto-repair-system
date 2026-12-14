<template>
  <div class="modal-backdrop" @mousedown.self="$emit('close')">
    <section
      ref="dialogRef"
      class="modal"
      :class="wide ? 'modal-wide' : ''"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="titleId"
      tabindex="-1"
    >
      <header class="modal-header">
        <div>
          <p v-if="eyebrow" class="eyebrow">{{ eyebrow }}</p>
          <h2 :id="titleId">{{ title }}</h2>
        </div>
        <LocaleSwitch />
        <button class="icon-button" type="button" :aria-label="$t('关闭弹窗')" @click="$emit('close')">×</button>
      </header>
      <div class="modal-body"><slot /></div>
      <footer v-if="$slots.footer" class="modal-footer"><slot name="footer" /></footer>
    </section>
  </div>
</template>

<script setup>
import LocaleSwitch from './LocaleSwitch.vue'
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'

defineProps({ title: String, eyebrow: String, wide: Boolean })
const emit = defineEmits(['close'])
const dialogRef = ref(null)
const titleId = `modal-title-${Math.random().toString(36).slice(2, 8)}`
let previouslyFocused = null

function focusableElements() {
  if (!dialogRef.value) return []
  return Array.from(
    dialogRef.value.querySelectorAll(
      'a[href], summary, button:not(:disabled), input:not(:disabled):not([type="hidden"]), select:not(:disabled), textarea:not(:disabled), [tabindex]:not([tabindex="-1"])',
    ),
  ).filter((element) => element.getClientRects().length)
}

function onKey(event) {
  if (event.key === 'Escape') {
    emit('close')
    return
  }
  if (event.key !== 'Tab') return
  const focusables = focusableElements()
  if (!focusables.length) {
    event.preventDefault()
    dialogRef.value?.focus()
    return
  }
  const first = focusables[0]
  const last = focusables[focusables.length - 1]
  if (event.shiftKey && (document.activeElement === first || document.activeElement === dialogRef.value)) {
    event.preventDefault()
    last.focus()
  } else if (!event.shiftKey && document.activeElement === last) {
    event.preventDefault()
    first.focus()
  }
}

onMounted(async () => {
  previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null
  document.body.classList.add('modal-open')
  window.addEventListener('keydown', onKey)
  await nextTick()
  const autofocused = dialogRef.value?.querySelector(
    '[autofocus], input:not([type=hidden]):not(:disabled), textarea:not(:disabled), select:not(:disabled)',
  )
  const focusables = focusableElements()
  if (autofocused instanceof HTMLElement) {
    autofocused.focus()
  } else if (focusables.length) {
    focusables[0].focus()
  } else {
    dialogRef.value?.focus()
  }
})

onBeforeUnmount(() => {
  document.body.classList.remove('modal-open')
  window.removeEventListener('keydown', onKey)
  if (previouslyFocused && document.contains(previouslyFocused)) {
    previouslyFocused.focus()
  }
})
</script>
