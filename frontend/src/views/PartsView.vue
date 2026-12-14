<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('配件目录') }}</p>
        <h1>{{ $t('配件管理') }}</h1>
        <p>{{ $t('维护配件售价、库存预警值与入库记录，金额以人民币元显示。') }}</p>
      </div>
      <button v-if="auth.can('part:create')" class="button button-primary" @click="openCreate">
        {{ $t('新增配件') }}
      </button>
    </section>
    <section class="card filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span>{{ $t('配件编号或名称') }}</span
          ><input v-model.trim="filters.keyword" :placeholder="$t('输入关键字')" /></label
        ><label class="field"
          ><span>{{ $t('启用状态') }}</span
          ><select v-model="filters.enabled">
            <option value="">{{ $t('全部') }}</option>
            <option value="true">{{ $t('启用') }}</option>
            <option value="false">{{ $t('停用') }}</option>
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
        <strong>{{ $t('配件档案') }}</strong
        ><span>{{ $t('低于或等于预警值的库存将突出显示') }}</span>
      </div>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有配件档案。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{{ $t('配件编号 / 名称') }}</th>
              <th>{{ $t('规格') }}</th>
              <th>{{ $t('销售单价') }}</th>
              <th>{{ $t('库存') }}</th>
              <th>{{ $t('预警值') }}</th>
              <th>{{ $t('状态') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="part in page.records" :key="part.id">
              <td>
                <span class="cell-main">{{ part.name }}</span
                ><span class="cell-sub mono">{{ part.partNo }}</span>
              </td>
              <td>
                {{ part.specification || '—' }}<span class="cell-sub">{{ $t('计量单位：') }}{{ part.unit }}</span>
              </td>
              <td class="nowrap">{{ money(part.salePriceCents) }}</td>
              <td>
                <span class="cell-main" :class="part.stockQuantity <= part.minStock ? 'text-danger' : ''"
                  >{{ part.stockQuantity }} {{ part.unit }}</span
                >
              </td>
              <td>{{ part.minStock }} {{ part.unit }}</td>
              <td>
                <span class="badge" :class="part.enabled ? 'badge-success' : 'badge-neutral'">{{
                  part.enabled ? $t('启用') : $t('停用')
                }}</span>
              </td>
              <td>
                <div class="table-actions">
                  <button v-if="auth.can('part:update')" class="button button-small" @click="openEdit(part)">
                    {{ $t('编辑') }}</button
                  ><button
                    v-if="auth.can('part:stock-in') && part.enabled"
                    class="button button-small button-primary"
                    @click="openStock(part)"
                  >
                    {{ $t('入库') }}</button
                  ><button v-if="auth.can('part:delete')" class="button button-small button-danger" @click="remove(part)">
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
      :title="editing ? $t('编辑配件') : $t('新增配件')"
      :eyebrow="$t('配件信息')"
      @close="formOpen = false"
      ><form id="part-form" class="form-grid" @submit.prevent="save">
        <label class="field"
          ><span>{{ $t('配件编号') }}</span
          ><input v-model.trim="form.partNo" required maxlength="50" /></label
        ><label class="field"
          ><span>{{ $t('配件名称') }}</span
          ><input v-model.trim="form.name" required maxlength="100" /></label
        ><label class="field span-2"
          ><span
            >{{ $t('规格') }} <small>{{ $t('选填') }}</small></span
          ><input v-model.trim="form.specification" maxlength="200" /></label
        ><label class="field"
          ><span>{{ $t('计量单位') }}</span
          ><input v-model.trim="form.unit" required maxlength="20" :placeholder="$t('如：个、套、升')" /></label
        ><label class="field"
          ><span>{{ $t('销售单价（元）') }}</span
          ><input v-model.trim="form.salePrice" required inputmode="decimal" placeholder="0.00" /></label
        ><label class="field"
          ><span>{{ $t('库存预警值') }}</span
          ><input v-model="form.minStock" type="number" required min="0" max="1000000" step="1" /></label
        ><label class="field checkbox-field"
          ><span>{{ $t('启用状态') }}</span
          ><label class="checkbox-label"
            ><input v-model="form.enabled" type="checkbox" />{{ $t('允许领料与入库') }}</label
          ></label
        >
        <p v-if="formError" class="form-error span-2">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="formOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="part-form" :disabled="saving">
          {{ saving ? $t('保存中…') : $t('保存配件') }}
        </button></template
      ></AppModal
    >
    <AppModal v-if="stockPart" :title="$t('配件入库')" :eyebrow="$t('库存补充')" @close="stockPart = null"
      ><form id="stock-form" class="form-stack" @submit.prevent="stockIn">
        <div class="description-box">
          <strong>{{ stockPart.name }} ({{ stockPart.partNo }})</strong>
          <p>{{ $t('当前库存：') }}{{ stockPart.stockQuantity }} {{ stockPart.unit }}</p>
        </div>
        <label class="field"
          ><span>{{ $t('入库数量（') }}{{ stockPart.unit }})</span
          ><input v-model="stockForm.quantity" type="number" required min="1" max="1000000" step="1" /></label
        ><label class="field"
          ><span
            >{{ $t('入库备注') }} <small>{{ $t('选填') }}</small></span
          ><textarea v-model.trim="stockForm.remark" maxlength="500" :placeholder="$t('供应商、采购单号或其他说明')" />
        </label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="stockPart = null">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="stock-form" :disabled="saving">
          {{ saving ? $t('入库中…') : $t('确认入库') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { del, get, post, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { centsToYuan, emptyPage, money, yuanToCents } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
const page = ref({ ...emptyPage })
const filters = reactive({ keyword: '', enabled: '' })
const loading = ref(false)
const error = ref('')
const formOpen = ref(false)
const editing = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive({ partNo: '', name: '', specification: '', unit: '', salePrice: '', minStock: 0, enabled: true })
const stockPart = ref(null)
const stockForm = reactive({ quantity: 1, remark: '' })
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/parts', { page: page.value.page || 1, size: 10, ...filters })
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
  filters.enabled = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
function openCreate() {
  editing.value = null
  Object.assign(form, { partNo: '', name: '', specification: '', unit: '', salePrice: '', minStock: 0, enabled: true })
  formError.value = ''
  formOpen.value = true
}
function openEdit(part) {
  editing.value = part
  Object.assign(form, {
    partNo: part.partNo,
    name: part.name,
    specification: part.specification || '',
    unit: part.unit,
    salePrice: centsToYuan(part.salePriceCents),
    minStock: part.minStock,
    enabled: part.enabled,
  })
  formError.value = ''
  formOpen.value = true
}
async function save() {
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      partNo: form.partNo,
      name: form.name,
      specification: form.specification,
      unit: form.unit,
      salePriceCents: yuanToCents(form.salePrice, tr('销售单价')),
      minStock: Number(form.minStock),
      enabled: form.enabled,
    }
    if (editing.value) await put(`/parts/${editing.value.id}`, payload)
    else await post('/parts', payload)
    notify(editing.value ? tr('配件档案已更新') : tr('配件创建成功'))
    formOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
function openStock(part) {
  stockPart.value = part
  Object.assign(stockForm, { quantity: 1, remark: '' })
  formError.value = ''
}
async function stockIn() {
  saving.value = true
  formError.value = ''
  try {
    await post(`/parts/${stockPart.value.id}/stock-in`, {
      quantity: Number(stockForm.quantity),
      remark: stockForm.remark,
    })
    notify(tr('配件入库成功，库存流水已由后端记录'))
    stockPart.value = null
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function remove(part) {
  if (!window.confirm(tr('确定删除配件“{0}”吗？已有业务关联时后端将拒绝删除。', [part.name]))) return
  try {
    await del(`/parts/${part.id}`)
    notify(tr('配件已删除'))
    if (page.value.records.length === 1 && page.value.page > 1) page.value.page--
    await load()
  } catch (err) {
    notify(err.message, 'error')
  }
}
onMounted(load)
</script>
