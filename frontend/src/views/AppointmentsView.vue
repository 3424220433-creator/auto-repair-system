<template>
  <div class="page-stack">
    <section class="page-heading"><div><p class="eyebrow">SERVICE APPOINTMENTS</p><h1>预约管理</h1><p>车主提交预约，服务顾问受理后可转为维修工单。</p></div><button v-if="auth.can('appointment:create') && auth.hasRole('OWNER')" class="button button-primary" @click="openCreate">新建预约</button></section>
    <section class="card filter-card"><form class="filter-bar" @submit.prevent="search"><label class="field"><span>预约状态</span><select v-model="filters.status"><option value="">全部状态</option><option v-for="(item, key) in appointmentStatus" :key="key" :value="key">{{ item[0] }}</option></select></label><div class="filter-actions"><button class="button button-dark">查询</button><button class="button" type="button" @click="reset">重置</button></div></form></section>
    <section class="card table-card"><div class="table-meta"><strong>预约记录</strong><span>仅待受理预约可修改或删除</span></div>
      <DataState :loading="loading" :error="error" :empty="!page.records.length" empty-text="当前没有预约记录。" @retry="load" />
      <div v-if="!loading && !error && page.records.length" class="table-wrap"><table><thead><tr><th>预约编号</th><th>车辆</th><th>期望到店时间</th><th>问题描述</th><th>状态</th><th>操作</th></tr></thead><tbody><tr v-for="item in page.records" :key="item.id"><td><span class="cell-main mono">{{ item.appointmentNo }}</span><span class="cell-sub">创建于 {{ dateTime(item.createdAt) }}</span></td><td><span class="cell-main">{{ item.plateNumber ? `${item.plateNumber} · ${item.vehicleModel || ''}` : `车辆 #${item.vehicleId}` }}</span><span class="cell-sub">{{ item.ownerName || `车主 #${item.ownerId}` }}</span></td><td class="nowrap">{{ dateTime(item.expectedTime) }}</td><td class="description-cell">{{ item.problemDescription }}<span v-if="item.rejectReason" class="cell-sub text-danger">驳回原因：{{ item.rejectReason }}</span></td><td><StatusBadge :map="appointmentStatus" :value="item.status" /></td><td><div class="table-actions">
        <button v-if="canOwnerEdit(item) && auth.can('appointment:update')" class="button button-small" @click="openEdit(item)">编辑</button>
        <button v-if="isOwner(item) && ['PENDING','ACCEPTED'].includes(item.status) && auth.can('appointment:update')" class="button button-small" :disabled="busyId === item.id" @click="cancel(item)">取消预约</button>
        <button v-if="item.status === 'PENDING' && auth.can('appointment:accept')" class="button button-small button-primary" :disabled="busyId === item.id" @click="accept(item)">受理</button>
        <button v-if="item.status === 'PENDING' && auth.can('appointment:reject')" class="button button-small button-danger" @click="openReject(item)">驳回</button>
        <button v-if="isOwner(item) && ['PENDING','ACCEPTED'].includes(item.status) && auth.can('verification:issue')" class="button button-small" :disabled="busyId === item.id" @click="openQr(item)">核销码</button>
        <button v-if="auth.can('verification:consume') && ['PENDING','ACCEPTED'].includes(item.status)" class="button button-small button-dark" @click="openConsume">扫码核销</button>
        <button v-if="item.status === 'ACCEPTED' && auth.can('appointment:convert')" class="button button-small button-dark" :disabled="busyId === item.id" @click="convert(item)">转工单</button>
        <button v-if="canOwnerEdit(item) && auth.can('appointment:delete')" class="button button-small button-danger" :disabled="busyId === item.id" @click="remove(item)">删除</button>
      </div></td></tr></tbody></table></div><AppPagination :page="page.page" :size="page.size" :total="page.total" :loading="loading" @change="changePage" />
    </section>
    <AppModal v-if="formOpen" :title="editing ? '修改预约' : '新建维修预约'" eyebrow="APPOINTMENT FORM" @close="formOpen = false">
      <form id="appointment-form" class="form-stack" @submit.prevent="save"><label class="field"><span>预约车辆</span><select v-model="form.vehicleId" required><option value="" disabled>请选择本人车辆</option><option v-for="vehicle in vehicles" :key="vehicle.id" :value="vehicle.id">{{ vehicle.plateNumber }} · {{ vehicle.brand }} {{ vehicle.model }}</option></select><p v-if="referenceError" class="field-hint text-danger">{{ referenceError }}</p></label><label class="field"><span>期望到店时间</span><input v-model="form.expectedTime" type="datetime-local" :min="minimumTime" required /><p class="field-hint">到店时间须晚于当前时间。</p></label><label class="field"><span>问题描述</span><textarea v-model.trim="form.problemDescription" required maxlength="1000" placeholder="请描述车辆故障、异响或所需服务" /></label><div class="ai-inline-bar"><button class="button button-small" type="button" :disabled="aiLoading" @click="runPrecheck">{{ aiLoading ? 'AI 分析中…' : 'AI 故障预检' }}</button><span class="muted">根据故障描述智能分类并推荐检测项</span></div><div v-if="aiPrecheck" class="ai-panel"><strong>{{ aiPrecheck.category }}（风险：{{ aiPrecheck.severity }}）</strong><p>{{ aiPrecheck.estimatedNote }}</p><ul><li v-for="check in aiPrecheck.suggestedChecks" :key="check">{{ check }}</li></ul><small v-if="aiPrecheck.recommendedParts?.length">关联配件：{{ aiPrecheck.recommendedParts.join('、') }}</small></div><p v-if="formError" class="form-error">{{ formError }}</p></form>
      <template #footer><button class="button" @click="formOpen = false">取消</button><button class="button button-primary" type="submit" form="appointment-form" :disabled="saving">{{ saving ? '提交中…' : '提交预约' }}</button></template>
    </AppModal>
    <AppModal v-if="rejecting" title="驳回预约" eyebrow="REJECT APPOINTMENT" @close="rejecting = null"><form id="reject-form" class="form-stack" @submit.prevent="reject"><p class="muted">预约 {{ rejecting.appointmentNo }} 将被驳回，请填写明确原因。</p><label class="field"><span>驳回原因</span><textarea v-model.trim="reason" required maxlength="500" autofocus /></label><p v-if="formError" class="form-error">{{ formError }}</p></form><template #footer><button class="button" @click="rejecting = null">取消</button><button class="button button-danger" type="submit" form="reject-form" :disabled="saving">确认驳回</button></template></AppModal>
    <AppModal v-if="qrCode" title="预约到店核销码" eyebrow="CHECK-IN QR CODE" @close="qrCode = null"><div class="qr-panel"><img class="qr-image" :src="`data:image/png;base64,${qrCode.qrImageBase64}`" alt="预约到店核销二维码" /><p class="qr-text">{{ qrCode.code }}</p><p class="muted">有效期至 {{ dateTime(qrCode.expireAt) }}。到店后由服务顾问扫码或输入该核销码完成签到，核销后预约自动进入已受理。</p></div></AppModal>
    <AppModal v-if="consumeOpen" title="扫码核销预约" eyebrow="VERIFY CHECK-IN CODE" @close="consumeOpen = false"><form id="consume-form" class="form-stack" @submit.prevent="consume"><p class="muted">输入车主出示的核销码（不区分大小写），核销后预约进入已受理状态。</p><label class="field"><span>核销码</span><input v-model.trim="consumeCode" required maxlength="32" placeholder="例如 7KQ2M9XZ4B3D" autofocus /></label><p v-if="formError" class="form-error">{{ formError }}</p></form><template #footer><button class="button" @click="consumeOpen = false">取消</button><button class="button button-primary" type="submit" form="consume-form" :disabled="saving">{{ saving ? '核销中…' : '确认核销' }}</button></template></AppModal>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { del, get, post, put } from '../api/client.js'
