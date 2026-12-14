<template>
  <div class="page-stack">
    <section class="page-heading">
      <div>
        <RouterLink class="link-button" to="/work-orders">{{ $t('← 返回工单列表') }}</RouterLink>
        <p class="eyebrow detail-eyebrow">{{ $t('服务跟踪') }}</p>
        <h1>{{ order?.orderNo || $t('工单详情') }}</h1>
        <p v-if="order">{{ $t('工单 #') }}{{ order.id }}{{ $t('，创建于') }} {{ dateTime(order.createdAt) }}</p>
      </div>
    </section>
    <DataState :loading="loading" :error="error" :empty="false" @retry="load" />
    <template v-if="!loading && !error && order">
      <div class="order-strip">
        <div>
          <span>{{ $t('当前进度') }}</span
          ><StatusBadge :map="workOrderStatus" :value="order.status" />
        </div>
        <div>
          <span>{{ $t('报价合计') }}</span
          ><strong>{{ money(order.quoteTotalCents) }}</strong>
        </div>
        <div>
          <span>{{ $t('实际结算') }}</span
          ><strong>{{ money(order.actualTotalCents) }}</strong>
        </div>
      </div>
      <section class="card action-panel" v-if="availableActions">
        <div class="section-heading">
          <div>
            <p class="eyebrow">{{ $t('下一步') }}</p>
            <h2>{{ $t('当前可执行操作') }}</h2>
            <p>{{ $t('可用操作随工单状态和角色变化。') }}</p>
          </div>
        </div>
        <div class="heading-actions">
          <button v-if="canReception" class="button button-primary" :disabled="busy" @click="reception">
            {{ $t('确认接车') }}
          </button>
          <button v-if="canAssign" class="button" @click="openAssign">{{ $t('指派技师') }}</button>
          <button v-if="canQuote" class="button button-primary" @click="openQuote">{{ $t('提交检测与报价') }}</button>
          <button v-if="canConfirmQuote" class="button button-primary" :disabled="busy" @click="confirmQuote">
            {{ $t('车主确认报价') }}
          </button>
          <button v-if="canRejectQuote" class="button button-danger" @click="openReason('reject')">
            {{ $t('驳回报价') }}
          </button>
          <button v-if="canRepair" class="button" @click="openReason('repair')">{{ $t('填写维修记录') }}</button>
          <button v-if="canRepair && auth.can('requisition:create')" class="button" @click="goCreate('/requisitions')">
            {{ $t('申请领料') }}
          </button>
          <button v-if="canSubmitQuality" class="button button-primary" :disabled="busy" @click="submitQuality">
            {{ $t('提交质检') }}
          </button>
          <button
            v-if="order.status === 'QUALITY_PENDING' && auth.can('quality:create')"
            class="button button-primary"
            @click="goCreate('/quality')"
          >
            {{ $t('执行质检') }}
          </button>
          <button
            v-if="order.status === 'SETTLEMENT_PENDING' && auth.can('settlement:create')"
            class="button button-primary"
            @click="goCreate('/settlements')"
          >
            {{ $t('生成结算单') }}
          </button>
          <button
            v-if="order.status === 'PENDING_DELIVERY' && auth.can('work-order:deliver')"
            class="button button-primary"
            :disabled="busy"
            @click="deliver"
          >
            {{ $t('确认交车') }}
          </button>
        </div>
      </section>
      <section class="card">
        <div class="section-heading">
          <div>
            <p class="eyebrow">{{ $t('接车信息') }}</p>
            <h2>{{ $t('工单信息') }}</h2>
          </div>
          <RouterLink
            v-if="auth.can('requisition:read')"
            class="button button-small"
            :to="`/requisitions?orderId=${order.id}`"
            >{{ $t('查看领料记录') }}</RouterLink
          >
        </div>
        <dl class="detail-grid">
          <div class="detail-item">
            <dt>{{ $t('车辆') }}</dt>
            <dd>
              {{
                vehicle
                  ? `${vehicle.plateNumber} · ${vehicle.brand} ${vehicle.model}`
                  : order.plateNumber
                    ? `${order.plateNumber} · ${order.vehicleModel || ''}`
                    : $t('车辆 #{0}', [order.vehicleId])
              }}
            </dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('车主') }}</dt>
            <dd>{{ order.ownerName ? `${order.ownerName} (#${order.ownerId})` : `#${order.ownerId}` }}</dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('服务顾问') }}</dt>
            <dd>{{ order.advisorName ? `${order.advisorName} (#${order.advisorId})` : `#${order.advisorId}` }}</dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('维修技师') }}</dt>
            <dd>{{ technicianName }}</dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('来源预约') }}</dt>
            <dd>{{ order.appointmentId ? $t('预约 #{0}', [order.appointmentId]) : $t('现场送修') }}</dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('报价确认时间') }}</dt>
            <dd>{{ dateTime(order.quoteConfirmedAt) }}</dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('最近更新') }}</dt>
            <dd>{{ dateTime(order.updatedAt, true) }}</dd>
          </div>
          <div class="detail-item">
            <dt>{{ $t('关联业务') }}</dt>
            <dd>
              <RouterLink v-if="auth.can('quality:read')" :to="`/quality?orderId=${order.id}`">{{
                $t('质检记录')
              }}</RouterLink
              ><span v-else>—</span
              ><template v-if="auth.can('settlement:read')">
                · <RouterLink :to="`/settlements?orderId=${order.id}`">{{ $t('结算记录') }}</RouterLink></template
              >
            </dd>
          </div>
        </dl>
        <div class="description-box">
          <strong>{{ $t('车主问题描述') }}</strong>
          <p>{{ order.problemDescription }}</p>
        </div>
        <div v-if="order.inspectionResult" class="description-box">
          <strong>{{ $t('检测结果') }}</strong>
          <p>{{ order.inspectionResult }}</p>
        </div>
      </section>
      <div class="detail-columns">
        <section class="card">
          <div class="section-heading">
            <div>
              <p class="eyebrow">{{ $t('费用明细') }}</p>
              <h2>{{ $t('维修项目与报价') }}</h2>
            </div>
            <span class="muted">{{ $t('共') }} {{ items.length }} {{ $t('项') }}</span>
          </div>
          <div v-if="items.length" class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>{{ $t('项目') }}</th>
                  <th>{{ $t('数量') }}</th>
                  <th>{{ $t('单价') }}</th>
                  <th>{{ $t('小计') }}</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in items" :key="item.id">
                  <td>
                    <span class="cell-main">{{ item.itemName }}</span
                    ><span class="cell-sub">{{ item.description || $t('无补充说明') }}</span>
                  </td>
                  <td>{{ item.quantity }}</td>
                  <td>{{ money(item.unitPriceCents) }}</td>
                  <td>{{ money(item.amountCents) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-else class="state-panel">{{ $t('尚未提交维修项目报价。') }}</div>
        </section>
        <section class="card">
          <div class="section-heading">
            <div>
              <p class="eyebrow">{{ $t('工单时间线') }}</p>
              <h2>{{ $t('流转与维修记录') }}</h2>
            </div>
          </div>
          <DataState
            :loading="logsLoading"
            :error="logsError"
            :empty="!logs.length"
            :empty-text="$t('暂无可见的流转记录。')"
            @retry="loadLogs"
          />
          <ol v-if="!logsLoading && !logsError && logs.length" class="timeline">
            <li v-for="log in logs" :key="log.id">
              <div class="timeline-head">
                <strong>{{ message(actionNames[log.action] || log.action) }}</strong
                ><time>{{ dateTime(log.createdAt, true) }}</time>
              </div>
              <p>{{ log.remark || $t('无备注') }}</p>
              <small
                >{{ log.operatorName ? `${log.operatorName} (#${log.operatorId})` : $t('操作人 #{0}', [log.operatorId])
                }}<template v-if="log.fromStatus">
                  · {{ statusText(log.fromStatus) }} → {{ statusText(log.toStatus) }}</template
                ></small
              >
            </li>
          </ol>
        </section>
      </div>
      <section class="card">
        <div class="section-heading">
          <div>
            <p class="eyebrow">{{ $t('智能助手') }}</p>
            <h2>{{ $t('AI 智能工单摘要') }}</h2>
            <p>{{ $t('基于工单权限隔离，自动概括维修进度、费用明细与下一步建议。') }}</p>
          </div>
          <button class="button button-small" type="button" :disabled="aiSummaryLoading" @click="loadAiSummary">
            {{ aiSummaryLoading ? $t('生成中…') : aiSummary ? $t('刷新摘要') : $t('生成智能摘要') }}
          </button>
        </div>
        <div v-if="aiSummary" class="ai-panel">
          <p>{{ aiSummary.summary }}</p>
          <p>
            <strong>{{ $t('费用解读：') }}</strong
            >{{ aiSummary.costBreakdown }}
          </p>
          <p>
            <strong>{{ $t('后续建议：') }}</strong
            >{{ aiSummary.nextStepAdvice }}
          </p>
          <small
            >{{ $t('分析引擎：')
            }}{{ aiSummary.provider === 'LLM_API' ? $t('大模型 API') : $t('本地规则摘要（未开启 AI_API_KEY）') }}</small
          >
        </div>
        <p v-else class="muted">{{ $t('点击右上角按钮即可为当前工单生成结构化摘要。') }}</p>
      </section>
      <section class="card">
        <div class="section-heading">
          <div>
            <p class="eyebrow">{{ $t('文件管理') }}</p>
            <h2>{{ $t('维修附件') }}</h2>
            <p>{{ $t('支持 JPG、PNG、WEBP 图片与 PDF，单个文件不超过 10MB。') }}</p>
          </div>
          <label v-if="auth.can('work-order:attachment')" class="button button-small upload-trigger"
            >{{ uploading ? $t('上传中…') : $t('上传附件')
            }}<input
              type="file"
              accept="image/jpeg,image/png,image/webp,application/pdf"
              hidden
              :disabled="uploading"
              @change="uploadAttachment"
          /></label>
        </div>
        <DataState
          :loading="attachmentsLoading"
          :error="attachmentsError"
          :empty="!attachments.length"
          :empty-text="$t('暂无附件。')"
          @retry="loadAttachments"
        />
        <ul v-if="!attachmentsLoading && !attachmentsError && attachments.length" class="attachment-list">
          <li v-for="file in attachments" :key="file.id">
            <div>
              <strong>{{ file.fileName }}</strong
              ><small
                >{{ formatBytes(file.sizeBytes) }} {{ $t('· 上传人 #') }}{{ file.uploaderId }} ·
                {{ dateTime(file.createdAt, true) }}</small
              >
            </div>
            <div class="heading-actions">
              <button class="button button-small" type="button" @click="openAttachment(file)">{{ $t('查看') }}</button
              ><button
                v-if="auth.can('work-order:attachment')"
                class="button button-small button-danger"
                type="button"
                @click="removeAttachment(file)"
              >
                {{ $t('删除') }}
              </button>
            </div>
          </li>
        </ul>
      </section>
    </template>
    <AppModal v-if="assignOpen" :title="$t('指派维修技师')" :eyebrow="$t('人员调度')" @close="assignOpen = false"
      ><form id="assign-form" class="form-stack" @submit.prevent="assign">
        <label class="field"
          ><span>{{ $t('维修技师') }}</span
          ><select v-model="technicianId" required>
            <option value="" disabled>{{ $t('请选择已启用的技师') }}</option>
            <option v-for="user in technicians" :key="user.id" :value="user.id">
              {{ user.realName }} ({{ user.username }}, #{{ user.id }})
            </option>
          </select>
          <p v-if="referenceError" class="field-hint text-danger">{{ message(referenceError) }}</p></label
        >
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="assignOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="assign-form" :disabled="saving">
          {{ saving ? $t('指派中…') : $t('确认指派') }}
        </button></template
      ></AppModal
    >
    <AppModal
      v-if="quoteOpen"
      :title="$t('提交检测结果与维修报价')"
      :eyebrow="$t('维修方案')"
      wide
      @close="quoteOpen = false"
      ><form id="quote-form" class="form-stack" @submit.prevent="submitQuote">
        <label class="field"
          ><span>{{ $t('检测结果') }}</span
          ><textarea
            v-model.trim="quoteForm.inspectionResult"
            required
            maxlength="2000"
            :placeholder="$t('说明检测过程、故障原因与维修建议')"
          />
        </label>
        <div>
          <div class="section-heading">
            <div>
              <h3>{{ $t('维修项目') }}</h3>
              <p class="muted">{{ $t('单价以元填写，提交时转换为分。') }}</p>
            </div>
            <button
              class="button button-small"
              type="button"
              :disabled="quoteForm.items.length >= 100"
              @click="addQuoteItem"
            >
              {{ $t('添加项目') }}
            </button>
          </div>
          <div class="line-items">
            <div v-for="(item, index) in quoteForm.items" :key="index" class="line-item">
              <label class="field"
                ><span>{{ $t('项目名称') }}</span
                ><input v-model.trim="item.itemName" required maxlength="100" /></label
              ><label class="field"
                ><span>{{ $t('数量') }}</span
                ><input v-model="item.quantity" type="number" required min="1" max="100000" step="1" /></label
              ><label class="field"
                ><span>{{ $t('单价（元）') }}</span
                ><input v-model.trim="item.unitPrice" required inputmode="decimal" placeholder="0.00" /></label
              ><button
                class="icon-button"
                type="button"
                :aria-label="$t('删除维修项目')"
                :disabled="quoteForm.items.length === 1"
                @click="quoteForm.items.splice(index, 1)"
              >
                ×</button
              ><label class="field line-item-description"
                ><span
                  >{{ $t('项目说明') }} <small>{{ $t('选填') }}</small></span
                ><input v-model.trim="item.description" maxlength="500"
              /></label>
            </div>
          </div>
          <p class="line-total">
            {{ $t('报价预览：') }}<strong>{{ quotePreview }}</strong>
          </p>
        </div>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="quoteOpen = false">{{ $t('取消') }}</button
        ><button class="button button-primary" type="submit" form="quote-form" :disabled="saving">
          {{ saving ? $t('提交中…') : $t('提交报价供车主确认') }}
        </button></template
      ></AppModal
    >
    <AppModal
      v-if="reasonType"
      :title="reasonType === 'repair' ? $t('填写维修记录') : $t('驳回报价')"
      :eyebrow="reasonType === 'repair' ? $t('维修纪要') : $t('报价复核')"
      @close="reasonType = ''"
      ><form id="reason-form" class="form-stack" @submit.prevent="submitReason">
        <p class="muted">
          {{
            reasonType === 'repair'
              ? $t('维修内容会作为一条独立记录写入工单流转时间线。')
              : $t('驳回后工单将返回检测中，技师或服务顾问可重新提交报价。')
          }}
        </p>
        <label class="field"
          ><span>{{ reasonType === 'repair' ? $t('维修记录') : $t('驳回原因') }}</span
          ><textarea v-model.trim="reason" required maxlength="500" autofocus />
        </label>
        <p v-if="formError" class="form-error">{{ message(formError) }}</p>
      </form>
      <template #footer
        ><button class="button" @click="reasonType = ''">{{ $t('取消') }}</button
        ><button
          class="button"
          :class="reasonType === 'repair' ? 'button-primary' : 'button-danger'"
          type="submit"
          form="reason-form"
          :disabled="saving"
        >
          {{ saving ? $t('提交中…') : $t('确认提交') }}
        </button></template
      ></AppModal
    >
  </div>
</template>

<script setup>
import { tr, message } from '../i18n.js'

import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { del, get, post, put, upload } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { centsToYuan, dateTime, money, statusLabel, workOrderStatus, yuanToCents } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'
const route = useRoute()
const router = useRouter()
const order = ref(null)
const vehicle = ref(null)
const items = ref([])
const logs = ref([])
const loading = ref(false)
const error = ref('')
const logsLoading = ref(false)
const logsError = ref('')
const busy = ref(false)
const saving = ref(false)
const formError = ref('')
const referenceError = ref('')
const attachments = ref([])
const attachmentsLoading = ref(false)
const attachmentsError = ref('')
const uploading = ref(false)
const assignOpen = ref(false)
const technicians = ref([])
const technicianId = ref('')
const quoteOpen = ref(false)
const quoteForm = reactive({ inspectionResult: '', items: [] })
const reasonType = ref('')
const reason = ref('')
const aiSummary = ref(null)
const aiSummaryLoading = ref(false)
const actionNames = {
  CREATE: '创建工单',
  CREATE_FROM_APPOINTMENT: '预约转工单',
  RECEPTION: '确认接车',
  SUBMIT_QUOTE: '提交检测与报价',
  CONFIRM_QUOTE: '车主确认报价',
  REJECT_QUOTE: '车主驳回报价',
  REPAIR_NOTE: '维修过程记录',
  SUBMIT_QUALITY: '提交质检',
  QUALITY_PASSED: '质检通过',
  QUALITY_FAILED: '质检驳回',
  PAY: '完成收款',
  DELIVER: '确认交车',
}
const isOwner = computed(() => Number(order.value?.ownerId) === Number(auth.user?.id))
const isTechnician = computed(() => Number(order.value?.technicianId) === Number(auth.user?.id))
const canReception = computed(() => order.value?.status === 'PENDING_RECEPTION' && auth.can('work-order:reception'))
const canAssign = computed(
  () =>
    ['PENDING_RECEPTION', 'INSPECTING', 'QUOTE_PENDING'].includes(order.value?.status) && auth.can('work-order:assign'),
)
const canQuote = computed(
  () => order.value?.status === 'INSPECTING' && order.value?.technicianId && auth.can('work-order:quote'),
)
const canConfirmQuote = computed(
  () => order.value?.status === 'QUOTE_PENDING' && isOwner.value && auth.can('work-order:confirm-quote'),
)
const canRejectQuote = computed(
  () => order.value?.status === 'QUOTE_PENDING' && isOwner.value && auth.can('work-order:reject-quote'),
)
const canRepair = computed(
  () => order.value?.status === 'REPAIRING' && isTechnician.value && auth.can('work-order:repair'),
)
const canSubmitQuality = computed(
  () => order.value?.status === 'REPAIRING' && isTechnician.value && auth.can('work-order:submit-quality'),
)
const technicianName = computed(() => {
  if (!order.value?.technicianId) return tr('待指派')
  if (order.value?.technicianName) return `${order.value.technicianName} (#${order.value.technicianId})`
  const user = technicians.value.find((item) => Number(item.id) === Number(order.value.technicianId))
  return user ? `${user.realName} (#${user.id})` : tr('技师 #{0}', [order.value.technicianId])
})
const availableActions = computed(() =>
  [
    canReception.value,
    canAssign.value,
    canQuote.value,
    canConfirmQuote.value,
    canRejectQuote.value,
    canRepair.value,
    canSubmitQuality.value,
    order.value?.status === 'QUALITY_PENDING' && auth.can('quality:create'),
    order.value?.status === 'SETTLEMENT_PENDING' && auth.can('settlement:create'),
    order.value?.status === 'PENDING_DELIVERY' && auth.can('work-order:deliver'),
  ].some(Boolean),
)
const quotePreview = computed(() => {
  try {
    const total = quoteForm.items.reduce(
      (sum, item) => sum + Number(item.quantity) * yuanToCents(item.unitPrice, tr('单价')),
      0,
    )
    return money(total)
  } catch {
    return tr('请填写有效单价')
  }
})
function statusText(value) {
  return statusLabel(workOrderStatus, value)
}
async function load() {
  loading.value = true
  error.value = ''
  vehicle.value = null
  aiSummary.value = null
  try {
    const id = route.params.id
    ;[order.value, items.value] = await Promise.all([get(`/work-orders/${id}`), get(`/work-orders/${id}/items`)])
    loadAttachments()
    if (auth.can('vehicle:read')) {
      try {
        vehicle.value = await get(`/vehicles/${order.value.vehicleId}`)
      } catch {
        vehicle.value = null
      }
    }
    if (auth.can('work-order-log:read')) loadLogs()
    else {
      logs.value = []
      logsError.value = ''
    }
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
async function loadLogs() {
  logsLoading.value = true
  logsError.value = ''
  try {
    logs.value = await get(`/work-orders/${route.params.id}/logs`)
  } catch (err) {
    logsError.value = err.message
  } finally {
    logsLoading.value = false
  }
}
async function loadAttachments() {
  attachmentsLoading.value = true
  attachmentsError.value = ''
  try {
    attachments.value = await get(`/work-orders/${route.params.id}/attachments`)
  } catch (err) {
    attachmentsError.value = err.message
  } finally {
    attachmentsLoading.value = false
  }
}
function formatBytes(size) {
  const bytes = Number(size || 0)
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}
async function uploadAttachment(event) {
  const input = event.target
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (file.size > 10 * 1024 * 1024) {
    notify(tr('附件大小不能超过 10MB'), 'error')
    return
  }
  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    await upload(`/work-orders/${order.value.id}/attachments`, formData)
    notify(tr('附件上传成功'))
    await loadAttachments()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    uploading.value = false
  }
}
async function openAttachment(file) {
  try {
    const url = await get(`/work-orders/${order.value.id}/attachments/${file.id}/url`)
    window.open(url, '_blank', 'noopener')
  } catch (err) {
    notify(err.message, 'error')
  }
}
async function removeAttachment(file) {
  if (!window.confirm(tr('确认删除附件「{0}」吗？', [file.fileName]))) return
  try {
    await del(`/work-orders/${order.value.id}/attachments/${file.id}`)
    notify(tr('附件已删除'))
    await loadAttachments()
  } catch (err) {
    notify(err.message, 'error')
  }
}
async function loadAiSummary() {
  aiSummaryLoading.value = true
  try {
    aiSummary.value = await get(`/ai/work-orders/${order.value.id}/summary`)
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    aiSummaryLoading.value = false
  }
}
async function refresh() {
  await load()
}
async function reception() {
  busy.value = true
  try {
    await post(`/work-orders/${order.value.id}/reception`)
    notify(tr('接车确认成功，工单进入检测中'))
    await refresh()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busy.value = false
  }
}
async function openAssign() {
  technicianId.value = order.value.technicianId || ''
  formError.value = ''
  referenceError.value = ''
  assignOpen.value = true
  try {
    technicians.value = (await get('/users', { page: 1, size: 100, enabled: true })).records.filter((user) =>
      user.roleCodes.includes('TECHNICIAN'),
    )
  } catch (err) {
    referenceError.value = tr('技师选项加载失败：{0}', [err.message])
  }
}
async function assign() {
  saving.value = true
  formError.value = ''
  try {
    await put(`/work-orders/${order.value.id}/technician`, { technicianId: Number(technicianId.value) })
    notify(tr('维修技师指派成功'))
    assignOpen.value = false
    await refresh()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
function openQuote() {
  quoteForm.inspectionResult = order.value.inspectionResult || ''
  quoteForm.items = items.value.length
    ? items.value.map((item) => ({
        itemName: item.itemName,
        description: item.description || '',
        quantity: item.quantity,
        unitPrice: centsToYuan(item.unitPriceCents),
      }))
    : [{ itemName: '', description: '', quantity: 1, unitPrice: '' }]
  formError.value = ''
  quoteOpen.value = true
}
function addQuoteItem() {
  quoteForm.items.push({ itemName: '', description: '', quantity: 1, unitPrice: '' })
}
async function submitQuote() {
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      inspectionResult: quoteForm.inspectionResult,
      items: quoteForm.items.map((item) => ({
        itemName: item.itemName,
        description: item.description,
        quantity: Number(item.quantity),
        unitPriceCents: yuanToCents(item.unitPrice, tr('项目单价')),
      })),
    }
    await post(`/work-orders/${order.value.id}/quote`, payload)
    notify(tr('检测结果与报价已提交，等待车主确认'))
    quoteOpen.value = false
    await refresh()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function confirmQuote() {
  if (!window.confirm(tr('确认当前报价 {0} 并进入维修吗？', [money(order.value.quoteTotalCents)]))) return
  busy.value = true
  try {
    await post(`/work-orders/${order.value.id}/confirm-quote`)
    notify(tr('报价已确认，工单进入维修中'))
    await refresh()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busy.value = false
  }
}
function openReason(type) {
  reasonType.value = type
  reason.value = ''
  formError.value = ''
}
async function submitReason() {
  const type = reasonType.value
  saving.value = true
  formError.value = ''
  try {
    await post(`/work-orders/${order.value.id}/${type === 'repair' ? 'repair-notes' : 'reject-quote'}`, {
      reason: reason.value,
    })
    notify(type === 'repair' ? tr('维修记录已写入工单') : tr('报价已驳回，工单返回检测中'))
    reasonType.value = ''
    await refresh()
  } catch (err) {
    formError.value = err.message
  } finally {
    saving.value = false
  }
}
async function submitQuality() {
  if (!window.confirm(tr('确认维修已完成并提交质检吗？仍有待发料领料单时后端将拒绝提交。'))) return
  busy.value = true
  try {
    await post(`/work-orders/${order.value.id}/submit-quality`)
    notify(tr('已提交质检，工单进入待质检状态'))
    await refresh()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busy.value = false
  }
}
async function deliver() {
  if (!window.confirm(tr('确认车辆已交付车主吗？仅已收款工单可交车。'))) return
  busy.value = true
  try {
    await post(`/work-orders/${order.value.id}/deliver`)
    notify(tr('交车完成，维修工单已闭环'))
    await refresh()
  } catch (err) {
    notify(err.message, 'error')
  } finally {
    busy.value = false
  }
}
function goCreate(path) {
  router.push({ path, query: { orderId: order.value.id, create: '1' } })
}
function onWsNotice(event) {
  if (Number(event.detail?.orderId) === Number(order.value?.id)) {
    load()
  }
}
watch(
  () => route.params.id,
  (value, old) => {
    if (value && value !== old) load()
  },
)
onMounted(() => {
  window.addEventListener('ws:notice', onWsNotice)
  load()
})
onBeforeUnmount(() => window.removeEventListener('ws:notice', onWsNotice))
</script>
