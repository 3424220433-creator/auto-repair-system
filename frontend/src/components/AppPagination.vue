<template>
  <nav v-if="total > 0" class="pagination" aria-label="分页">
    <span>共 {{ total }} 条，第 {{ page }} / {{ pages }} 页</span>
    <div class="pagination-actions">
      <button class="button button-small" type="button" :disabled="page <= 1 || loading" @click="$emit('change', page - 1)">上一页</button>
      <button class="button button-small" type="button" :disabled="page >= pages || loading" @click="$emit('change', page + 1)">下一页</button>
    </div>
  </nav>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({ page: { type: Number, default: 1 }, size: { type: Number, default: 10 }, total: { type: Number, default: 0 }, loading: Boolean })
defineEmits(['change'])
const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
</script>
