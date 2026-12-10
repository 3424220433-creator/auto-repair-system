<template>
  <div>
    <section class="welcome-panel">
      <div><p class="eyebrow light">OPERATIONS OVERVIEW</p><h1>{{ greeting }}，{{ auth.user?.realName }}</h1><p>当前以 {{ auth.user?.roles?.join('、') }} 身份登录。这里汇集了您可以访问的业务入口。</p></div>
      <span class="welcome-index">{{ today }}</span>
    </section>
    <section class="dashboard-grid">
      <div class="card dashboard-main">
        <div class="section-heading"><div><p class="eyebrow">QUICK ACCESS</p><h2>业务入口</h2></div></div>
        <div class="quick-grid">
          <RouterLink v-for="item in shortcuts" :key="item.path" :to="item.path" class="quick-card">
            <span class="quick-symbol">{{ item.symbol }}</span><div><strong>{{ item.title }}</strong><p>{{ item.description }}</p></div><span class="arrow">→</span>
          </RouterLink>
        </div>
        <div v-if="!shortcuts.length" class="state-panel">当前账号没有可访问的业务模块，请联系管理员配置权限。</div>
      </div>
      <aside class="card profile-card">
        <p class="eyebrow">CURRENT IDENTITY</p><h2>当前用户权限</h2>
        <dl class="profile-list"><div><dt>登录账号</dt><dd>{{ auth.user?.username }}</dd></div><div><dt>用户编号</dt><dd>#{{ auth.user?.id }}</dd></div><div><dt>角色</dt><dd>{{ auth.user?.roles?.join('、') || '未分配' }}</dd></div></dl>
        <div class="permission-box"><strong>已授予 {{ auth.user?.permissions?.length || 0 }} 项权限</strong><div class="permission-tags"><span v-for="permission in auth.user?.permissions" :key="permission">{{ permission }}</span></div></div>
        <p class="fine-print">页面操作按权限展示，最终鉴权由后端执行。</p>
      </aside>
    </section>
    <section class="card process-card">
      <div class="section-heading"><div><p class="eyebrow">SERVICE PROCESS</p><h2>标准维修流程</h2></div><span class="muted">状态以实际工单为准</span></div>
      <div class="process-line"><div v-for="(step, index) in steps" :key="step.title"><span>{{ String(index + 1).padStart(2, '0') }}</span><strong>{{ step.title }}</strong><p>{{ step.text }}</p></div></div>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { auth } from '../store/auth.js'

const allShortcuts = [
  { path: '/vehicles', title: '车辆管理', symbol: '车', description: '维护车辆档案与里程信息', permission: 'vehicle:read' },
  { path: '/appointments', title: '预约管理', symbol: '约', description: '创建、受理并转化维修预约', permission: 'appointment:read' },
  { path: '/work-orders', title: '维修工单', symbol: '修', description: '跟踪接车、报价、维修和交车', permission: 'work-order:read' },
  { path: '/requisitions', title: '领料管理', symbol: '领', description: '申请配件、发料与退料', permission: 'requisition:read' },
  { path: '/quality', title: '质检管理', symbol: '检', description: '记录维修质量检查结果', permission: 'quality:read' },
  { path: '/settlements', title: '结算管理', symbol: '结', description: '生成结算单并登记收款', permission: 'settlement:read' },
  { path: '/parts', title: '配件档案', symbol: '件', description: '管理配件价格、库存与入库', permission: 'part:read' },
  { path: '/inventory', title: '库存流水', symbol: '库', description: '追溯每一次库存数量变化', permission: 'inventory:read' },
  { path: '/users', title: '用户管理', symbol: '用', description: '维护用户资料、状态及角色', permission: 'user:read' },
  { path: '/roles', title: '角色权限', symbol: '权', description: '配置角色与后端权限点', permission: 'role:read' },
  { path: '/audit-logs', title: '审计日志', symbol: '审', description: '追溯登录与核心业务操作记录', permission: 'audit-log:read' },
]
const steps = [
  { title: '预约与接车', text: '车主预约，服务顾问受理后转为工单并确认接车。' },
  { title: '检测与报价', text: '记录检测结果和维修项目，车主确认报价。' },
  { title: '维修与领料', text: '技师记录维修过程，按需申请配件并提交质检。' },
  { title: '质检与交付', text: '质检通过后生成结算、完成收款，最后交车。' },
]
const shortcuts = computed(() => allShortcuts.filter((item) => auth.can(item.permission)))
const greeting = computed(() => { const hour = new Date().getHours(); return hour < 11 ? '早上好' : hour < 14 ? '中午好' : hour < 18 ? '下午好' : '晚上好' })
const today = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())
</script>
