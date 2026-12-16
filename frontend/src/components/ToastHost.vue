<template>
  <div class="toast-stack" aria-live="polite">
    <button
      v-for="toast in toasts"
      :key="toast.id"
      class="toast"
      :class="`toast-${toast.type}`"
      type="button"
      @click="dismiss(toast.id)"
    >
      <span>{{ message(toast.message) }}</span><span aria-hidden="true">×</span>
    </button>
  </div>
</template>

<script setup>
import { message } from '../i18n.js'

import { toasts, dismiss } from '../store/toast.js'
</script>
