<template>
  <section class="card narrow-card">
    <p class="eyebrow">{{ $t('访问受限') }}</p>
    <div class="error-code">403</div>
    <h1>{{ $t('当前账号无权访问此页面') }}</h1>
    <p class="muted">{{ $t('页面入口由当前用户权限决定。如确需访问，请联系系统管理员调整角色权限。') }}</p>
    <RouterLink class="button button-primary" to="/dashboard">{{ $t('返回工作台') }}</RouterLink>
  </section>
</template>
<script setup></script>
