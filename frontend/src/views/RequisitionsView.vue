<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('维修协同') }}</p>
        <h1>{{ $t('领料管理') }}</h1>
        <p>{{ $t('跟踪每张工单的配件申请、发料与退料。') }}</p>
      </div>
    </section>
    <section class="filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span
            >{{ $t('工单 ID') }} <small>{{ $t('选填') }}</small></span
          ><input v-model.trim="filters.orderId" type="number" min="1" :placeholder="$t('按工单查询')" /></label
        ><label class="field"
          ><span>{{ $t('领料状态') }}</span
          ><select v-model="filters.status">
            <option value="">{{ $t('全部状态') }}</option>
            <option v-for="(item, key) in requisitionStatus" :key="key" :value="key">{{ message(item[0]) }}</option>
          </select></label
        >
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button
          ><button class="button" type="button" @click="reset">{{ $t('重置') }}</button>
        </div>
      </form>
      <button v-if="auth.can('requisition:create')" class="button button-primary" @click="openCreate()">
        {{ $t('申请领料') }}
      </button>
    </section>
    <section class="table-card">
      <p class="table-meta">{{ $t('退料数量不能超过已发料减去已退料的数量') }}</p>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有领料单。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table v-row-labels class="records">
          <thead>
            <tr>
              <th>{{ $t('领料单号') }}</th>
              <th>{{ $t('工单 / 申请人') }}</th>
              <th>{{ $t('配件明细') }}</th>
              <th>{{ $t('状态') }}</th>
              <th>{{ $t('申请时间') }}</th>
              <th>{{ $t('发料信息') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in page.records" :key="item.id">
              <td>
                <span class="cell-main mono">{{ item.requisitionNo }}</span
                ><span class="cell-sub">{{ displayCopy(item.remark) || $t('无备注') }}</span>
              </td>
              <td>
                <RouterLink :to="`/work-orders/${item.orderId}`">{{
                  item.orderNo || $t('工单 #{0}', [item.orderId])
                }}</RouterLink
                ><span class="cell-sub">{{ $t('申请人：') }}{{ item.applicantName || `#${item.applicantId}` }}</span>
              </td>
              <td class="description-cell">
                <div v-for="line in item.items" :key="line.id" class="requisition-line">
                  <span>{{
                    line.partName ? `${line.partName}${line.partNo ? $t('（{0}）', [line.partNo]) : ''}` : partName(line.partId)
                  }}</span
                  ><small
                    >{{ $t('申请') }} {{ line.requestedQuantity }} {{ $t('/ 已发') }} {{ line.issuedQuantity }}
                    {{ $t('/ 已退') }} {{ line.returnedQuantity }}</small
                  >
                </div>
              </td>
              <td><StatusBadge :map="requisitionStatus" :value="item.status" /></td>
              <td class="nowrap">{{ dateTime(item.createdAt) }}</td>
              <td>
                <template v-if="item.issuedAt"
                  ><span class="cell-main nowrap">{{ dateTime(item.issuedAt) }}</span
                  ><span class="cell-sub"
                    >{{ $t('发料人：') }}{{ item.issuedByName || `#${item.issuedBy}` }}</span
                  ></template
                ><span v-else>—</span>
              </td>
              <td>
                <div class="table-actions">
                  <button
                    v-if="
                      item.status === 'PENDING' &&
                      Number(item.applicantId) === Number(auth.user?.id) &&
                      auth.can('requisition:cancel')
                    "
                    class="button button-small"
                    :disabled="busyId === item.id"
                    @click="cancel(item)"
                  >
                    {{ $t('取消') }}</button
                  ><button
                    v-if="item.status === 'PENDING' && auth.can('requisition:issue')"
                    class="button button-small button-primary"
                    :disabled="busyId === item.id"
                    @click="issue(item)"
                  >
                    {{ $t('发料') }}</button
                  ><button
                    v-if="item.status === 'ISSUED' && hasReturnable(item) && auth.can('requisition:return')"
                    class="button button-small"
                    @click="openReturn(item)"
                  >
                    {{ $t('退料') }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
    <AppModal v-if="createOpen" :title="$t('申请维修领料')" :eyebrow="$t('维修用料')" scene="requisition" wide @close="createOpen = false"
      ><form id="requisition-form" class="form-stack" @submit.prevent="create">
        <label class="field"
          ><span>{{ $t('维修工单') }}</span
          ><select v-model="createForm.orderId" required>
            <option value="" disabled>{{ $t('仅可选择本人负责且维修中的工单') }}</option>
            <option v-for="order in orders" :key="order.id" :value="order.id">
              {{ order.orderNo }} · {{ order.plateNumber || $t('车辆 #{0}', [order.vehicleId]) }}
            </option>
          </select>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p></label
        ><label class="field"
          ><span
            >{{ $t('申请备注') }} <small>{{ $t('选填') }}</small></span
          ><textarea v-model.trim="createForm.remark" maxlength="500" />
        </label>
        <div>
          <div class="section-heading">
            <div>
              <h3>{{ $t('配件明细') }}</h3>
              <p class="muted">{{ $t('申请数量将在发料时校验实际库存。') }}</p>
            </div>
            <button class="button button-small" type="button" @click="addLine">{{ $t('添加配件') }}</button>
          </div>
          <div class="line-items">
            <div v-for="(line, index) in createForm.items" :key="index" class="material-line">
              <select v-model="line.partId" required :aria-label="$t('选择配件')">
                <option value="" disabled>{{ $t('选择配件') }}</option>
                <option v-for="part in enabledParts" :key="part.id" :value="part.id">
                  {{ part.name }} · {{ part.partNo }} {{ $t('· 库存') }} {{ part.stockQuantity }} {{ part.unit }}
                </option></select
              ><input
                v-model="line.quantity"
                type="number"
                min="1"
                max="1000000"
                step="1"
                required
                :aria-label="$t('申请数量')"
              /><button
                class="icon-button"
                type="button"
                :aria-label="$t('删除此配件')"
                :disabled="createForm.items.length === 1"
                @click="createForm.items.splice(index, 1)"
              >
                ×
              </button>
            </div>
          </div>
        </div>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="createOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="requisition-form" :disabled="saving">
          {{ saving ? $t('提交中…') : $t('提交领料申请') }}
        </button></template
      ></AppModal
    >
    <AppModal v-if="returning" :title="$t('配件退料')" :eyebrow="$t('库存退回')" scene="return-parts" wide @close="returning = null"
      ><form id="return-form" class="form-stack" @submit.prevent="returnParts">
        <p class="muted">{{ $t('勾选本次需要退回的明细，并填写实际退料数量。') }}</p>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>{{ $t('选择') }}</th>
                <th>{{ $t('配件') }}</th>
                <th>{{ $t('已发 / 已退') }}</th>
                <th>{{ $t('本次可退') }}</th>
                <th>{{ $t('本次退料') }}</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="line in returnForm.items" :key="line.requisitionItemId">
                <td>
                  <input v-model="line.selected" type="checkbox" :aria-label="$t('选择{0}', [partName(line.partId)])" />
                </td>
                <td>{{ partName(line.partId) }}</td>
                <td>{{ line.issuedQuantity }} / {{ line.returnedQuantity }}</td>
                <td>{{ line.returnable }}</td>
                <td>
                  <input
                    v-model="line.quantity"
                    type="number"
                    min="1"
                    :max="line.returnable"
                    step="1"
                    :disabled="!line.selected"
                    required
                    :aria-label="$t('本次退料数量')"
                  />
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="returning = null">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="return-form" :disabled="saving">
          {{ saving ? $t('退料中…') : $t('确认退料入库') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message, displayCopy } from '../i18n.js'

import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get, post } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { dateTime, emptyPage, requisitionStatus } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'
const route = useRoute()
const page = ref({ ...emptyPage })
const filters = reactive({ orderId: route.query.orderId || '', status: '' })
const loading = ref(false)
const error = ref('')
const busyId = ref(null)
const parts = ref([])
const orders = ref([])
const referenceError = ref('')
const createOpen = ref(false)
const saving = ref(false)
const formError = ref('')
const createForm = reactive({ orderId: '', remark: '', items: [{ partId: '', quantity: 1 }] })
const returning = ref(null)
const returnForm = reactive({ items: [] })
const enabledParts = computed(() => parts.value.filter((part) => part.enabled))
const partMap = computed(() => Object.fromEntries(parts.value.map((part) => [part.id, `${part.name} (${part.partNo})`])))
function partName(id) {
  return partMap.value[id] || tr('配件 #{0}', [id])
}
function hasReturnable(item) {
  return item.items.some((line) => line.issuedQuantity > line.returnedQuantity)
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/requisitions', { page: page.value.page || 1, size: 10, ...filters })
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
async function loadParts() {
  try {
    parts.value = (await get('/parts', { page: 1, size: 100 })).records
  } catch (err) {
    referenceError.value = tr('配件选项加载失败：{0}', [err.message])
  }
}
function search() {
  page.value.page = 1
  load()
}
function reset() {
  filters.orderId = ''
  filters.status = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
async function openCreate(orderId) {
  Object.assign(createForm, { orderId: orderId || '', remark: '', items: [{ partId: '', quantity: 1 }] })
  formError.value = ''
  referenceError.value = ''
  createOpen.value = true
  try {
    const [orderPage] = await Promise.all([get('/work-orders', { page: 1, size: 100, status: 'REPAIRING' }), loadParts()])
    orders.value = orderPage.records.filter((order) => Number(order.technicianId) === Number(auth.user?.id))
    if (orderId && !orders.value.some((order) => Number(order.id) === Number(orderId))) {
      const order = await get(`/work-orders/${orderId}`)
      if (order.status === 'REPAIRING' && Number(order.technicianId) === Number(auth.user?.id)) orders.value.push(order)
    }
  } catch (err) {
    referenceError.value = tr('工单或配件选项加载失败：{0}', [err.message])
  }
}
function addLine() {
  if (createForm.items.length < 100) createForm.items.push({ partId: '', quantity: 1 })
}
async function create() {
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      orderId: Number(createForm.orderId),
      remark: createForm.remark,
      items: createForm.items.map((line) => ({ partId: Number(line.partId), quantity: Number(line.quantity) })),
    }
    await post('/requisitions', payload)
    notify(tr('领料申请已提交，等待发料'))
    createOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function cancel(item) {
  if (!window.confirm(tr('确定取消领料单 {0} 吗？', [item.requisitionNo]))) return
  busyId.value = item.id
  try {
    await post(`/requisitions/${item.id}/cancel`)
    notify(tr('领料单已取消'))
    await load()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busyId.value = null
  }
}
async function issue(item) {
  if (!window.confirm(tr('确认对 {0} 发料吗？系统将按申请数量扣减库存。', [item.requisitionNo]))) return
  busyId.value = item.id
  try {
    await post(`/requisitions/${item.id}/issue`)
    notify(tr('发料完成，库存及流水已更新'))
    await load()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busyId.value = null
  }
}
function openReturn(item) {
  returning.value = item
  returnForm.items = item.items
    .filter((line) => line.issuedQuantity > line.returnedQuantity)
    .map((line) => ({
      ...line,
      requisitionItemId: line.id,
      returnable: line.issuedQuantity - line.returnedQuantity,
      quantity: 1,
      selected: false,
    }))
  formError.value = ''
}
async function returnParts() {
  const selected = returnForm.items.filter((line) => line.selected)
  if (!selected.length) {
    formError.value = '请至少选择一条退料明细'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    await post(`/requisitions/${returning.value.id}/return`, {
      items: selected.map((line) => ({ requisitionItemId: line.requisitionItemId, quantity: Number(line.quantity) })),
    })
    notify(tr('退料入库完成，库存及流水已更新'))
    returning.value = null
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
onMounted(async () => {
  await load()
  if (auth.can('part:read')) loadParts()
  if (route.query.create === '1' && auth.can('requisition:create')) openCreate(route.query.orderId || '')
})
</script>
