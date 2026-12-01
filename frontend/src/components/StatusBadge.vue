<template>
  <span class="badge" :class="`badge-${tone}`">{{ label }}</span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ map: { type: Object, required: true }, value: String })
const label = computed(() => props.map[props.value]?.[0] || props.value || '未知')
const tone = computed(() => props.map[props.value]?.[1] || 'neutral')
</script>
