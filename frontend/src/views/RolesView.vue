<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('访问控制') }}</p>
        <h1>{{ $t('角色权限') }}</h1>
        <p>{{ $t('配置角色资料及其后端权限点，权限变更会影响对应用户的下一次鉴权。') }}</p>
      </div>
      <button v-if="auth.can('role:create')" class="button button-primary" @click="openCreate">
        {{ $t('创建角色') }}
      </button>
    </section>
    <section class="card table-card">
      <div class="table-meta">
        <strong>{{ $t('角色列表') }}</strong
        ><span>{{ $t('权限列表直接来自 /api/permissions') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!roles.length"
        :empty-text="$t('当前没有角色。')"
        @retry="load"
      />
      <div v-if="!loading && !error && roles.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('角色') }}</th>
              <th>{{ $t('角色代码') }}</th>
              <th>{{ $t('说明') }}</th>
              <th>{{ $t('权限数量') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="role in roles" :key="role.id">
              <td>
                <span class="cell-main">{{ message(role.name) }}</span
                ><span class="cell-sub">{{ $t('角色 #') }}{{ role.id }}</span>
              </td>
              <td class="mono">{{ role.code }}</td>
              <td class="description-cell">{{ message(role.description || '—') }}</td>
              <td>
                <button class="link-button" @click="viewPermissions(role)">
                  {{ role.permissionIds.length }} {{ $t('项权限') }}
                </button>
              </td>
              <td>
                <div class="table-actions">
                  <button v-if="auth.can('role:update')" class="button button-small" @click="openEdit(role)">
                    {{ $t('编辑') }}</button
                  ><button
                    v-if="auth.can('role:assign-permission')"
                    class="button button-small button-primary"
                    @click="openPermissions(role)"
                  >
                    {{ $t('配置权限') }}</button
                  ><button v-if="auth.can('role:delete')" class="button button-small button-danger" @click="remove(role)">
                    {{ $t('删除') }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
    <AppModal
      v-if="formOpen"
      :title="editing ? $t('编辑角色') : $t('创建角色')"
      :eyebrow="$t('角色信息')"
      @close="formOpen = false"
      ><form id="role-form" class="form-stack" @submit.prevent="save">
        <label class="field"
          ><span>{{ $t('角色代码') }}</span
          ><input
            v-model.trim="form.code"
            required
            pattern="[A-Z][A-Z0-9_]{1,29}"
            maxlength="30"
            :placeholder="$t('2-30 位大写字母、数字或下划线')" /></label
        ><label class="field"
          ><span>{{ $t('角色名称') }}</span
          ><input v-model.trim="form.name" required maxlength="50" /></label
        ><label class="field"
          ><span
            >{{ $t('角色说明') }} <small>{{ $t('选填') }}</small></span
          ><textarea v-model.trim="form.description" maxlength="200" />
        </label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="formOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="role-form" :disabled="saving">
          {{ saving ? $t('保存中…') : $t('保存角色') }}
        </button></template
      ></AppModal
    >
    <AppModal
      v-if="permissionRole"
      :title="
        readonlyPermissions
          ? $t('{0} · 权限明细', [message(permissionRole.name)])
          : $t('配置 {0} 的权限', [message(permissionRole.name)])
      "
      :eyebrow="$t('权限矩阵')"
      wide
      @close="permissionRole = null"
      ><form v-if="!readonlyPermissions" id="permission-form" class="form-stack" @submit.prevent="savePermissions">
        <p class="muted">
          {{ $t('共') }} {{ selectedPermissions.length }} {{ $t('项已选。若不勾选任何权限，该角色将没有业务权限。') }}
        </p>
        <div class="permission-groups">
          <section v-for="(items, group) in groupedPermissions" :key="group" class="permission-group">
            <div class="permission-group-title">
              <strong>{{ message(permissionGroups[group] || group) }}</strong
              ><button class="link-button" type="button" @click="toggleGroup(items)">
                {{ items.every((item) => selectedPermissions.includes(item.id)) ? $t('取消全选') : $t('全选本组') }}
              </button>
            </div>
            <div class="checkbox-grid">
              <label v-for="permission in items" :key="permission.id" class="checkbox-option"
                ><input v-model="selectedPermissions" type="checkbox" :value="permission.id" /><span
                  ><strong>{{ message(permission.name) }}</strong
                  ><small
                    >{{ permission.code
                    }}<template v-if="permission.description"> · {{ message(permission.description) }}</template></small
                  ></span
                ></label
              >
            </div>
          </section>
        </div>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <div v-else class="permission-view">
        <span v-for="code in permissionRole.permissionCodes" :key="code" class="badge badge-info">{{
          permissionName(code)
        }}</span>
        <p v-if="!permissionRole.permissionCodes.length" class="muted">{{ $t('该角色未配置任何权限。') }}</p>
      </div>
      <template #footer
        ><button class="button" @click="permissionRole = null">{{ readonlyPermissions ? $t('关闭') : $t('取消') }}</button
        ><button
          v-if="!readonlyPermissions"
          class="button button-primary"
          type="submit"
          form="permission-form"
          :disabled="saving"
        >
          {{ saving ? $t('保存中…') : $t('保存权限配置') }}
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
import AppModal from '../components/AppModal.vue'
import DataState from '../components/DataState.vue'
const roles = ref([])
const permissions = ref([])
const loading = ref(false)
const error = ref('')
const formOpen = ref(false)
const editing = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive({ code: '', name: '', description: '' })
const permissionRole = ref(null)
const selectedPermissions = ref([])
const readonlyPermissions = ref(false)
const permissionGroups = {
  user: '用户管理',
  role: '角色权限',
  vehicle: '车辆管理',
  appointment: '预约管理',
  'work-order': '维修工单',
  'work-order-log': '工单流转记录',
  part: '配件管理',
  requisition: '领料管理',
  quality: '质检管理',
  settlement: '结算管理',
  inventory: '库存流水',
}
const groupedPermissions = computed(() =>
  permissions.value.reduce((groups, permission) => {
    const group = permission.code.split(':')[0]
    ;(groups[group] ||= []).push(permission)
    return groups
  }, {}),
)
function permissionName(code) {
  const item = permissions.value.find((permission) => permission.code === code)
  return item ? `${message(item.name)} (${code})` : code
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    ;[roles.value, permissions.value] = await Promise.all([get('/roles'), get('/permissions')])
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
function openCreate() {
  editing.value = null
  Object.assign(form, { code: '', name: '', description: '' })
  formError.value = ''
  formOpen.value = true
}
function openEdit(role) {
  editing.value = role
  Object.assign(form, { code: role.code, name: role.name, description: role.description || '' })
  formError.value = ''
  formOpen.value = true
}
async function save() {
  saving.value = true
  formError.value = ''
  try {
    if (editing.value) await put(`/roles/${editing.value.id}`, form)
    else await post('/roles', form)
    notify(editing.value ? tr('角色资料已更新') : tr('角色创建成功'))
    formOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
function viewPermissions(role) {
  permissionRole.value = role
  readonlyPermissions.value = true
}
function openPermissions(role) {
  permissionRole.value = role
  selectedPermissions.value = [...role.permissionIds]
  readonlyPermissions.value = false
  formError.value = ''
}
function toggleGroup(items) {
  const ids = items.map((item) => item.id)
  const all = ids.every((id) => selectedPermissions.value.includes(id))
  selectedPermissions.value = all
    ? selectedPermissions.value.filter((id) => !ids.includes(id))
    : [...new Set([...selectedPermissions.value, ...ids])]
}
async function savePermissions() {
  saving.value = true
  formError.value = ''
  try {
    await put(`/roles/${permissionRole.value.id}/permissions`, { permissionIds: selectedPermissions.value })
    notify(tr('角色权限配置已保存'))
    permissionRole.value = null
    await load()
    await auth.refresh()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function remove(role) {
  if (!window.confirm(tr('确定删除角色“{0}”吗？已分配给用户的角色不能删除。', [role.name]))) return
  try {
    await del(`/roles/${role.id}`)
    notify(tr('角色已删除'))
    await load()
  } catch (err) {
    notify(err.message, 'error')
  }
}
onMounted(load)
</script>
