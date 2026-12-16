<template>
  <button
    class="locale-switch"
    type="button"
    :aria-label="locale === 'en' ? '切换到中文' : 'Switch to English'"
    @click="toggle"
  >
    <slot />
    <span lang="en" :class="{ chosen: locale === 'en' }">EN</span>
    <span class="slash">/</span>
    <span lang="zh-CN" :class="{ chosen: locale === 'zh' }">中文</span>
  </button>
</template>
<script setup>
import { useI18n } from 'vue-i18n'
const { locale } = useI18n({ useScope: 'global' })
function toggle() {
  locale.value = locale.value === 'en' ? 'zh' : 'en'
}
</script>
<style>
.locale-switch {
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
  min-height: 40px;
  background: none;
  border: 0;
  padding: 0;
  font-size: 12px;
  letter-spacing: 0.04em;
  font-weight: 600;
  color: #a4a5aa;
  cursor: pointer;
}
.locale-switch .slash {
  color: #77787d;
  font-weight: 400;
}
.locale-switch .chosen,
.locale-switch:hover {
  color: white;
}
</style>
