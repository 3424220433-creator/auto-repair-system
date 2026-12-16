<template>
  <div class="page-stack profile-page">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('我的账号') }}</p>
        <h1>{{ $t('个人中心') }}</h1>
        <p>{{ $t('管理联系信息、登录密码和账号安全。') }}</p>
      </div>
    </section>

    <DataState :loading="loading" :error="loadError" :empty="false" @retry="loadProfile" />

    <div v-if="!loading && !loadError && profile" class="detail-columns">
      <div class="page-stack">
        <section class="card profile-form-card">
          <aside
            class="profile-form-stage profile-form-stage-photo"
            :style="{
              '--stage-focus': profileInfoScene.focus,
              '--stage-banner-focus': profileInfoScene.bannerFocus,
              '--stage-sat': profileInfoScene.saturation,
            }"
          >
            <img :src="profileInfoScene.src" alt="" loading="lazy" decoding="async" />
            <div class="profile-form-stage-copy">
              <p class="eyebrow">{{ $t('我的账号') }}</p>
              <h2>{{ $t('基本资料') }}</h2>
              <p class="muted">{{ $t('修改真实姓名与联系电话后会同步更新顶部账号显示。') }}</p>
            </div>
          </aside>
          <div class="profile-form-body">
          <form class="form-stack" @submit.prevent="saveProfile">
            <label class="field">
              <span>{{ $t('登录用户名') }}</span>
              <input :value="profile.username" disabled />
            </label>
            <label class="field">
              <span>{{ $t('真实姓名') }}</span>
              <input
                v-model.trim="profileForm.realName"
                required
                maxlength="50"
                autocomplete="name"
                :placeholder="$t('请输入真实姓名')"
              />
            </label>
            <label class="field">
              <span
                >{{ $t('联系电话') }} <small>{{ $t('选填') }}</small></span
              >
              <input
                v-model.trim="profileForm.phone"
                maxlength="20"
                autocomplete="tel"
                :placeholder="$t('请输入联系电话')"
              />
            </label>
            <p v-if="profileError" class="form-error" role="alert">{{ message(profileError) }}</p>
            <div class="inline-actions">
              <button class="button button-primary" type="submit" :disabled="savingProfile">
                {{ savingProfile ? $t('保存中…') : $t('保存资料') }}
              </button>
              <button class="button" type="button" :disabled="savingProfile" @click="resetProfileForm">
                {{ $t('重置') }}
              </button>
            </div>
          </form>
          </div>
        </section>

        <section class="card profile-form-card">
          <aside
            class="profile-form-stage profile-form-stage-sketch"
            :style="{
              '--stage-focus': profilePasswordScene.focus,
              '--stage-banner-focus': profilePasswordScene.bannerFocus,
            }"
          >
            <img :src="profilePasswordScene.src" alt="" loading="lazy" decoding="async" />
            <div class="profile-form-stage-copy">
              <p class="eyebrow">{{ $t('账号安全') }}</p>
              <h2>{{ $t('修改登录密码') }}</h2>
              <p class="muted">{{ $t('修改成功后服务端会立即使原有登录凭证失效，需要重新登录。') }}</p>
            </div>
          </aside>
          <div class="profile-form-body">
          <form class="form-stack" @submit.prevent="savePassword">
            <label class="field">
              <span>{{ $t('原密码') }}</span>
              <input
                v-model="passwordForm.oldPassword"
                type="password"
                required
                maxlength="64"
                autocomplete="current-password"
                :placeholder="$t('请输入当前密码')"
              />
            </label>
            <label class="field">
              <span>{{ $t('新密码') }}</span>
              <input
                v-model="passwordForm.newPassword"
                type="password"
                required
                minlength="6"
                maxlength="64"
                autocomplete="new-password"
                :placeholder="$t('6-64 位，须同时包含字母和数字')"
              />
            </label>
            <label class="field">
              <span>{{ $t('确认新密码') }}</span>
              <input
                v-model="passwordForm.confirmPassword"
                type="password"
                required
                maxlength="64"
                autocomplete="new-password"
                :placeholder="$t('请再次输入新密码')"
              />
            </label>
            <p v-if="passwordError" class="form-error" role="alert">{{ message(passwordError) }}</p>
            <div class="inline-actions">
              <button class="button button-primary" type="submit" :disabled="savingPassword">
                {{ savingPassword ? $t('提交中…') : $t('更新密码') }}
              </button>
            </div>
          </form>
          </div>
        </section>
      </div>

      <aside class="card profile-card">
        <h2>{{ $t('账号与权限概览') }}</h2>
        <dl class="profile-list">
          <div>
            <dt>{{ $t('用户编号') }}</dt>
            <dd>#{{ profile.id }}</dd>
          </div>
          <div>
            <dt>{{ $t('登录账号') }}</dt>
            <dd>{{ profile.username }}</dd>
          </div>
          <div>
            <dt>{{ $t('账号状态') }}</dt>
            <dd>{{ profile.enabled ? $t('已启用') : $t('已禁用') }}</dd>
          </div>
          <div>
            <dt>{{ $t('持有角色') }}</dt>
            <dd>{{ rolesLabel(profile.roles) || $t('未分配') }}</dd>
          </div>
          <div>
            <dt>{{ $t('创建时间') }}</dt>
            <dd>{{ dateTime(profile.createdAt, true) }}</dd>
          </div>
          <div>
            <dt>{{ $t('最近更新') }}</dt>
            <dd>{{ dateTime(profile.updatedAt, true) }}</dd>
          </div>
        </dl>
        <div class="permission-box">
          <strong>{{ $t('当前已授予') }} {{ (profile.permissions || []).length }} {{ $t('项权限') }}</strong>
          <div class="permission-tags">
            <span v-for="permission in profile.permissions" :key="permission">{{ permission }}</span>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { rolesLabel, tr, message } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { get, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { dateTime } from '../utils/format.js'
import DataState from '../components/DataState.vue'
import { formScenes } from '../components/formScenes.js'

const profileInfoScene = formScenes['profile-info']
const profilePasswordScene = formScenes['profile-password']

const router = useRouter()
const profile = ref(null)
const loading = ref(false)
const loadError = ref('')
const savingProfile = ref(false)
const profileError = ref('')
const savingPassword = ref(false)
const passwordError = ref('')

const profileForm = reactive({ realName: '', phone: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

function resetProfileForm() {
  if (!profile.value) return
  profileForm.realName = profile.value.realName || ''
  profileForm.phone = profile.value.phone || ''
  profileError.value = ''
}

async function loadProfile() {
  loading.value = true
  loadError.value = ''
  try {
    profile.value = await get('/profile')
    resetProfileForm()
  } catch (err) {
    loadError.value = err.message
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  profileError.value = ''
  savingProfile.value = true
  try {
    profile.value = await put('/profile', { realName: profileForm.realName, phone: profileForm.phone })
    resetProfileForm()
    await auth.refresh()
    notify(tr('个人资料已更新'))
  } catch (err) {
    profileError.value = err.message
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  passwordError.value = ''
  if (!/^(?=.*[A-Za-z])(?=.*\d).{6,64}$/.test(passwordForm.newPassword)) {
    passwordError.value = '新密码须为 6-64 位且同时包含字母和数字'
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    passwordError.value = '两次输入的新密码不一致'
    return
  }
  savingPassword.value = true
  try {
    await put('/profile/password', {
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    auth.clear()
    notify(tr('密码修改成功，请使用新密码重新登录'))
    await router.replace('/login')
  } catch (err) {
    passwordError.value = err.message
  } finally {
    savingPassword.value = false
  }
}

onMounted(loadProfile)
</script>
