<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('库存台账') }}</p>
        <h1>{{ $t('库存流水') }}</h1>
        <p>{{ $t('查询入库、发料与退料产生的真实库存变动记录。') }}</p>
      </div>
    </section>
    <section class="card filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span>{{ $t('配件') }}</span
          ><select v-model="filters.partId">
            <option value="">{{ $t('全部配件') }}</option>
            <option v-for="part in parts" :key="part.id" :value="part.id">{{ part.name }} ({{ part.partNo }})</option>
          </select>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p></label
        >
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button
          ><button class="button" type="button" @click="reset">{{ $t('重置') }}</button>
        </div>
      </form>
    </section>
    <section class="card table-card">
      <div class="table-meta">
        <strong>{{ $t('出入库明细') }}</strong
        ><span>{{ $t('数量为后端记录的变动值，发料出库显示为负数') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有库存流水。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('流水编号') }}</th>
              <th>{{ $t('配件') }}</th>
              <th>{{ $t('业务类型') }}</th>
              <th>{{ $t('变动数量') }}</th>
              <th>{{ $t('变动前') }}</th>
              <th>{{ $t('变动后') }}</th>
              <th>{{ $t('操作人') }}</th>
              <th>{{ $t('时间 / 备注') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in page.records" :key="item.id">
              <td class="mono">{{ item.transactionNo }}</td>
              <td>
                <span class="cell-main">{{ item.partName || partName(item.partId) }}</span
                ><span class="cell-sub"
                  >{{ item.partNo || $t('配件 #{0}', [item.partId])
                  }}<template v-if="item.requisitionItemId">
                    {{ $t('· 领料明细 #') }}{{ item.requisitionItemId }}</template
                  ></span
                >
              </td>
              <td><StatusBadge :map="inventoryType" :value="item.transactionType" /></td>
              <td>
                <strong :class="item.changeQuantity > 0 ? 'text-success' : 'text-danger'"
                  >{{ item.changeQuantity > 0 ? '+' : '' }}{{ item.changeQuantity }}</strong
                >
              </td>
              <td>{{ item.beforeQuantity }}</td>
              <td>{{ item.afterQuantity }}</td>
              <td>{{ item.operatorName || `#${item.operatorId}` }}</td>
              <td>
                <span class="cell-main nowrap">{{ dateTime(item.createdAt, true) }}</span
                ><span class="cell-sub">{{ item.remark || $t('无备注') }}</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
  </div>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { computed, onMounted, reactive, ref } from 'vue'
import { get } from '../api/client.js'
import { dateTime, emptyPage, inventoryType } from '../utils/format.js'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'
const page = ref({ ...emptyPage })
const filters = reactive({ partId: '' })
const loading = ref(false)
const error = ref('')
const parts = ref([])
const referenceError = ref('')
const partMap = computed(() => Object.fromEntries(parts.value.map((part) => [part.id, `${part.name} (${part.partNo})`])))
function partName(id) {
  return partMap.value[id] || tr('配件 #{0}', [id])
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/inventory-transactions', { page: page.value.page || 1, size: 10, partId: filters.partId })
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
  filters.partId = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
onMounted(() => {
  load()
  loadParts()
})
</script>
