<template>
  <form ref="login" class="form-stack auth-form" @submit.prevent="submit">
    <label class="field"
      ><span>{{ $t('用户名') }}</span
      ><input
        v-model.trim="form.username"
        autocomplete="username"
        required
        maxlength="30"
        :placeholder="$t('请输入用户名')"
    /></label>
    <div class="field">
      <label for="login-password">{{ $t('密码') }}</label>
      <div class="password-row">
        <input
          id="login-password"
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          autocomplete="current-password"
          required
          maxlength="64"
          :placeholder="$t('请输入密码')"
        />
        <button
          type="button"
          :aria-label="$t(showPassword ? '隐藏密码' : '显示密码')"
          @click="showPassword = !showPassword"
        >
          <LineIcon :name="showPassword ? 'eyeOff' : 'eye'" />
        </button>
      </div>
    </div>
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
          :disabled="captchaLoading || loading"
          :aria-label="$t('刷新图形验证码')"
          :title="$t('点击刷新验证码')"
          @click="loadCaptcha"
        >
          <img v-if="captchaImage" class="captcha-image" :src="captchaImage" :alt="$t('图形验证码图片')" />
          <span v-else>{{ captchaLoading ? $t('加载中…') : $t('刷新验证码') }}</span>
        </button>
      </div>
    </div>
    <p v-if="captchaError || error" class="form-error" role="alert">{{ message(captchaError || error) }}</p>
    <p v-if="registered" class="form-success" role="status">{{ $t('注册成功，请使用新账号登录。') }}</p>
    <button class="button button-primary button-block" type="submit" :disabled="loading || captchaLoading">
      {{ loading ? $t('正在登录…') : $t('登录') }} <LineIcon name="arrow" />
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

import { onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import LineIcon from '../components/LineIcon.vue'
import { useRoute, useRouter } from 'vue-router'
import { afterLogin } from '../router/index.js'
import { get } from '../api/client.js'
import { auth } from '../store/auth.js'

const route = useRoute()
const router = useRouter()
const login = ref(null)
const showPassword = ref(false)
const form = reactive({ username: '', password: '', captchaId: '', captchaCode: '' })
const loading = ref(false)
const captchaLoading = ref(false)
const captchaImage = ref('')
const error = ref('')
const captchaError = ref('')
const registered = ref(route.query.registered === '1')
const accountNames = ['admin', 'owner', 'advisor', 'technician', 'parts', 'inspector', 'cashier']

let validUntil = 0
let observer
async function loadCaptcha() {
  if (captchaLoading.value) return
  captchaLoading.value = true
  form.captchaCode = ''
  form.captchaId = ''
  validUntil = 0
  try {
    const data = await get('/auth/captcha')
    form.captchaId = data.captchaId
    captchaImage.value = data.imageBase64
    captchaError.value = ''
    validUntil = Date.now() + data.expiresInSeconds * 1000
  } catch (err) {
    captchaImage.value = ''
    captchaError.value = err.message || tr('验证码加载失败')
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
      return
    }
    await auth.login(form)
    await router.replace(afterLogin(route.query.redirect))
  } catch (err) {
    error.value = err.message
    await loadCaptcha()
  } finally {
    loading.value = false
  }
}

// Start the server's expiry window near the form, not at the start of the film.
onMounted(() => {
  observer = new IntersectionObserver(
    ([entry]) => {
      if (entry.isIntersecting && Date.now() >= validUntil) loadCaptcha()
    },
    { rootMargin: '220px 0px' },
  )
  observer.observe(login.value)
})
onBeforeUnmount(() => observer.disconnect())
</script>
