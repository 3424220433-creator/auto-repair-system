import { computed } from 'vue'
import { auth } from '../store/auth.js'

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

const groups = [
  { label: '客户服务', paths: ['/vehicles', '/appointments', '/work-orders'] },
  { label: '维修协同', paths: ['/requisitions', '/quality', '/settlements'] },
  { label: '配件库存', paths: ['/parts', '/inventory'] },
  { label: '系统管理', paths: ['/users', '/roles', '/audit-logs'] },
]

export const shortcuts = computed(() => allShortcuts.filter((item) => auth.can(item.permission)))
export const visibleGroups = computed(() =>
  groups
    .map(({ label, paths }) => ({
      label,
      items: shortcuts.value.filter((item) => paths.includes(item.path)),
    }))
    .filter((group) => group.items.length),
)
