<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('人员与权限') }}</p>
        <h1>{{ $t('用户管理') }}</h1>
        <p>{{ $t('维护用户资料、启禁状态与角色分配，变更角色后原登录凭证将失效。') }}</p>
      </div>
      <button v-if="auth.can('user:create')" class="button button-primary" @click="openCreate">
        {{ $t('创建用户') }}
      </button>
    </section>
    <section class="card filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span>{{ $t('用户名或姓名') }}</span
          ><input v-model.trim="filters.keyword" :placeholder="$t('输入关键字')" /></label
        ><label class="field"
          ><span>{{ $t('账号状态') }}</span
          ><select v-model="filters.enabled">
            <option value="">{{ $t('全部') }}</option>
            <option value="true">{{ $t('启用') }}</option>
            <option value="false">{{ $t('禁用') }}</option>
          </select></label
        >
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button
          ><button class="button" type="button" @click="reset">{{ $t('重置') }}</button>
        </div>
      </form>
    </section>
    <section class="card table-card">
      <div class="table-meta">
        <strong>{{ $t('系统用户') }}</strong
        ><span>{{ $t('删除为后端软删除，当前登录用户不能删除或禁用自己') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有用户记录。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('用户') }}</th>
              <th>{{ $t('联系电话') }}</th>
              <th>{{ $t('角色') }}</th>
              <th>{{ $t('状态') }}</th>
              <th>{{ $t('用户 ID') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in page.records" :key="user.id">
              <td>
                <span class="cell-main">{{ user.realName }}</span
                ><span class="cell-sub">{{ user.username }}</span>
              </td>
              <td>{{ user.phone || '—' }}</td>
              <td>
                <div class="role-tags">
                  <span v-for="role in user.roleCodes" :key="role" class="badge badge-info">{{ roleName(role) }}</span>
                </div>
              </td>
              <td>
                <span class="badge" :class="user.enabled ? 'badge-success' : 'badge-neutral'">{{
                  user.enabled ? $t('启用') : $t('禁用')
                }}</span>
              </td>
              <td>#{{ user.id }}</td>
              <td>
                <div class="table-actions">
                  <button v-if="auth.can('user:update')" class="button button-small" @click="openEdit(user)">
                    {{ $t('编辑') }}</button
                  ><button v-if="auth.can('user:assign-role')" class="button button-small" @click="openRoles(user)">
                    {{ $t('分配角色') }}</button
                  ><button
                    v-if="auth.can('user:status')"
                    class="button button-small"
                    :disabled="Number(user.id) === Number(auth.user?.id) && user.enabled"
                    :title="Number(user.id) === Number(auth.user?.id) && user.enabled ? $t('不能禁用当前登录用户') : ''"
                    @click="changeStatus(user)"
                  >
                    {{ user.enabled ? $t('禁用') : $t('启用') }}</button
                  ><button
                    v-if="auth.can('user:delete')"
                    class="button button-small button-danger"
                    :disabled="Number(user.id) === Number(auth.user?.id)"
                    @click="remove(user)"
                  >
                    {{ $t('删除') }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
    <AppModal
      v-if="formOpen"
      :title="mode === 'create' ? $t('创建用户') : mode === 'roles' ? $t('分配用户角色') : $t('编辑用户资料')"
      :eyebrow="$t('账号资料')"
      @close="formOpen = false"
      ><form id="user-form" class="form-stack" @submit.prevent="save">
        <template v-if="mode !== 'roles'"
          ><label v-if="mode === 'create'" class="field"
            ><span>{{ $t('用户名') }}</span
            ><input
              v-model.trim="form.username"
              required
              pattern="[A-Za-z0-9_]{3,30}"
              autocomplete="off"
              :placeholder="$t('3-30 位字母、数字或下划线')" /></label
          ><label class="field"
            ><span>{{ $t('真实姓名') }}</span
            ><input v-model.trim="form.realName" required maxlength="50" /></label
          ><label class="field"
            ><span
              >{{ $t('联系电话') }} <small>{{ $t('选填') }}</small></span
            ><input v-model.trim="form.phone" maxlength="20" /></label
          ><label v-if="mode === 'create'" class="field"
            ><span>{{ $t('初始密码') }}</span
            ><input
              v-model="form.password"
              type="password"
              required
              minlength="6"
              maxlength="64"
              autocomplete="new-password"
              :placeholder="$t('6-64 位，须同时包含字母和数字')" /></label
        ></template>
        <div v-if="mode !== 'edit'" class="field">
          <span
            >{{ $t('用户角色') }} <small>{{ $t('至少选择一项') }}</small></span
          >
          <div class="checkbox-grid">
            <label v-for="role in roles" :key="role.id" class="checkbox-option"
              ><input v-model="form.roleIds" type="checkbox" :value="role.id" /><span
                ><strong>{{ message(role.name) }}</strong
                ><small>{{ role.code }}</small></span
              ></label
            >
          </div>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p>
        </div>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="formOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="user-form" :disabled="saving">
          {{ saving ? $t('保存中…') : mode === 'roles' ? $t('保存角色分配') : $t('保存用户') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { computed, onMounted, reactive, ref } from 'vue'
import { del, get, post, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { emptyPage } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
const page = ref({ ...emptyPage })
const filters = reactive({ keyword: '', enabled: '' })
const loading = ref(false)
const error = ref('')
const roles = ref([])
const referenceError = ref('')
const formOpen = ref(false)
const mode = ref('create')
const editing = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive({ username: '', password: '', realName: '', phone: '', roleIds: [] })
const roleMap = computed(() => Object.fromEntries(roles.value.map((role) => [role.code, role.name])))
function roleName(code) {
  return message(roleMap.value[code]) || code
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/users', { page: page.value.page || 1, size: 10, ...filters })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
async function loadRoles() {
  referenceError.value = ''
  try {
    roles.value = await get('/roles')
  } catch (err) {
    referenceError.value = tr('角色选项加载失败：{0}', [err.message])
  }
}
function search() {
  page.value.page = 1
  load()
}
function reset() {
  filters.keyword = ''
  filters.enabled = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
function openCreate() {
  mode.value = 'create'
  editing.value = null
  Object.assign(form, { username: '', password: '', realName: '', phone: '', roleIds: [] })
  formError.value = ''
  formOpen.value = true
  loadRoles()
}
function openEdit(user) {
  mode.value = 'edit'
  editing.value = user
  Object.assign(form, {
    username: user.username,
    password: '',
    realName: user.realName,
    phone: user.phone || '',
    roleIds: [...user.roleIds],
  })
  formError.value = ''
  formOpen.value = true
}
function openRoles(user) {
  mode.value = 'roles'
  editing.value = user
  Object.assign(form, {
    username: user.username,
    password: '',
    realName: user.realName,
    phone: user.phone || '',
    roleIds: [...user.roleIds],
  })
  formError.value = ''
  formOpen.value = true
  loadRoles()
}
async function save() {
  saving.value = true
  formError.value = ''
  try {
    if (mode.value === 'create') {
      if (!form.roleIds.length) throw new Error(tr('请至少选择一个角色'))
      await post('/users', {
        username: form.username,
        password: form.password,
        realName: form.realName,
        phone: form.phone,
        roleIds: form.roleIds,
      })
    } else if (mode.value === 'edit')
      await put(`/users/${editing.value.id}`, { realName: form.realName, phone: form.phone })
    else {
      if (!form.roleIds.length) throw new Error(tr('请至少选择一个角色'))
      await put(`/users/${editing.value.id}/roles`, { roleIds: form.roleIds })
    }
    notify(
      mode.value === 'create' ? tr('用户创建成功') : mode.value === 'edit' ? tr('用户资料已更新') : tr('用户角色已更新'),
    )
    formOpen.value = false
    await load()
    if (Number(editing.value?.id) === Number(auth.user?.id) && mode.value !== 'create') {
      try {
        await auth.refresh()
      } catch {
        /* 401 会统一清理失效会话 */
      }
    }
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function changeStatus(user) {
  const enabled = !user.enabled
  if (!window.confirm(tr('确定{0}用户“{1}”吗？', [enabled ? tr('启用') : tr('禁用'), user.realName]))) return
  try {
    await put(`/users/${user.id}/status`, { enabled })
    notify(tr(enabled ? '用户已启用' : '用户已禁用'))
    await load()
  } catch (err) {
    notify(err.message, 'error')
  }
}
async function remove(user) {
  if (!window.confirm(tr('确定删除用户“{0}”吗？该用户将无法继续登录。', [user.realName]))) return
  try {
    await del(`/users/${user.id}`)
    notify(tr('用户已删除'))
    if (page.value.records.length === 1 && page.value.page > 1) page.value.page--
    await load()
  } catch (err) {
    notify(err.message, 'error')
  }
}
onMounted(() => {
  load()
  if (auth.can('role:read')) loadRoles()
})
</script>
