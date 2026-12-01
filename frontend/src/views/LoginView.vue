<template>
  <div class="auth-page">
    <section class="auth-story">
      <div class="auth-brand"><span class="brand-mark">CR</span><span>驰修服务管理</span></div>
      <div class="auth-story-content">
        <p class="eyebrow light">AUTO REPAIR OPERATIONS</p>
        <h1>让每一次维修<br />清晰、有序、可追溯</h1>
        <p>从预约接车到结算交车，将车辆、工单、配件与协作流程集中在同一工作空间。</p>
        <div class="auth-flow" aria-label="业务流程">
          <span>预约</span><i /> <span>维修</span><i /> <span>质检</span><i /> <span>交付</span>
        </div>
      </div>
      <p class="auth-story-foot">汽车维修工单与配件管理系统</p>
    </section>
    <main class="auth-main">
      <div class="auth-card">
        <p class="eyebrow">WELCOME BACK</p>
        <h2>登录工作台</h2>
        <p class="muted">使用已启用的系统账号登录</p>
        <form class="form-stack auth-form" @submit.prevent="submit">
          <label class="field"><span>用户名</span><input v-model.trim="form.username" autocomplete="username" required maxlength="30" placeholder="请输入用户名" /></label>
          <label class="field"><span>密码</span><input v-model="form.password" type="password" autocomplete="current-password" required maxlength="64" placeholder="请输入密码" /></label>
          <p v-if="error" class="form-error" role="alert">{{ error }}</p>
          <p v-if="registered" class="form-success" role="status">注册成功，请使用新账号登录。</p>
          <button class="button button-primary button-block" type="submit" :disabled="loading">{{ loading ? '正在登录…' : '登录' }}</button>
        </form>
        <p class="auth-switch">还没有车主账号？<RouterLink to="/register">立即注册</RouterLink></p>
        <div class="demo-accounts">
          <span>后端初始化账号</span>
          <div><button v-for="name in accountNames" :key="name" type="button" @click="form.username = name">{{ name }}</button></div>
          <small>仅填入用户名，密码请向项目管理员获取。</small>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { auth } from '../store/auth.js'

const route = useRoute()
const router = useRouter()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref('')
const registered = ref(route.query.registered === '1')
const accountNames = ['admin', 'owner', 'advisor', 'technician', 'parts', 'inspector', 'cashier']

async function submit() {
  loading.value = true
  error.value = ''
  registered.value = false
  try {
    await auth.login(form)
    const target = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/'
    await router.replace(target)
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>
