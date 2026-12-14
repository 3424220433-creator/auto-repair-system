<template>
  <span class="badge" :class="`badge-${tone}`">{{ message(label) }}</span>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { computed } from 'vue'

const props = defineProps({ map: { type: Object, required: true }, value: String })
const label = computed(() => props.map[props.value]?.[0] || props.value || tr('未知'))
const tone = computed(() => props.map[props.value]?.[1] || 'neutral')
</script>
