import { createRouter, createWebHistory } from 'vue-router'
import { auth } from '../store/auth.js'

const login = () => import('../views/LoginView.vue')
const routes = [
  {
    path: '/',
    component: () => import('../views/SiteView.vue'),
    meta: { public: true, title: '汽车养护' },
    children: [
      { path: '', component: login },
      { path: 'login', component: login, meta: { account: 'login', title: '登录' } },
      {
        path: 'register',
        component: () => import('../views/RegisterView.vue'),
        meta: { account: 'register', title: '注册车主账号' },
      },
    ],
  },
  { path: '/dashboard', component: () => import('../views/DashboardView.vue'), meta: { title: '工作台' } },
  { path: '/profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心' } },
  {
    path: '/vehicles',
    component: () => import('../views/VehiclesView.vue'),
    meta: { title: '车辆管理', permission: 'vehicle:read' },
  },
  {
    path: '/appointments',
    component: () => import('../views/AppointmentsView.vue'),
    meta: { title: '预约管理', permission: 'appointment:read' },
  },
  {
    path: '/work-orders',
    component: () => import('../views/WorkOrdersView.vue'),
    meta: { title: '维修工单', permission: 'work-order:read' },
  },
  {
    path: '/work-orders/:id',
    component: () => import('../views/WorkOrderDetailView.vue'),
    meta: { title: '工单详情', permission: 'work-order:read' },
  },
  {
    path: '/parts',
    component: () => import('../views/PartsView.vue'),
    meta: { title: '配件管理', permission: 'part:read' },
  },
  {
    path: '/inventory',
    component: () => import('../views/InventoryView.vue'),
    meta: { title: '库存流水', permission: 'inventory:read' },
  },
  {
    path: '/requisitions',
    component: () => import('../views/RequisitionsView.vue'),
    meta: { title: '领料管理', permission: 'requisition:read' },
  },
  {
    path: '/quality',
    component: () => import('../views/QualityView.vue'),
    meta: { title: '质检管理', permission: 'quality:read' },
  },
  {
    path: '/settlements',
    component: () => import('../views/SettlementsView.vue'),
    meta: { title: '结算管理', permission: 'settlement:read' },
  },
  {
    path: '/users',
    component: () => import('../views/UsersView.vue'),
    meta: { title: '用户管理', permission: 'user:read' },
  },
  {
    path: '/roles',
    component: () => import('../views/RolesView.vue'),
    meta: { title: '角色权限', permission: 'role:read' },
  },
  {
    path: '/audit-logs',
    component: () => import('../views/AuditLogsView.vue'),
    meta: { title: '审计日志', permission: 'audit-log:read' },
  },
  { path: '/403', component: () => import('../views/ForbiddenView.vue'), meta: { title: '无权访问' } },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, saved) {
    if (to.meta.account) {
      const animate = from.meta.public && !matchMedia('(prefers-reduced-motion: reduce)').matches
      const el = document.getElementById('account')
      if (!el) return false
      el.focus({ preventScroll: true })
      return { el, behavior: animate ? 'smooth' : 'instant' }
    }
    if (to.meta.public && from.meta.public) return saved || false
    return saved || { top: 0 }
  },
})

// Resume only an existing, protected application route.
export function afterLogin(value) {
  if (typeof value !== 'string' || !/^\/(?![\/\\])/.test(value)) return '/dashboard'
  const target = router.resolve(value)
  return target.matched.length && !target.meta.public && !target.matched.at(-1).redirect ? value : '/dashboard'
}
router.beforeEach((to) => {
  if (to.meta.public) {
    if (auth.token && to.meta.account) return afterLogin(to.query.redirect)
    return true
  }
  if (!auth.token) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.permission && !auth.can(to.meta.permission)) return '/403'
  return true
})

export default router
