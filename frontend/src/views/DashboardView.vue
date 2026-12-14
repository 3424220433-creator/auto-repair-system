<template>
  <div>
    <section class="welcome-panel">
      <div>
        <p class="eyebrow light">{{ $t('REVLINE  /  驰修') }}</p>
        <h1>{{ $t('{0}，{1}', [greeting, auth.user?.realName || auth.user?.username]) }}</h1>
        <p>{{ today }}</p>
      </div>
    </section>

    <section v-if="canViewDashboard" class="insights-block">
      <div class="section-heading">
        <div>
          <p class="eyebrow">{{ $t('门店运营') }}</p>
          <h2>{{ $t('运营数据概览') }}</h2>
        </div>
        <div class="insight-actions">
          <span v-if="generatedAt" class="muted">{{ $t('数据生成于') }} {{ generatedAt }}</span>
          <button class="link-button" type="button" :disabled="summaryLoading" @click="loadSummary">
            {{ $t('刷新') }}
          </button>
        </div>
      </div>
      <DataState :loading="summaryLoading" :error="summaryError" :empty="false" @retry="loadSummary" />
      <template v-if="!summaryLoading && !summaryError && summary">
        <div class="stat-grid">
          <article v-for="card in statCards" :key="card.label" class="card stat-card">
            <div class="stat-label"><LineIcon :name="card.icon" />{{ card.label }}</div>
            <strong>{{ card.value }}</strong>
            <span>{{ card.hint }}</span>
          </article>
        </div>
        <div class="dashboard-grid">
          <div class="card">
            <div class="section-heading">
              <div>
                <p class="eyebrow">{{ $t('状态统计') }}</p>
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
                <p class="eyebrow">{{ $t('任务分配') }}</p>
                <h2>{{ $t('技师工作量') }}</h2>
              </div>
            </div>
            <div v-if="workload.length" class="workload-list">
              <div v-for="row in workload" :key="row.technicianId" class="workload-row">
                <div>
                  <strong>{{ row.technicianName }}</strong
                  ><span>{{ $t('进行中') }} {{ row.activeCount }} {{ $t('· 累计') }} {{ row.totalCount }}</span>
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
              <p class="eyebrow">{{ $t('库存预警') }}</p>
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
      </template>
    </section>

    <section class="dashboard-grid">
      <div class="card dashboard-main">
        <div class="section-heading">
          <div>
            <p class="eyebrow">{{ $t('快捷访问') }}</p>
            <h2>{{ $t('业务入口') }}</h2>
          </div>
        </div>
        <div class="quick-grid">
          <RouterLink v-for="item in shortcuts" :key="item.path" :to="item.path" class="quick-card">
            <span class="quick-symbol"><LineIcon :name="item.path" /></span>
            <div>
              <strong>{{ message(item.title) }}</strong>
              <p>{{ message(item.description) }}</p>
            </div>
            <LineIcon class="arrow" name="arrow" />
          </RouterLink>
        </div>
        <div v-if="!shortcuts.length" class="state-panel">
          {{ $t('当前账号没有可访问的业务模块，请联系管理员配置权限。') }}
        </div>
      </div>
      <aside class="card profile-card">
        <p class="eyebrow">{{ $t('当前身份') }}</p>
        <h2>{{ $t('当前用户权限') }}</h2>
        <dl class="profile-list">
          <div>
            <dt>{{ $t('登录账号') }}</dt>
            <dd>{{ auth.user?.username }}</dd>
          </div>
          <div>
            <dt>{{ $t('用户编号') }}</dt>
            <dd>#{{ auth.user?.id }}</dd>
          </div>
          <div>
            <dt>{{ $t('角色') }}</dt>
            <dd>{{ rolesLabel(auth.user?.roles) || $t('未分配') }}</dd>
          </div>
        </dl>
        <div class="permission-box">
          <strong>{{ $t('已授予') }} {{ auth.user?.permissions?.length || 0 }} {{ $t('项权限') }}</strong>
          <div class="permission-tags">
            <span v-for="permission in auth.user?.permissions" :key="permission">{{ permission }}</span>
          </div>
        </div>
        <p class="fine-print">{{ $t('页面操作按权限展示，最终鉴权由后端执行。') }}</p>
      </aside>
    </section>
    <section class="card process-card">
      <div class="section-heading">
        <div>
          <p class="eyebrow">{{ $t('流程指南') }}</p>
          <h2>{{ $t('标准维修流程') }}</h2>
        </div>
        <span class="muted">{{ $t('状态以实际工单为准') }}</span>
      </div>
      <div class="process-line">
        <div v-for="(step, index) in steps" :key="step.title">
          <span>{{ String(index + 1).padStart(2, '0') }}</span
          ><strong>{{ message(step.title) }}</strong>
          <p>{{ message(step.text) }}</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { rolesLabel, tr, message, locale } from '../i18n.js'