import { auth } from '../store/auth.js'
import { notify } from '../store/toast.js'
import { appointmentStatus, dateTime, emptyPage, inputDateTime, localDateTime, minAppointmentTime } from '../utils/format.js'
import AppModal from '../components/AppModal.vue'
import AppPagination from '../components/AppPagination.vue'
import DataState from '../components/DataState.vue'
import StatusBadge from '../components/StatusBadge.vue'

const router = useRouter()
const page = ref({ ...emptyPage }); const filters = reactive({ status: '' })
const loading = ref(false); const error = ref(''); const busyId = ref(null)
const formOpen = ref(false); const editing = ref(null); const vehicles = ref([]); const referenceError = ref('')
const form = reactive({ vehicleId: '', expectedTime: '', problemDescription: '' })
const minimumTime = ref(minAppointmentTime()); const saving = ref(false); const formError = ref('')
const rejecting = ref(null); const reason = ref('')
const qrCode = ref(null); const consumeOpen = ref(false); const consumeCode = ref('')
const aiPrecheck = ref(null); const aiLoading = ref(false)
function isOwner(item) { return Number(auth.user?.id) === Number(item.ownerId) }
function canOwnerEdit(item) { return isOwner(item) && item.status === 'PENDING' }
async function load() { loading.value = true; error.value = ''; try { page.value = await get('/appointments', { page: page.value.page || 1, size: 10, status: filters.status }) } catch (err) { error.value = err.message } finally { loading.value = false } }
function search() { page.value.page = 1; load() } function reset() { filters.status = ''; search() } function changePage(value) { page.value.page = value; load() }
async function loadVehicles() { referenceError.value = ''; try { vehicles.value = (await get('/vehicles', { page: 1, size: 100 })).records } catch (err) { referenceError.value = `车辆选项加载失败：${err.message}` } }
function openCreate() { editing.value = null; Object.assign(form, { vehicleId: '', expectedTime: '', problemDescription: '' }); minimumTime.value = minAppointmentTime(); formError.value = ''; aiPrecheck.value = null; formOpen.value = true; loadVehicles() }
function openEdit(item) { editing.value = item; Object.assign(form, { vehicleId: item.vehicleId, expectedTime: inputDateTime(item.expectedTime), problemDescription: item.problemDescription }); minimumTime.value = minAppointmentTime(); formError.value = ''; aiPrecheck.value = null; formOpen.value = true; loadVehicles() }
async function runPrecheck() { if (!form.problemDescription) { formError.value = '请先填写故障描述再执行 AI 预检'; return } formError.value = ''; aiLoading.value = true; try { aiPrecheck.value = await post('/ai/precheck', { problemDescription: form.problemDescription, vehicleId: form.vehicleId ? Number(form.vehicleId) : null }) } catch (err) { formError.value = err.message } finally { aiLoading.value = false } }
async function save() { formError.value = ''; if (!form.expectedTime || new Date(form.expectedTime) <= new Date()) { formError.value = '期望到店时间必须晚于当前时间'; return } saving.value = true; const payload = { vehicleId: Number(form.vehicleId), expectedTime: localDateTime(form.expectedTime), problemDescription: form.problemDescription }; try { if (editing.value) await put(`/appointments/${editing.value.id}`, payload); else await post('/appointments', payload); notify(editing.value ? '预约已修改' : '预约提交成功'); formOpen.value = false; await load() } catch (err) { formError.value = err.message } finally { saving.value = false } }
function openReject(item) { rejecting.value = item; reason.value = ''; formError.value = '' }
async function reject() { saving.value = true; formError.value = ''; try { await post(`/appointments/${rejecting.value.id}/reject`, { reason: reason.value }); notify('预约已驳回'); rejecting.value = null; await load() } catch (err) { formError.value = err.message } finally { saving.value = false } }
async function run(item, action, success) { busyId.value = item.id; try { const result = await post(`/appointments/${item.id}/${action}`); notify(success); return result } catch (err) { notify(err.message, 'error') } finally { busyId.value = null } }
async function accept(item) { if (await run(item, 'accept', '预约已受理')) await load() }
async function cancel(item) { if (!window.confirm(`确定取消预约 ${item.appointmentNo} 吗？`)) return; if (await run(item, 'cancel', '预约已取消')) await load() }
async function convert(item) { const order = await run(item, 'convert', '预约已成功转为维修工单'); if (order) { await load(); router.push(`/work-orders/${order.id}`) } }
async function remove(item) { if (!window.confirm(`确定删除待受理预约 ${item.appointmentNo} 吗？`)) return; busyId.value = item.id; try { await del(`/appointments/${item.id}`); notify('预约已删除'); if (page.value.records.length === 1 && page.value.page > 1) page.value.page--; await load() } catch (err) { notify(err.message, 'error') } finally { busyId.value = null } }
async function openQr(item) { busyId.value = item.id; formError.value = ''; try { qrCode.value = await post(`/appointments/${item.id}/verification-code`) } catch (err) { notify(err.message, 'error') } finally { busyId.value = null } }
function openConsume() { consumeCode.value = ''; formError.value = ''; consumeOpen.value = true }
async function consume() { saving.value = true; formError.value = ''; try { const result = await post('/verifications/consume', { code: consumeCode.value }); notify(`核销成功：预约 ${result.appointmentNo} 已进入已受理`); consumeOpen.value = false; await load() } catch (err) { formError.value = err.message } finally { saving.value = false } }
onMounted(load)
</script>
