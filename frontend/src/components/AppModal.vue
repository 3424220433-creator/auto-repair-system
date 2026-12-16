<template>
  <div class="modal-backdrop" @mousedown.self="$emit('close')">
    <section
      ref="dialogRef"
      class="modal"
      :class="[
        wide ? 'modal-wide' : '',
        stage ? 'modal-staged' : '',
        stage && compact && !wide ? 'modal-compact' : '',
      ]"
      role="dialog"
      aria-modal="true"
      :aria-labelledby="titleId"
      tabindex="-1"
    >
      <template v-if="stage">
        <aside
          class="modal-stage"
          :class="`modal-stage-${stage.kind}`"
          :style="{
            '--stage-focus': stage.focus,
            '--stage-banner-focus': stage.bannerFocus,
            '--stage-sat': stage.saturation,
          }"
        >
          <img :src="stage.src" alt="" loading="eager" decoding="async" />
          <div class="modal-stage-caption">
            <p v-if="eyebrow" class="eyebrow">{{ eyebrow }}</p>
            <h2 :id="titleId">{{ title }}</h2>
            <p v-if="subtitle" class="modal-stage-subtitle">{{ subtitle }}</p>
          </div>
        </aside>
        <div class="modal-utility">
          <LocaleSwitch />
          <button class="icon-button" type="button" :aria-label="$t('关闭弹窗')" @click="$emit('close')">×</button>
        </div>
        <div class="modal-main">
          <div class="modal-body"><slot /></div>
          <footer v-if="$slots.footer" class="modal-footer"><slot name="footer" /></footer>
        </div>
      </template>
      <template v-else>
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
      </template>
    </section>
  </div>
</template>

<script setup>
import LocaleSwitch from './LocaleSwitch.vue'
import { getFormScene } from './formScenes.js'
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({
  title: String,
  eyebrow: String,
  subtitle: String,
  scene: String,
  wide: Boolean,
  compact: Boolean,
})
const emit = defineEmits(['close'])
const stage = computed(() => getFormScene(props.scene))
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
    '[autofocus], input:not([type=hidden]):not([type=checkbox]):not([type=radio]):not(:disabled), textarea:not(:disabled), select:not(:disabled)',
  )
  if (autofocused instanceof HTMLElement) {
    autofocused.focus({ preventScroll: true })
  } else {
    dialogRef.value?.focus({ preventScroll: true })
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
