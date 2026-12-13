<template>
  <div class="page-stack">
    <section class="page-heading"><div><p class="eyebrow">VEHICLE ARCHIVE</p><h1>车辆管理</h1><p>维护车主车辆档案、识别信息及最新里程，并可追溯历史维保履历。</p></div><button v-if="auth.can('vehicle:create')" class="button button-primary" @click="openCreate">登记车辆</button></section>
    <section class="card filter-card"><form class="filter-bar" @submit.prevent="search"><label class="field"><span>车牌号</span><input v-model.trim="filters.plateNumber" placeholder="输入车牌号查询" /></label><div class="filter-actions"><button class="button button-dark" type="submit">查询</button><button class="button" type="button" @click="reset">重置</button></div></form></section>
    <section class="card table-card">
      <div class="table-meta"><strong>车辆档案</strong><span>支持按车辆追溯历次维修工单与费用汇总</span></div>
      <DataState :loading="loading" :error="error" :empty="!page.records.length" empty-text="尚未登记车辆，或当前查询无结果。" @retry="load" />
      <div v-if="!loading && !error && page.records.length" class="table-wrap"><table><thead><tr><th>车牌 / VIN</th><th>品牌车型</th><th>年款</th><th>里程</th><th>车主</th><th>更新时间</th><th>操作</th></tr></thead><tbody><tr v-for="vehicle in page.records" :key="vehicle.id"><td><span class="cell-main">{{ vehicle.plateNumber }}</span><span class="cell-sub mono">{{ vehicle.vin || '未登记 VIN' }}</span></td><td><span class="cell-main">{{ vehicle.brand }}</span><span class="cell-sub">{{ vehicle.model }}</span></td><td>{{ vehicle.modelYear || '—' }}</td><td>{{ Number(vehicle.mileage).toLocaleString('zh-CN') }} km</td><td>{{ vehicle.ownerName ? `${vehicle.ownerName}（#${vehicle.ownerId}）` : `#${vehicle.ownerId}` }}</td><td class="nowrap">{{ dateTime(vehicle.updatedAt) }}</td><td><div class="table-actions"><button class="button button-small" @click="openHistory(vehicle)">维保履历</button><button v-if="auth.can('vehicle:update')" class="button button-small" @click="openEdit(vehicle)">编辑</button><button v-if="auth.can('vehicle:delete')" class="button button-small button-danger" :disabled="deletingId === vehicle.id" @click="remove(vehicle)">{{ deletingId === vehicle.id ? '删除中' : '删除' }}</button></div></td></tr></tbody></table></div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>

    <AppModal v-if="modalOpen" :title="editing ? '编辑车辆档案' : '登记车辆'" eyebrow="VEHICLE FORM" @close="closeModal">
      <form id="vehicle-form" class="form-grid" @submit.prevent="save">
        <label v-if="!auth.hasRole('OWNER')" class="field span-2"><span>所属车主</span><select v-model="form.ownerId" required><option value="" disabled>请选择车主</option><option v-for="owner in owners" :key="owner.id" :value="owner.id">{{ owner.realName }}（{{ owner.username }}，#{{ owner.id }}）</option><option v-if="ownerFallback" :value="form.ownerId">当前车主 #{{ form.ownerId }}</option></select><p v-if="referenceError" class="field-hint text-danger">{{ referenceError }}</p></label>
        <label class="field"><span>车牌号</span><input v-model.trim="form.plateNumber" required maxlength="20" placeholder="如：沪A12345" /></label><label class="field"><span>VIN <small>选填</small></span><input v-model.trim="form.vin" maxlength="30" placeholder="车辆识别代号" /></label>
        <label class="field"><span>品牌</span><input v-model.trim="form.brand" required maxlength="50" /></label><label class="field"><span>车型</span><input v-model.trim="form.model" required maxlength="50" /></label>
        <label class="field"><span>年款 <small>选填</small></span><input v-model="form.modelYear" type="number" min="1900" max="2200" step="1" placeholder="如：2024" /></label><label class="field"><span>当前里程（km）</span><input v-model="form.mileage" type="number" required min="0" step="1" /></label>
        <p v-if="formError" class="form-error span-2">{{ formError }}</p>
      </form>
      <template #footer><button class="button" @click="closeModal">取消</button><button class="button button-primary" type="submit" form="vehicle-form" :disabled="saving">{{ saving ? '保存中…' : '保存车辆' }}</button></template>
    </AppModal>

    <AppModal v-if="historyVehicle" :title="`${historyVehicle.plateNumber} · 维保履历`" eyebrow="VEHICLE HISTORY" wide @close="historyVehicle = null">
      <DataState :loading="historyLoading" :error="historyError" :empty="false" @retry="loadHistory(historyVehicle.id)" />
      <template v-if="!historyLoading && !historyError && historyData">
        <div class="summary-band" style="margin-bottom: 16px;">
          <div><span>所属车主</span><strong>{{ historyData.vehicle?.ownerName || `#${historyData.vehicle?.ownerId}` }}</strong></div>
          <div><span>累计工单</span><strong>{{ historyData.totalOrders }} 单</strong></div>
          <div><span>已交车</span><strong>{{ historyData.completedOrders }} 单</strong></div>
          <div><span>累计结算消费</span><strong>{{ money(historyData.totalSpentCents) }}</strong></div>
        </div>
        <div v-if="!historyData.orders?.length" class="state-panel">该车辆暂无维修工单记录。</div>
        <div v-else class="table-wrap">
          <table>
            <thead><tr><th>工单号</th><th>问题描述</th><th>技师</th><th>状态</th><th>报价 / 实付</th><th>创建时间</th></tr></thead>
            <tbody>
              <tr v-for="order in historyData.orders" :key="order.id">
                <td><RouterLink class="mono" :to="`/work-orders/${order.id}`" @click="historyVehicle = null">{{ order.orderNo }}</RouterLink></td>
                <td class="description-cell">{{ order.problemDescription }}</td>
                <td>{{ order.technicianName || (order.technicianId ? `技师 #${order.technicianId}` : '未指派') }}</td>
                <td><StatusBadge :map="workOrderStatus" :value="order.status" /></td>
                <td class="nowrap">{{ money(order.actualTotalCents || order.quoteTotalCents) }}</td>
                <td class="nowrap">{{ dateTime(order.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
      <template #footer><button class="button" @click="historyVehicle = null">关闭</button></template>
    </AppModal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { del, get, post, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { dateTime, emptyPage, money, workOrderStatus } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'

const page = ref({ ...emptyPage })
const filters = reactive({ plateNumber: '' })
const loading = ref(false)
const error = ref('')
const modalOpen = ref(false)
const editing = ref(null)
const saving = ref(false)
const deletingId = ref(null)
const formError = ref('')
const owners = ref([])
const referenceError = ref('')
const form = reactive({ ownerId: '', plateNumber: '', vin: '', brand: '', model: '', modelYear: '', mileage: 0 })
const historyVehicle = ref(null)
const historyLoading = ref(false)
const historyError = ref('')
const historyData = ref(null)

const ownerFallback = computed(() => form.ownerId && !owners.value.some((item) => item.id === form.ownerId))

async function load() {
  loading.value = true; error.value = ''
  try { page.value = await get('/vehicles', { page: page.value.page || 1, size: 10, plateNumber: filters.plateNumber }) } catch (err) { error.value = err.message } finally { loading.value = false }
}
function search() { page.value.page = 1; load() }
function reset() { filters.plateNumber = ''; search() }
function changePage(value) { page.value.page = value; load() }
async function loadOwners() {
  if (auth.hasRole('OWNER')) return
  referenceError.value = ''
  try { owners.value = (await get('/users', { page: 1, size: 100, enabled: true })).records.filter((user) => user.roleCodes.includes('OWNER')) } catch (err) { referenceError.value = `车主选项加载失败：${err.message}` }
}
function openCreate() {
  editing.value = null
  Object.assign(form, { ownerId: '', plateNumber: '', vin: '', brand: '', model: '', modelYear: '', mileage: 0 })
  formError.value = ''; modalOpen.value = true; loadOwners()
}
function openEdit(vehicle) {
  editing.value = vehicle
  Object.assign(form, { ownerId: vehicle.ownerId, plateNumber: vehicle.plateNumber, vin: vehicle.vin || '', brand: vehicle.brand, model: vehicle.model, modelYear: vehicle.modelYear || '', mileage: vehicle.mileage })
  formError.value = ''; modalOpen.value = true; loadOwners()
}
function closeModal() { if (!saving.value) modalOpen.value = false }
async function save() {
  formError.value = ''
  if (!Number.isInteger(Number(form.mileage)) || Number(form.mileage) < 0) { formError.value = '里程须为不小于 0 的整数'; return }
  saving.value = true
  const payload = { ...form, ownerId: form.ownerId ? Number(form.ownerId) : null, modelYear: form.modelYear ? Number(form.modelYear) : null, mileage: Number(form.mileage) }
  try {
    if (editing.value) await put(`/vehicles/${editing.value.id}`, payload); else await post('/vehicles', payload)
    notify(editing.value ? '车辆档案已更新' : '车辆登记成功')
    modalOpen.value = false; await load()
  } catch (err) { formError.value = err.message } finally { saving.value = false }
}
async function remove(vehicle) {
  if (!window.confirm(`确定删除车辆“${vehicle.plateNumber}”吗？若已有业务关联，后端将拒绝删除。`)) return
  deletingId.value = vehicle.id
  try { await del(`/vehicles/${vehicle.id}`); notify('车辆已删除'); if (page.value.records.length === 1 && page.value.page > 1) page.value.page--; await load() } catch (err) { notify(err.message, 'error') } finally { deletingId.value = null }
}
async function openHistory(vehicle) {
  historyVehicle.value = vehicle
  await loadHistory(vehicle.id)
}
async function loadHistory(id) {
  historyLoading.value = true; historyError.value = ''; historyData.value = null
  try { historyData.value = await get(`/vehicles/${id}/history`) } catch (err) { historyError.value = err.message } finally { historyLoading.value = false }
}
onMounted(load)
</script>
