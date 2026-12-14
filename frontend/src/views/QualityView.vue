<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('维修验收') }}</p>
        <h1>{{ $t('质检管理') }}</h1>
        <p>{{ $t('对维修完成的工单执行质检，通过后进入结算，驳回则返回维修。') }}</p>
      </div>
      <button v-if="auth.can('quality:create')" class="button button-primary" @click="openCreate()">
        {{ $t('执行质检') }}
      </button>
    </section>
    <section class="card filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span
            >{{ $t('工单 ID') }} <small>{{ $t('选填') }}</small></span
          ><input v-model.trim="filters.orderId" type="number" min="1" :placeholder="$t('按工单查询')"
        /></label>
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button
          ><button class="button" type="button" @click="reset">{{ $t('重置') }}</button>
        </div>
      </form>
    </section>
    <section class="card table-card">
      <div class="table-meta">
        <strong>{{ $t('质检记录') }}</strong
        ><span>{{ $t('每次质检均保留独立结果与说明') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有质检记录。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('记录 ID') }}</th>
              <th>{{ $t('维修工单') }}</th>
              <th>{{ $t('质检员') }}</th>
              <th>{{ $t('结果') }}</th>
              <th>{{ $t('质检说明') }}</th>
              <th>{{ $t('质检时间') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in page.records" :key="item.id">
              <td>#{{ item.id }}</td>
              <td>
                <RouterLink :to="`/work-orders/${item.orderId}`">{{
                  item.orderNo || $t('工单 #{0}', [item.orderId])
                }}</RouterLink>
              </td>
              <td>{{ item.inspectorName || `#${item.inspectorId}` }}</td>
              <td><StatusBadge :map="qualityResult" :value="item.result" /></td>
              <td class="description-cell">{{ item.remark }}</td>
              <td class="nowrap">{{ dateTime(item.createdAt, true) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
    <AppModal v-if="createOpen" :title="$t('执行维修质检')" :eyebrow="$t('检查记录')" @close="createOpen = false"
      ><form id="quality-form" class="form-stack" @submit.prevent="create">
        <label class="field"
          ><span>{{ $t('待质检工单') }}</span
          ><select v-model="form.orderId" required>
            <option value="" disabled>{{ $t('请选择待质检工单') }}</option>
            <option v-for="order in orders" :key="order.id" :value="order.id">
              {{ order.orderNo }} · {{ order.plateNumber || $t('车辆 #{0}', [order.vehicleId]) }}
            </option>
          </select>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p></label
        ><label class="field"
          ><span>{{ $t('质检结果') }}</span
          ><select v-model="form.result" required>
            <option value="PASSED">{{ $t('通过：进入待结算') }}</option>
            <option value="FAILED">{{ $t('驳回：返回维修中') }}</option>
          </select></label
        ><label class="field"
          ><span>{{ $t('质检说明') }}</span
          ><textarea
            v-model.trim="form.remark"
            required
            maxlength="1000"
            :placeholder="$t('记录检查项目、结论或需要返修的问题')"
          />
        </label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="createOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="quality-form" :disabled="saving">
          {{ saving ? $t('提交中…') : $t('提交质检结果') }}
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
import { dateTime, emptyPage, qualityResult } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'
const route = useRoute()
const page = ref({ ...emptyPage })
const filters = reactive({ orderId: route.query.orderId || '' })
const loading = ref(false)
const error = ref('')
const createOpen = ref(false)
const saving = ref(false)
const formError = ref('')
const referenceError = ref('')
const orders = ref([])
const form = reactive({ orderId: '', result: 'PASSED', remark: '' })
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/quality-inspections', { page: page.value.page || 1, size: 10, orderId: filters.orderId })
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
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
async function openCreate(orderId) {
  Object.assign(form, { orderId: orderId || '', result: 'PASSED', remark: '' })
  formError.value = ''
  referenceError.value = ''
  createOpen.value = true
  try {
    orders.value = (await get('/work-orders', { page: 1, size: 100, status: 'QUALITY_PENDING' })).records
    if (orderId && !orders.value.some((order) => Number(order.id) === Number(orderId))) {
      const order = await get(`/work-orders/${orderId}`)
      if (order.status === 'QUALITY_PENDING') orders.value.push(order)
    }
  } catch (err) {
    referenceError.value = tr('待质检工单加载失败：{0}', [err.message])
  }
}
async function create() {
  saving.value = true
  formError.value = ''
  const submittedResult = form.result
  try {
    await post('/quality-inspections', { orderId: Number(form.orderId), result: submittedResult, remark: form.remark })
    notify(submittedResult === 'PASSED' ? tr('质检已通过，工单进入待结算') : tr('质检已驳回，工单返回维修中'))
    createOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
onMounted(async () => {
  await load()
  if (route.query.create === '1' && auth.can('quality:create')) openCreate(route.query.orderId || '')
})
</script>
