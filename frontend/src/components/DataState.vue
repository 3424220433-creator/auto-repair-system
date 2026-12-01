<template>
  <div v-if="loading" class="state-panel"><span class="spinner" />正在加载数据</div>
  <div v-else-if="error" class="state-panel state-error">
    <strong>数据加载失败</strong><p>{{ error }}</p>
    <button class="button" type="button" @click="$emit('retry')">重新加载</button>
  </div>
  <div v-else-if="empty" class="state-panel"><strong>暂无数据</strong><p>{{ emptyText }}</p></div>
</template>

<script setup>
defineProps({ loading: Boolean, error: String, empty: Boolean, emptyText: { type: String, default: '当前条件下没有查询到记录。' } })
defineEmits(['retry'])
</script>