import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { auth } from '../store/auth.js'
import { get } from '../api/client.js'
import { dateTime, money, statusLabel, workOrderStatus } from '../utils/format.js'
import LineIcon from '../components/LineIcon.vue'

import DataState from '../components/DataState.vue'

const allShortcuts = [
  { path: '/vehicles', title: '车辆管理', description: '维护车辆档案与里程信息', permission: 'vehicle:read' },
  { path: '/appointments', title: '预约管理', description: '创建、受理并转化维修预约', permission: 'appointment:read' },
  { path: '/work-orders', title: '维修工单', description: '跟踪接车、报价、维修和交车', permission: 'work-order:read' },
  { path: '/requisitions', title: '领料管理', description: '申请配件、发料与退料', permission: 'requisition:read' },
  { path: '/quality', title: '质检管理', description: '记录维修质量检查结果', permission: 'quality:read' },
  { path: '/settlements', title: '结算管理', description: '生成结算单并登记收款', permission: 'settlement:read' },
  { path: '/parts', title: '配件档案', description: '管理配件价格、库存与入库', permission: 'part:read' },
  { path: '/inventory', title: '库存流水', description: '追溯每一次库存数量变化', permission: 'inventory:read' },
  { path: '/users', title: '用户管理', description: '维护用户资料、状态及角色', permission: 'user:read' },
  { path: '/roles', title: '角色权限', description: '配置角色与后端权限点', permission: 'role:read' },
  { path: '/audit-logs', title: '审计日志', description: '追溯登录与核心业务操作记录', permission: 'audit-log:read' },
]
const steps = [
  { title: '预约与接车', text: '车主预约，服务顾问受理后转为工单并确认接车。' },
  { title: '检测与报价', text: '记录检测结果和维修项目，车主确认报价。' },
  { title: '维修与领料', text: '技师记录维修过程，按需申请配件并提交质检。' },
  { title: '质检与交付', text: '质检通过后生成结算、完成收款，最后交车。' },
]
const summary = ref(null)
const summaryLoading = ref(false)
const summaryError = ref('')
const shortcuts = computed(() => {
  const list = allShortcuts.filter((item) => auth.can(item.permission))
  const priority = ['/vehicles', '/appointments', '/work-orders', '/settlements']
  return auth.hasRole('OWNER') ? list.sort((a, b) => rank(a) - rank(b)) : list
  function rank(item) {
    const i = priority.indexOf(item.path)
    return i < 0 ? priority.length : i
  }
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
    { icon: '/work-orders', label: tr('进行中工单'), value: activeOrderCount.value, hint: tr('不含已交车与已取消') },
    { icon: '/appointments', label: tr('待处理预约'), value: data.pendingAppointments, hint: tr('等待服务顾问受理') },
    {
      icon: '/settlements',
      label: tr('本月结算收入'),
      value: money(data.monthlySettlementIncomeCents),
      hint: tr('本月已收款结算合计'),
    },
    { icon: '/parts', label: tr('低库存配件'), value: data.lowStockCount, hint: tr('库存不高于安全库存') },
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
