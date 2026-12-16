<template>
  <nav v-if="total > 0" class="pagination" :aria-label="$t('分页')">
    <span>{{ $t('共 {0} 条，第 {1} / {2} 页', [total, page, pages]) }}</span>
    <div class="pagination-actions">
      <button
        class="button button-small"
        type="button"
        :disabled="page <= 1 || loading"
        @click="$emit('change', page - 1)"
      >
        {{ $t('上一页') }}
      </button>
      <button
        class="button button-small"
        type="button"
        :disabled="page >= pages || loading"
        @click="$emit('change', page + 1)"
      >
        {{ $t('下一页') }}
      </button>
    </div>
  </nav>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  page: { type: Number, default: 1 },
  size: { type: Number, default: 10 },
  total: { type: Number, default: 0 },
  loading: Boolean,
})
defineEmits(['change'])
const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
</script>
