<template>
  <div class="auth-page">
    <section class="auth-story register-story">
      <div class="auth-brand"><span class="brand-mark">CR</span><span>驰修服务管理</span></div>
      <div class="auth-story-content">
        <p class="eyebrow light">OWNER ACCOUNT</p>
        <h1>从车辆档案开始<br />掌握维修每一步</h1>
        <p>注册账号将自动获得车主角色。登记车辆后即可发起预约，并查看本人车辆的工单、报价与结算进度。</p>
      </div>
      <RouterLink class="auth-back" to="/login">返回账号登录</RouterLink>
    </section>
    <main class="auth-main">
      <div class="auth-card">
        <p class="eyebrow">CREATE ACCOUNT</p>
        <h2>注册车主账号</h2>
        <p class="muted">请填写真实可用的账号资料</p>
        <form class="form-stack auth-form" @submit.prevent="submit">
          <label class="field"><span>用户名</span><input v-model.trim="form.username" required pattern="[A-Za-z0-9_]{3,30}" autocomplete="username" placeholder="3-30 位字母、数字或下划线" /></label>
          <label class="field"><span>真实姓名</span><input v-model.trim="form.realName" required maxlength="50" autocomplete="name" placeholder="请输入姓名" /></label>
          <label class="field"><span>手机号 <small>选填</small></span><input v-model.trim="form.phone" maxlength="20" autocomplete="tel" placeholder="请输入联系电话" /></label>
          <label class="field"><span>密码</span><input v-model="form.password" type="password" required minlength="6" maxlength="64" autocomplete="new-password" placeholder="6-64 位，须同时包含字母和数字" /></label>
          <label class="field"><span>确认密码</span><input v-model="confirmPassword" type="password" required maxlength="64" autocomplete="new-password" placeholder="再次输入密码" /></label>
          <p v-if="error" class="form-error" role="alert">{{ error }}</p>
          <button class="button button-primary button-block" type="submit" :disabled="loading">{{ loading ? '正在注册…' : '创建车主账号' }}</button>
        </form>
        <p class="auth-switch">已有账号？<RouterLink to="/login">直接登录</RouterLink></p>
      </div>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { post } from '../api/client.js'

const router = useRouter()
const form = reactive({ username: '', realName: '', phone: '', password: '' })
const confirmPassword = ref('')
const loading = ref(false)
const error = ref('')

async function submit() {
  error.value = ''
  if (!/^(?=.*[A-Za-z])(?=.*\d).{6,64}$/.test(form.password)) {
    error.value = '密码须为 6-64 位且同时包含字母和数字'
    return
  }
  if (form.password !== confirmPassword.value) {
    error.value = '两次输入的密码不一致'
    return
  }
  loading.value = true
  try {
    await post('/auth/register', form)
    await router.replace({ path: '/login', query: { registered: '1' } })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>
