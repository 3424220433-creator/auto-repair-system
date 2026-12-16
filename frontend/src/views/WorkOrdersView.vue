<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('客户服务') }}</p>
        <h1>{{ $t('维修工单') }}</h1>
        <p>{{ $t('跟踪从接车到交付的每一步。') }}</p>
      </div>
    </section>
    <section class="filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span>{{ $t('工单编号') }}</span
          ><input v-model.trim="filters.keyword" :placeholder="$t('输入工单编号')" /></label
        ><label class="field"
          ><span>{{ $t('工单状态') }}</span
          ><select v-model="filters.status">
            <option value="">{{ $t('全部状态') }}</option>
            <option v-for="(item, key) in workOrderStatus" :key="key" :value="key">{{ message(item[0]) }}</option>
          </select></label
        >
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button
          ><button class="button" type="button" @click="reset">{{ $t('重置') }}</button>
        </div>
      </form>
      <button v-if="auth.can('work-order:create')" class="button button-primary" @click="openCreate">
        {{ $t('现场建单') }}
      </button>
    </section>
    <section class="table-card">
      <p class="table-meta">{{ $t('点击工单编号进入详情与业务操作') }}</p>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有符合条件的维修工单。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table v-row-labels class="records">
          <thead>
            <tr>
              <th>{{ $t('工单编号') }}</th>
              <th>{{ $t('车辆 / 车主') }}</th>
              <th>{{ $t('技师') }}</th>
              <th>{{ $t('问题描述') }}</th>
              <th>{{ $t('报价') }}</th>
              <th>{{ $t('状态') }}</th>
              <th>{{ $t('创建时间') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="order in page.records" :key="order.id">
              <td>
                <RouterLink class="cell-main mono" :to="`/work-orders/${order.id}`">{{ order.orderNo }}</RouterLink
                ><span v-if="order.appointmentId" class="cell-sub">{{ $t('来自预约 #') }}{{ order.appointmentId }}</span>
              </td>
              <td>
                <span class="cell-main">{{
                  order.plateNumber
                    ? `${order.plateNumber} · ${order.vehicleModel || ''}`
                    : $t('车辆 #{0}', [order.vehicleId])
                }}</span
                ><span class="cell-sub">{{ order.ownerName || $t('车主 #{0}', [order.ownerId]) }}</span>
              </td>
              <td>
                {{ order.technicianId ? order.technicianName || $t('技师 #{0}', [order.technicianId]) : $t('待指派') }}
              </td>
              <td class="description-cell">{{ displayCopy(order.problemDescription) }}</td>
              <td class="nowrap">{{ money(order.quoteTotalCents) }}</td>
              <td><StatusBadge :map="workOrderStatus" :value="order.status" /></td>
              <td class="nowrap">{{ dateTime(order.createdAt) }}</td>
              <td>
                <div class="table-actions">
                  <RouterLink class="button button-small" :to="`/work-orders/${order.id}`">{{ $t('详情') }}</RouterLink
                  ><button
                    v-if="order.status === 'PENDING_RECEPTION' && auth.can('work-order:update')"
                    class="button button-small"
                    @click="openEdit(order)"
                  >
                    {{ $t('编辑') }}</button
                  ><button
                    v-if="order.status === 'PENDING_RECEPTION' && !order.appointmentId && auth.can('work-order:delete')"
                    class="button button-small button-danger"
                    @click="remove(order)"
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
      :title="editing ? $t('修改工单问题描述') : $t('现场送修建单')"
      :eyebrow="$t('送修信息')"
      scene="work-order"
      @close="formOpen = false"
      ><form id="order-form" class="form-stack" @submit.prevent="save">
        <template v-if="!editing"
          ><label class="field"
            ><span>{{ $t('送修车辆') }}</span
            ><select v-model="form.vehicleId" required>
              <option value="" disabled>{{ $t('请选择车辆') }}</option>
              <option v-for="vehicle in vehicles" :key="vehicle.id" :value="vehicle.id">
                {{ vehicle.plateNumber }} · {{ vehicle.brand }} {{ vehicle.model
                }}{{ $t('（车主：{0}）', [vehicle.ownerName || `#${vehicle.ownerId}`]) }}
              </option>
            </select></label
          ><label class="field"
            ><span
              >{{ $t('维修技师') }} <small>{{ $t('可稍后指派') }}</small></span
            ><select v-model="form.technicianId">
              <option value="">{{ $t('暂不指派') }}</option>
              <option v-for="user in technicians" :key="user.id" :value="user.id">
                {{ user.realName }} ({{ user.username }}, #{{ user.id }})
              </option>
            </select></label
          >
          <p v-if="referenceError" class="form-error">{{ message(referenceError) }}</p></template
        ><label class="field"
          ><span>{{ $t('问题描述') }}</span
          ><textarea
            v-model.trim="form.problemDescription"
            required
            maxlength="1000"
            :placeholder="$t('记录车主反馈与送修问题')"
          />
        </label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="formOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="order-form" :disabled="saving">
          {{ saving ? $t('提交中…') : editing ? $t('保存修改') : $t('创建工单') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message, displayCopy } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { del, get, post, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { dateTime, emptyPage, money, workOrderStatus } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'
const page = ref({ ...emptyPage })
const filters = reactive({ keyword: '', status: '' })
const loading = ref(false)
const error = ref('')
const formOpen = ref(false)
const editing = ref(null)
const saving = ref(false)
const formError = ref('')
const referenceError = ref('')
const vehicles = ref([])
const technicians = ref([])
const form = reactive({ vehicleId: '', technicianId: '', problemDescription: '' })
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/work-orders', { page: page.value.page || 1, size: 10, ...filters })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
function search() {
  page.value.page = 1
  load()
}
function reset() {
  filters.keyword = ''
  filters.status = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
async function loadReferences() {
  referenceError.value = ''
  try {
    const [vehiclePage, userPage] = await Promise.all([
      get('/vehicles', { page: 1, size: 100 }),
      get('/users', { page: 1, size: 100, enabled: true }),
    ])
    vehicles.value = vehiclePage.records
    technicians.value = userPage.records.filter((user) => user.roleCodes.includes('TECHNICIAN'))
  } catch (err) {
    referenceError.value = tr('车辆或技师选项加载失败：{0}', [err.message])
  }
}
function openCreate() {
  editing.value = null
  Object.assign(form, { vehicleId: '', technicianId: '', problemDescription: '' })
  formError.value = ''
  formOpen.value = true
  loadReferences()
}
function openEdit(order) {
  editing.value = order
  Object.assign(form, {
    vehicleId: order.vehicleId,
    technicianId: order.technicianId || '',
    problemDescription: order.problemDescription,
  })
  formError.value = ''
  formOpen.value = true
}
async function save() {
  saving.value = true
  formError.value = ''
  try {
    if (editing.value) await put(`/work-orders/${editing.value.id}`, { problemDescription: form.problemDescription })
    else
      await post('/work-orders', {
        vehicleId: Number(form.vehicleId),
        technicianId: form.technicianId ? Number(form.technicianId) : null,
        problemDescription: form.problemDescription,
      })
    notify(editing.value ? tr('工单已修改') : tr('维修工单创建成功'))
    formOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function remove(order) {
  if (!window.confirm(tr('确定删除工单 {0} 吗？此操作不可撤销。', [order.orderNo]))) return
  try {
    await del(`/work-orders/${order.id}`)
    notify(tr('工单已删除'))
    if (page.value.records.length === 1 && page.value.page > 1) page.value.page--
    await load()
  } catch (err) {
    notify(err.message, 'error')
  }
}
onMounted(load)
</script>
