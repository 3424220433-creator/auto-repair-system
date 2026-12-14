<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('费用管理') }}</p>
        <h1>{{ $t('结算管理') }}</h1>
        <p>{{ $t('后端按维修项目与净领料金额生成结算，收款后工单进入待交车。') }}</p>
      </div>
      <button v-if="auth.can('settlement:create')" class="button button-primary" @click="openCreate()">
        {{ $t('生成结算单') }}
      </button>
    </section>
    <section class="card filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span
            >{{ $t('工单 ID') }} <small>{{ $t('选填') }}</small></span
          ><input v-model.trim="filters.orderId" type="number" min="1" :placeholder="$t('按工单查询')" /></label
        ><label class="field"
          ><span>{{ $t('收款状态') }}</span
          ><select v-model="filters.status">
            <option value="">{{ $t('全部状态') }}</option>
            <option value="UNPAID">{{ $t('待收款') }}</option>
            <option value="PAID">{{ $t('已收款') }}</option>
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
        <strong>{{ $t('结算单列表') }}</strong
        ><span>{{ $t('所有金额均由后端按分计算，前端仅转换为元显示') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有结算单。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('结算单号') }}</th>
              <th>{{ $t('工单') }}</th>
              <th>{{ $t('维修项目') }}</th>
              <th>{{ $t('配件费用') }}</th>
              <th>{{ $t('应收合计') }}</th>
              <th>{{ $t('状态 / 支付方式') }}</th>
              <th>{{ $t('收款信息') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in page.records" :key="item.id">
              <td>
                <span class="cell-main mono">{{ item.settlementNo }}</span
                ><span class="cell-sub">{{ $t('生成于') }} {{ dateTime(item.createdAt) }}</span>
              </td>
              <td>
                <RouterLink :to="`/work-orders/${item.orderId}`">{{
                  item.orderNo || $t('工单 #{0}', [item.orderId])
                }}</RouterLink>
              </td>
              <td>{{ money(item.laborAmountCents) }}</td>
              <td>{{ money(item.partsAmountCents) }}</td>
              <td>
                <strong>{{ money(item.totalAmountCents) }}</strong>
              </td>
              <td>
                <StatusBadge :map="settlementStatus" :value="item.status" /><span
                  v-if="item.paymentMethod"
                  class="cell-sub"
                  >{{ message(paymentMethods[item.paymentMethod] || item.paymentMethod) }}</span
                >
              </td>
              <td>
                <template v-if="item.paidAt"
                  ><span class="cell-main nowrap">{{ dateTime(item.paidAt) }}</span
                  ><span class="cell-sub"
                    >{{ $t('结算员：') }}{{ item.cashierName || `#${item.cashierId}` }}</span
                  ></template
                ><span v-else>—</span>
              </td>
              <td>
                <button
                  v-if="item.status === 'UNPAID' && auth.can('settlement:pay')"
                  class="button button-small button-primary"
                  @click="openPay(item)"
                >
                  {{ $t('确认收款') }}</button
                ><span v-else>—</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
    <AppModal v-if="createOpen" :title="$t('生成工单结算单')" :eyebrow="$t('费用核算')" @close="createOpen = false"
      ><form id="settlement-form" class="form-stack" @submit.prevent="create">
        <p class="muted">{{ $t('请选择质检通过且处于待结算状态的工单。费用明细由后端实时计算。') }}</p>
        <label class="field"
          ><span>{{ $t('待结算工单') }}</span
          ><select v-model="form.orderId" required>
            <option value="" disabled>{{ $t('请选择工单') }}</option>
            <option v-for="order in orders" :key="order.id" :value="order.id">
              {{ order.orderNo }} · {{ order.plateNumber || $t('车辆 #{0}', [order.vehicleId]) }} {{ $t('· 报价') }}
              {{ money(order.quoteTotalCents) }}
            </option>
          </select>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p></label
        >
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="createOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="settlement-form" :disabled="saving">
          {{ saving ? $t('生成中…') : $t('生成结算单') }}
        </button></template
      ></AppModal
    >
    <AppModal v-if="paying" :title="$t('确认结算收款')" :eyebrow="$t('款项登记')" @close="paying = null"
      ><form id="payment-form" class="form-stack" @submit.prevent="pay">
        <div class="summary-band">
          <div>
            <span>{{ $t('结算单') }}</span
            ><strong class="mono">{{ paying.settlementNo }}</strong>
          </div>
          <div>
            <span>{{ $t('本次收款') }}</span
            ><strong>{{ money(paying.totalAmountCents) }}</strong>
          </div>
        </div>
        <label class="field"
          ><span>{{ $t('支付方式') }}</span
          ><select v-model="paymentMethod" required>
            <option v-for="(label, value) in paymentMethods" :key="value" :value="value">{{ message(label) }}</option>
          </select></label
        >
        <p class="field-hint">{{ $t('确认后，后端将登记收款并把工单推进至待交车状态。') }}</p>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="paying = null">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="payment-form" :disabled="saving">
          {{ saving ? $t('收款中…') : $t('确认已收款') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { get, post } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { dateTime, emptyPage, money, paymentMethods, settlementStatus } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'
const route = useRoute()
const page = ref({ ...emptyPage })
const filters = reactive({ orderId: route.query.orderId || '', status: '' })
const loading = ref(false)
const error = ref('')
const createOpen = ref(false)
const saving = ref(false)
const formError = ref('')
const referenceError = ref('')
const orders = ref([])
const form = reactive({ orderId: '' })
const paying = ref(null)
const paymentMethod = ref('CASH')
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/settlements', { page: page.value.page || 1, size: 10, ...filters })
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
  filters.orderId = ''
  filters.status = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
async function openCreate(orderId) {
  form.orderId = orderId || ''
  formError.value = ''
  referenceError.value = ''
  createOpen.value = true
  try {
    orders.value = (await get('/work-orders', { page: 1, size: 100, status: 'SETTLEMENT_PENDING' })).records
    if (orderId && !orders.value.some((order) => Number(order.id) === Number(orderId))) {
      const order = await get(`/work-orders/${orderId}`)
      if (order.status === 'SETTLEMENT_PENDING') orders.value.push(order)
    }
  } catch (err) {
    referenceError.value = tr('待结算工单加载失败：{0}', [err.message])
  }
}
async function create() {
  saving.value = true
  formError.value = ''
  try {
    const result = await post('/settlements', { orderId: Number(form.orderId) })
    notify(tr('结算单 {0} 已生成，合计 {1}', [result.settlementNo, money(result.totalAmountCents)]))
    createOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
function openPay(item) {
  paying.value = item
  paymentMethod.value = 'CASH'
  formError.value = ''
}
async function pay() {
  saving.value = true
  formError.value = ''
  try {
    await post(`/settlements/${paying.value.id}/pay`, { paymentMethod: paymentMethod.value })
    notify(tr('收款登记成功，工单已进入待交车'))
    paying.value = null
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
onMounted(async () => {
  await load()
  if (route.query.create === '1' && auth.can('settlement:create')) openCreate(route.query.orderId || '')
})
</script>
