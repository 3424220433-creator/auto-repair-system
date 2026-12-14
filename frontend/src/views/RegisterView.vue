<template>
        <form class="form-stack auth-form" @submit.prevent="submit">
          <label class="field"><span>用户名</span><input v-model.trim="form.username" required pattern="[A-Za-z0-9_]{3,30}" autocomplete="username" autofocus placeholder="3-30 位字母、数字或下划线" /></label>
          <label class="field"><span>真实姓名</span><input v-model.trim="form.realName" required maxlength="50" autocomplete="name" placeholder="请输入姓名" /></label>
          <label class="field"><span>手机号 <small>选填</small></span><input v-model.trim="form.phone" maxlength="20" autocomplete="tel" placeholder="请输入联系电话" /></label>
          <label class="field"><span>密码</span><input v-model="form.password" type="password" required minlength="6" maxlength="64" autocomplete="new-password" placeholder="6-64 位，须同时包含字母和数字" /></label>
          <label class="field"><span>确认密码</span><input v-model="confirmPassword" type="password" required maxlength="64" autocomplete="new-password" placeholder="再次输入密码" /></label>
          <p v-if="error" class="form-error" role="alert">{{ error }}</p>
          <button class="button button-primary button-block" type="submit" :disabled="loading">{{ loading ? '正在注册…' : '创建车主账号' }}</button>
        </form>
        <p class="auth-switch">已有账号？<RouterLink :to="{path:'/login',query:{redirect:route.query.redirect}}" replace>直接登录</RouterLink></p>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { post } from '../api/client.js'

const router = useRouter()
const route = useRoute()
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
    await router.replace({ path: '/login', query: { registered: '1', redirect: route.query.redirect } })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>
