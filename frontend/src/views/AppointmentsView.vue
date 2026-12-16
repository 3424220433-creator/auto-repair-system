<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <p class="eyebrow">{{ $t('客户服务') }}</p>
        <h1>{{ $t('预约管理') }}</h1>
        <p>{{ $t('安排到店时间，跟踪预约进度。') }}</p>
      </div>
    </section>
    <section class="filter-card">
      <form class="filter-bar" @submit.prevent="search">
        <label class="field"
          ><span>{{ $t('预约状态') }}</span
          ><select v-model="filters.status">
            <option value="">{{ $t('全部状态') }}</option>
            <option v-for="(item, key) in appointmentStatus" :key="key" :value="key">{{ message(item[0]) }}</option>
          </select></label
        >
        <div class="filter-actions">
          <button class="button button-dark">{{ $t('查询') }}</button><button
            class="button"
            type="button"
            @click="reset"
          >
            {{ $t('重置') }}
          </button>
        </div>
      </form>
      <button
        v-if="auth.can('appointment:create') && auth.hasRole('OWNER')"
        class="button button-primary"
        @click="openCreate"
      >
        {{ $t('新建预约') }}
      </button>
    </section>
    <section class="table-card">
      <p class="table-meta">{{ $t('仅待受理预约可修改或删除') }}</p>
      <DataState
        :loading="loading"
        :error="error"
        :empty="!page.records.length"
        :empty-text="$t('当前没有预约记录。')"
        @retry="load"
      />
      <div v-if="!loading && !error && page.records.length" class="table-wrap">
        <table v-row-labels class="records">
          <thead>
            <tr>
              <th>{{ $t('预约编号') }}</th>
              <th>{{ $t('车辆') }}</th>
              <th>{{ $t('期望到店时间') }}</th>
              <th>{{ $t('问题描述') }}</th>
              <th>{{ $t('状态') }}</th>
              <th>{{ $t('操作') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in page.records" :key="item.id">
              <td>
                <span class="cell-main mono">{{ item.appointmentNo }}</span><span class="cell-sub"
                  >{{ $t('创建于') }} {{ dateTime(item.createdAt) }}</span
                >
              </td>
              <td>
                <span class="cell-main">{{
                  item.plateNumber
                    ? `${item.plateNumber} · ${item.vehicleModel || ''}`
                    : $t('车辆 #{0}', [item.vehicleId])
                }}</span><span class="cell-sub">{{ item.ownerName || $t('车主 #{0}', [item.ownerId]) }}</span>
              </td>
              <td class="nowrap">{{ dateTime(item.expectedTime) }}</td>
              <td class="description-cell">
                {{ displayCopy(item.problemDescription)
                }}<span v-if="item.rejectReason" class="cell-sub text-danger"
                  >{{ $t('驳回原因：') }}{{ displayCopy(item.rejectReason) }}</span
                >
              </td>
              <td><StatusBadge :map="appointmentStatus" :value="item.status" /></td>
              <td>
                <div class="table-actions">
                  <button
                    v-if="canOwnerEdit(item) && auth.can('appointment:update')"
                    class="button button-small"
                    @click="openEdit(item)"
                  >
                    {{ $t('编辑') }}
                  </button>
                  <button
                    v-if="
                      isOwner(item) && ['PENDING', 'ACCEPTED'].includes(item.status) && auth.can('appointment:update')
                    "
                    class="button button-small"
                    :disabled="busyId === item.id"
                    @click="cancel(item)"
                  >
                    {{ $t('取消预约') }}
                  </button>
                  <button
                    v-if="item.status === 'PENDING' && auth.can('appointment:accept')"
                    class="button button-small button-primary"
                    :disabled="busyId === item.id"
                    @click="accept(item)"
                  >
                    {{ $t('受理') }}
                  </button>
                  <button
                    v-if="item.status === 'PENDING' && auth.can('appointment:reject')"
                    class="button button-small button-danger"
                    @click="openReject(item)"
                  >
                    {{ $t('驳回') }}
                  </button>
                  <button
                    v-if="
                      isOwner(item) && ['PENDING', 'ACCEPTED'].includes(item.status) && auth.can('verification:issue')
                    "
                    class="button button-small"
                    :disabled="busyId === item.id"
                    @click="openQr(item)"
                  >
                    {{ $t('核销码') }}
                  </button>
                  <button
                    v-if="auth.can('verification:consume') && ['PENDING', 'ACCEPTED'].includes(item.status)"
                    class="button button-small button-dark"
                    @click="openConsume"
                  >
                    {{ $t('扫码核销') }}
                  </button>
                  <button
                    v-if="item.status === 'ACCEPTED' && auth.can('appointment:convert')"
                    class="button button-small button-dark"
                    :disabled="busyId === item.id"
                    @click="convert(item)"
                  >
                    {{ $t('转工单') }}
                  </button>
                  <button
                    v-if="canOwnerEdit(item) && auth.can('appointment:delete')"
                    class="button button-small button-danger"
                    :disabled="busyId === item.id"
                    @click="remove(item)"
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
      :title="editing ? $t('修改预约') : $t('新建维修预约')"
      :eyebrow="$t('预约信息')"
      scene="appointment"
      @close="formOpen = false"
    >
      <form id="appointment-form" class="form-stack" @submit.prevent="save">
        <label class="field"
          ><span>{{ $t('预约车辆') }}</span
          ><select v-model="form.vehicleId" required>
            <option value="" disabled>{{ $t('请选择本人车辆') }}</option>
            <option v-for="vehicle in vehicles" :key="vehicle.id" :value="vehicle.id">
              {{ vehicle.plateNumber }} · {{ vehicle.brand }} {{ vehicle.model }}
            </option>
          </select>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p></label
        ><label class="field"
          ><span>{{ $t('期望到店时间') }}</span
          ><input v-model="form.expectedTime" type="datetime-local" :min="minimumTime" required />
          <p class="field-hint">{{ $t('到店时间须晚于当前时间。') }}</p></label
        ><label class="field"
          ><span>{{ $t('问题描述') }}</span
          ><textarea
            v-model.trim="form.problemDescription"
            required
            maxlength="1000"
            :placeholder="$t('请描述车辆故障、异响或所需服务')"
          />
        </label>
        <div class="ai-inline-bar">
          <button class="button button-small" type="button" :disabled="aiLoading" @click="runPrecheck">
            {{ aiLoading ? $t('AI 分析中…') : $t('AI 故障预检') }}</button><span class="muted">{{
            $t('根据故障描述智能分类并推荐检测项')
          }}</span>
        </div>
        <div v-if="aiPrecheck" class="ai-panel">
          <strong>{{ aiPrecheck.category }}{{ $t('（风险：{0}）', [aiPrecheck.severity]) }}</strong>
          <p>{{ displayCopy(aiPrecheck.estimatedNote) }}</p>
          <ul>
            <li v-for="check in aiPrecheck.suggestedChecks" :key="check">{{ displayCopy(check) }}</li>
          </ul>
          <small v-if="aiPrecheck.recommendedParts?.length"
            >{{ $t('关联配件：') }}{{ aiPrecheck.recommendedParts.map(displayCopy).join('、') }}</small
          >
        </div>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="formOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="appointment-form" :disabled="saving">
          {{ saving ? $t('提交中…') : $t('提交预约') }}
        </button></template
      >
    </AppModal>
    <AppModal v-if="rejecting" :title="$t('驳回预约')" :eyebrow="$t('预约处理')" scene="reject-appointment" compact @close="rejecting = null"
      ><form id="reject-form" class="form-stack" @submit.prevent="reject">
        <p class="muted">{{ $t('预约 {0} 将被驳回，请填写明确原因。', [rejecting.appointmentNo]) }}</p>
        <label class="field"
          ><span>{{ $t('驳回原因') }}</span
          ><textarea v-model.trim="reason" required maxlength="500" autofocus />
        </label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="rejecting = null">{{ $t('取消') }}</button
        ><button class="button button-danger" type="submit" form="reject-form" :disabled="saving">
          {{ $t('确认驳回') }}
        </button></template
      ></AppModal
    >
    <AppModal v-if="qrCode" :title="$t('预约到店核销码')" :eyebrow="$t('到店凭证')" scene="qr-pass" compact @close="qrCode = null"
      ><div class="qr-panel">
        <img class="qr-image" :src="`data:image/png;base64,${qrCode.qrImageBase64}`" :alt="$t('预约到店核销二维码')" />
        <p class="qr-text">{{ qrCode.code }}</p>
        <p class="muted">
          {{ $t('有效期至') }} {{ dateTime(qrCode.expireAt)
          }}{{ $t('。到店后由服务顾问扫码或输入该核销码完成签到，核销后预约自动进入已受理。') }}
        </p>
      </div></AppModal
    >
    <AppModal v-if="consumeOpen" :title="$t('扫码核销预约')" :eyebrow="$t('签到核验')" scene="consume" compact @close="consumeOpen = false"
      ><form id="consume-form" class="form-stack" @submit.prevent="consume">
        <p class="muted">{{ $t('输入车主出示的核销码（不区分大小写），核销后预约进入已受理状态。') }}</p>
        <label class="field"
          ><span>{{ $t('核销码') }}</span
          ><input v-model.trim="consumeCode" required maxlength="32" :placeholder="$t('例如 7KQ2M9XZ4B3D')" autofocus
        /></label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="consumeOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="consume-form" :disabled="saving">
          {{ saving ? $t('核销中…') : $t('确认核销') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message, displayCopy } from '../i18n.js'

import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { del, get, post, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import {
  appointmentStatus,
  dateTime,
  emptyPage,
  inputDateTime,
  localDateTime,
  minAppointmentTime,
} from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'

const router = useRouter()
const page = ref({ ...emptyPage })
const filters = reactive({ status: '' })
const loading = ref(false)
const error = ref('')
const busyId = ref(null)
const formOpen = ref(false)
const editing = ref(null)
const vehicles = ref([])
const referenceError = ref('')
const form = reactive({ vehicleId: '', expectedTime: '', problemDescription: '' })
const minimumTime = ref(minAppointmentTime())
const saving = ref(false)
const formError = ref('')
const rejecting = ref(null)
const reason = ref('')
const qrCode = ref(null)
const consumeOpen = ref(false)
const consumeCode = ref('')
const aiPrecheck = ref(null)
const aiLoading = ref(false)
function isOwner(item) {
  return Number(auth.user?.id) === Number(item.ownerId)
}
function canOwnerEdit(item) {
  return isOwner(item) && item.status === 'PENDING'
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    page.value = await get('/appointments', { page: page.value.page || 1, size: 10, status: filters.status })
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
  filters.status = ''
  search()
}
function changePage(value) {
  page.value.page = value
  load()
}
async function loadVehicles() {
  referenceError.value = ''
  try {
    vehicles.value = (await get('/vehicles', { page: 1, size: 100 })).records
  } catch (err) {
    referenceError.value = tr('车辆选项加载失败：{0}', [err.message])
  }
}
function openCreate() {
  editing.value = null
  Object.assign(form, { vehicleId: '', expectedTime: '', problemDescription: '' })
  minimumTime.value = minAppointmentTime()
  formError.value = ''
  aiPrecheck.value = null
  formOpen.value = true
  loadVehicles()
}
function openEdit(item) {
  editing.value = item
  Object.assign(form, {
    vehicleId: item.vehicleId,
    expectedTime: inputDateTime(item.expectedTime),
    problemDescription: item.problemDescription,
  })
  minimumTime.value = minAppointmentTime()
  formError.value = ''
  aiPrecheck.value = null
  formOpen.value = true
  loadVehicles()
}
async function runPrecheck() {
  if (!form.problemDescription) {
    formError.value = '请先填写故障描述再执行 AI 预检'
    return
  }
  formError.value = ''
  aiLoading.value = true
  try {
    aiPrecheck.value = await post('/ai/precheck', {
      problemDescription: form.problemDescription,
      vehicleId: form.vehicleId ? Number(form.vehicleId) : null,
    })
  } catch (err) {
    formError.value = err.message
  } finally {
    aiLoading.value = false
  }
}
async function save() {
  formError.value = ''
  if (!form.expectedTime || new Date(form.expectedTime) <= new Date()) {
    formError.value = '期望到店时间必须晚于当前时间'
    return
  }
  saving.value = true
  const payload = {
    vehicleId: Number(form.vehicleId),
    expectedTime: localDateTime(form.expectedTime),
    problemDescription: form.problemDescription,
  }
  try {
    if (editing.value) await put(`/appointments/${editing.value.id}`, payload)
    else await post('/appointments', payload)
    notify(editing.value ? tr('预约已修改') : tr('预约提交成功'))
    formOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
function openReject(item) {
  rejecting.value = item
  reason.value = ''
  formError.value = ''
}
async function reject() {
  saving.value = true
  formError.value = ''
  try {
    await post(`/appointments/${rejecting.value.id}/reject`, { reason: reason.value })
    notify(tr('预约已驳回'))
    rejecting.value = null
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function run(item, action, success) {
  busyId.value = item.id
  try {
    const result = await post(`/appointments/${item.id}/${action}`)
    notify(success)
    return result
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busyId.value = null
  }
}
async function accept(item) {
  if (await run(item, 'accept', tr('预约已受理'))) await load()
}
async function cancel(item) {
  if (!window.confirm(tr('确定取消预约 {0} 吗？', [item.appointmentNo]))) return
  if (await run(item, 'cancel', tr('预约已取消'))) await load()
}
async function convert(item) {
  const order = await run(item, 'convert', tr('预约已成功转为维修工单'))
  if (order) {
    await load()
    router.push(`/work-orders/${order.id}`)
  }
}
async function remove(item) {
  if (!window.confirm(tr('确定删除待受理预约 {0} 吗？', [item.appointmentNo]))) return
  busyId.value = item.id
  try {
    await del(`/appointments/${item.id}`)
    notify(tr('预约已删除'))
    if (page.value.records.length === 1 && page.value.page > 1) page.value.page--
    await load()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busyId.value = null
  }
}
async function openQr(item) {
  busyId.value = item.id
  formError.value = ''
  try {
    qrCode.value = await post(`/appointments/${item.id}/verification-code`)
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busyId.value = null
  }
}
function openConsume() {
  consumeCode.value = ''
  formError.value = ''
  consumeOpen.value = true
}
async function consume() {
  saving.value = true
  formError.value = ''
  try {
    const result = await post('/verifications/consume', { code: consumeCode.value })
    notify(tr('核销成功：预约 {0} 已进入已受理', [result.appointmentNo]))
    consumeOpen.value = false
    await load()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
onMounted(() => {
  load()
  if (router.currentRoute.value.query.create === '1' && auth.hasRole('OWNER') && auth.can('appointment:create')) {
    openCreate()
    router.replace({ query: { ...router.currentRoute.value.query, create: undefined } })
  }
})
</script>
