<template>
  <form class="form-stack auth-form" @submit.prevent="submit">
    <label class="field"
      ><span>{{ $t('用户名') }}</span
      ><input
        v-model.trim="form.username"
        autocomplete="username"
        autofocus
        required
        maxlength="30"
        :placeholder="$t('请输入用户名')"
    /></label>
    <label class="field"
      ><span>{{ $t('密码') }}</span
      ><input
        v-model="form.password"
        type="password"
        autocomplete="current-password"
        required
        maxlength="64"
        :placeholder="$t('请输入密码')"
    /></label>
    <div class="field">
      <label for="login-captcha-code">{{ $t('图形验证码') }}</label>
      <div class="captcha-row">
        <input
          id="login-captcha-code"
          v-model.trim="form.captchaCode"
          required
          maxlength="8"
          autocomplete="off"
          :placeholder="$t('请输入右侧字符')"
        />
        <button
          class="captcha-button"
          type="button"
          :disabled="captchaLoading"
          :aria-label="$t('刷新图形验证码')"
          :title="$t('点击刷新验证码')"
          @click="loadCaptcha"
        >
          <img v-if="captchaImage" class="captcha-image" :src="captchaImage" :alt="$t('图形验证码图片')" />
          <span v-else>{{ captchaLoading ? $t('加载中…') : $t('刷新验证码') }}</span>
        </button>
      </div>
    </div>
    <p v-if="error" class="form-error" role="alert">{{ message(error) }}</p>
    <p v-if="registered" class="form-success" role="status">{{ $t('注册成功，请使用新账号登录。') }}</p>
    <button class="button button-primary button-block" type="submit" :disabled="loading">
      {{ loading ? $t('正在登录…') : $t('登录') }}
    </button>
  </form>
  <p class="auth-switch">
    {{ $t('还没有车主账号？')
    }}<RouterLink :to="{ path: '/register', query: { redirect: route.query.redirect } }" replace>{{
      $t('立即注册')
    }}</RouterLink>
  </p>
  <details class="demo-accounts">
    <summary>{{ $t('演示账号') }}</summary>
    <div>
      <button v-for="name in accountNames" :key="name" type="button" @click="form.username = name">{{ name }}</button>
    </div>
    <small>{{ $t('仅填入用户名，密码请向项目管理员获取。') }}</small>
  </details>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { afterLogin } from '../router/index.js'
import { get } from '../api/client.js'
import { auth } from '../store/auth.js'

const route = useRoute()
const router = useRouter()
const form = reactive({ username: '', password: '', captchaId: '', captchaCode: '' })
const loading = ref(false)
const captchaLoading = ref(false)
const captchaImage = ref('')
const error = ref('')
const registered = ref(route.query.registered === '1')
const accountNames = ['admin', 'owner', 'advisor', 'technician', 'parts', 'inspector', 'cashier']

async function loadCaptcha() {
  captchaLoading.value = true
  try {
    const data = await get('/auth/captcha')
    form.captchaId = data.captchaId
    captchaImage.value = data.imageBase64
  } catch (err) {
    captchaImage.value = ''
    error.value = error.value || err.message || tr('验证码加载失败')
  } finally {
    captchaLoading.value = false
  }
}

async function submit() {
  loading.value = true
  error.value = ''
  registered.value = false
  try {
    if (!form.captchaId) {
      await loadCaptcha()
    }
    await auth.login(form)
    await router.replace(afterLogin(route.query.redirect))
  } catch (err) {
    error.value = err.message
    form.captchaCode = ''
    await loadCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(loadCaptcha)
</script>
