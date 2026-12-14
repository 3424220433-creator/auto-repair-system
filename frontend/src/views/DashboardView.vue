<template>
  <div class="dashboard">
    <section class="dashboard-lead">
      <div class="greeting">
        <p class="eyebrow">{{ today }}</p>
        <h1>
          {{ greeting }}{{ locale === 'en' ? ',' : '，' }}<span :title="name">{{ name }}</span>
        </h1>
        <RouterLink v-if="primary" class="button button-primary lead-action" :to="primary.path">
          {{ $t(primary.title) }} <LineIcon name="arrow" />
        </RouterLink>
      </div>
      <div v-if="canViewDashboard" class="numbers">
        <DataState
          v-if="!summary || summaryError"
          :loading="summaryLoading"
          :error="summaryError"
          :empty="false"
          @retry="loadSummary"
        />
        <div v-else class="metrics" :aria-label="$t('运营数据概览')" role="group">
          <component
            v-for="card in statCards"
            :key="card.path"
            :is="canOpen(card.path) ? RouterLink : 'div'"
            class="metric"
            :to="canOpen(card.path) ? card.path : undefined"
            :title="card.hint"
          >
            <strong>{{ card.value }}</strong>
            <span>{{ card.label }} <LineIcon v-if="canOpen(card.path)" name="arrow" /></span>
          </component>
        </div>
      </div>
      <div v-else class="personal-links">
        <RouterLink v-for="item in personal" :key="item.path" :to="item.path">
          {{ $t(item.title) }} <LineIcon name="arrow" />
        </RouterLink>
      </div>
      <button class="below" :aria-label="$t('向下浏览')" @click="showOverview">
        <svg viewBox="0 0 28 18" aria-hidden="true"><path d="m4 4 10 9 10-9" /></svg>
      </button>
    </section>
    <div ref="overview" class="overview" tabindex="-1">
      <section v-if="canViewDashboard && summary" class="insights-block">
        <div class="section-heading">
          <h2>{{ $t('运营数据概览') }}</h2>
          <div class="insight-actions">
            <span v-if="generatedAt" class="muted">{{ $t('数据生成于') }} {{ generatedAt }}</span>
            <button class="link-button" type="button" :disabled="summaryLoading" @click="loadSummary">
              {{ $t('刷新') }}
            </button>
          </div>
        </div>
        <div class="dashboard-grid">
          <div class="card">
            <div class="section-heading">
              <div>
                <h2>{{ $t('工单状态分布') }}</h2>
              </div>
            </div>
            <div class="status-overview">
              <div v-for="item in statusOverview" :key="item.status" class="status-row">
                <span class="status-label">{{ item.label }}</span>
                <div class="status-bar"><span :style="{ width: item.width }" /></div>
                <strong>{{ item.count }}</strong>
              </div>
            </div>
          </div>
          <div class="card">
            <div class="section-heading">
              <div>
                <h2>{{ $t('技师工作量') }}</h2>
              </div>
            </div>
            <div v-if="workload.length" class="workload-list">
              <div v-for="row in workload" :key="row.technicianId" class="workload-row">
                <div>
                  <strong>{{ row.technicianName }}</strong><span
                    >{{ $t('进行中') }} {{ row.activeCount }} {{ $t('· 累计') }} {{ row.totalCount }}</span
                  >
                </div>
                <div class="workload-bar"><span :style="{ width: workloadWidth(row) }" /></div>
              </div>
            </div>
            <div v-else class="state-panel">
              <strong>{{ $t('暂无技师') }}</strong>
              <p>{{ $t('当前没有启用中的维修技师。') }}</p>
            </div>
          </div>
        </div>
        <div class="card low-stock-card">
          <div class="section-heading">
            <div>
              <h2>{{ $t('低库存配件') }}</h2>
            </div>
            <span class="muted">{{ $t('共') }} {{ lowStockParts.length }} {{ $t('项低于安全库存') }}</span>
          </div>
          <div v-if="lowStockParts.length" class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>{{ $t('配件编号') }}</th>
                  <th>{{ $t('配件名称') }}</th>
                  <th>{{ $t('当前库存') }}</th>
                  <th>{{ $t('安全库存') }}</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="part in lowStockParts" :key="part.id">
                  <td class="mono">{{ part.partNo }}</td>
                  <td>{{ part.name }}</td>
                  <td>
                    <span class="badge badge-danger">{{ part.stockQuantity }}</span>
                  </td>
                  <td class="mono">{{ part.minStock }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-else class="state-panel">
            <strong>{{ $t('库存充足') }}</strong>
            <p>{{ $t('当前没有低于安全库存的启用配件。') }}</p>
          </div>
        </div>
      </section>
      <section class="dashboard-main">
        <div class="section-heading">
          <h2>{{ $t('业务入口') }}</h2>
        </div>
        <div class="quick-grid">
          <RouterLink v-for="item in shortcuts" :key="item.path" :to="item.path" class="quick-link">
            <div>
              <strong>{{ $t(item.title) }}</strong>
              <p>{{ $t(item.description) }}</p>
            </div>
            <LineIcon name="arrow" />
          </RouterLink>
        </div>
        <div v-if="!shortcuts.length" class="state-panel">
          {{ $t('当前账号没有可访问的业务模块，请联系管理员配置权限。') }}
        </div>
      </section>
      <section class="process-card">
        <div class="section-heading">
          <div>
            <h2>{{ $t('标准维修流程') }}</h2>
          </div>
          <span class="muted">{{ $t('状态以实际工单为准') }}</span>
        </div>
        <div class="process-line">
          <div v-for="(step, index) in steps" :key="step.title">
            <span>{{ String(index + 1).padStart(2, '0') }}</span><strong>{{ message(step.title) }}</strong>
            <p>{{ message(step.text) }}</p>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { tr, message, locale } from '../i18n.js'

import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { auth } from '../store/auth.js'
import { get } from '../api/client.js'
import { dateTime, money, statusLabel, workOrderStatus } from '../utils/format.js'
import LineIcon from '../components/LineIcon.vue'

import DataState from '../components/DataState.vue'

import { RouterLink } from 'vue-router'
import { shortcuts } from '../workspace/navigation.js'
import '../workspace/dashboard.css'

const steps = [
  { title: '预约与接车', text: '车主预约，服务顾问受理后转为工单并确认接车。' },
  { title: '检测与报价', text: '记录检测结果和维修项目，车主确认报价。' },
  { title: '维修与领料', text: '技师记录维修过程，按需申请配件并提交质检。' },
  { title: '质检与交付', text: '质检通过后生成结算、完成收款，最后交车。' },
]
const summary = ref(null)
const summaryLoading = ref(false)
const summaryError = ref('')
const overview = ref(null)
const name = computed(() => auth.user?.realName || auth.user?.username)
function showOverview() {
  overview.value.focus({ preventScroll: true })
  overview.value.scrollIntoView({
    behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth',
  })
}
const canOpen = (path) => shortcuts.value.some((item) => item.path === path)
const preferredActions = [
  ['ADMIN', '/work-orders', '查看工单'],
  ['OWNER', '/appointments', '立即预约'],
  ['ADVISOR', '/appointments', '查看预约'],
  ['TECHNICIAN', '/work-orders', '查看工单'],
  ['PARTS_MANAGER', '/requisitions', '查看领料'],
  ['INSPECTOR', '/quality', '查看质检'],
  ['CASHIER', '/settlements', '查看结算'],
]
const primary = computed(() => {
  for (const [role, path, title] of preferredActions) {
    if (!auth.hasRole(role) || !canOpen(path)) continue
    if (role === 'OWNER')
      return auth.can('appointment:create') ? { path: path + '?create=1', title } : { path, title: '查看预约' }
    return { path, title }
  }
  return shortcuts.value[0]
})
const personal = computed(() => {
  const owner = auth.hasRole('OWNER')
  const links = owner
    ? [
        ['/vehicles', '我的车辆'],
        ['/appointments', '我的预约'],
        ['/work-orders', '维修进度'],
        ['/settlements', '费用记录'],
      ]
    : [
        ['/work-orders', '维修工单'],
        ['/requisitions', '领料管理'],
        ['/quality', '质检管理'],
        ['/vehicles', '车辆管理'],
      ]
  const list = links.filter(([path]) => canOpen(path)).map(([path, title]) => ({ path, title }))
  if (!owner && auth.hasRole('TECHNICIAN') && auth.can('requisition:create')) {
    const entry = list.find((item) => item.path === '/requisitions')
    if (entry) {
      entry.path += '?create=1'
      entry.title = '申请领料'
    }
  }
  return list.length ? list : shortcuts.value.slice(0, 4)
})
const canViewDashboard = computed(() => auth.can('dashboard:read'))
const greeting = computed(() => {
  const hour = new Date().getHours()
  return hour < 11 ? tr('早上好') : hour < 14 ? tr('中午好') : hour < 18 ? tr('下午好') : tr('晚上好')
})
const today = computed(() =>
  new Intl.DateTimeFormat(locale.value === 'zh' ? 'zh-CN' : 'en-US', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long',
  }).format(new Date()),
)
const activeOrderCount = computed(() =>
  Object.entries(summary.value?.orderStatusCounts || {})
    .filter(([status]) => status !== 'DELIVERED' && status !== 'CANCELLED')
    .reduce((total, [, count]) => total + Number(count || 0), 0),
)
const statCards = computed(() => {
  const data = summary.value
  if (!data) return []
  return [
    { path: '/work-orders', label: tr('进行中工单'), value: activeOrderCount.value, hint: tr('不含已交车与已取消') },
    { path: '/appointments', label: tr('待处理预约'), value: data.pendingAppointments, hint: tr('等待服务顾问受理') },
    {
      path: '/settlements',
      label: tr('本月结算收入'),
      value: money(data.monthlySettlementIncomeCents),
      hint: tr('本月已收款结算合计'),
    },
    { path: '/parts', label: tr('低库存配件'), value: data.lowStockCount, hint: tr('库存不高于安全库存') },
  ]
})
const statusOverview = computed(() => {
  const entries = Object.entries(summary.value?.orderStatusCounts || {})
  const max = Math.max(1, ...entries.map(([, count]) => Number(count || 0)))
  return entries.map(([status, count]) => ({
    status,
    label: statusLabel(workOrderStatus, status),
    count,
    width: count ? `${Math.max(6, Math.round((count / max) * 100))}%` : '0%',
  }))
})
const workload = computed(() => summary.value?.technicianWorkload || [])
const lowStockParts = computed(() => summary.value?.lowStockParts || [])
const maxWorkload = computed(() => Math.max(1, ...workload.value.map((item) => Number(item.activeCount || 0))))
const generatedAt = computed(() => (summary.value?.generatedAt ? dateTime(summary.value.generatedAt, true) : ''))

function workloadWidth(item) {
  return item.activeCount ? `${Math.max(6, Math.round((item.activeCount / maxWorkload.value) * 100))}%` : '0%'
}

async function loadSummary() {
  if (!canViewDashboard.value) return
  summaryLoading.value = true
  summaryError.value = ''
  try {
    summary.value = await get('/dashboard/summary')
  } catch (err) {
    summaryError.value = err.message
  } finally {
    summaryLoading.value = false
  }
}

function onWsNotice() {
  if (canViewDashboard.value) loadSummary()
}

onMounted(() => {
  window.addEventListener('ws:notice', onWsNotice)
  loadSummary()
})
onBeforeUnmount(() => window.removeEventListener('ws:notice', onWsNotice))
</script>
