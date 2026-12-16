import { tr, message, locale } from '../i18n.js'
export const appointmentStatus = {
  PENDING: ['待受理', 'warning'],
  ACCEPTED: ['已受理', 'info'],
  REJECTED: ['已驳回', 'danger'],
  CANCELLED: ['已取消', 'neutral'],
  CONVERTED: ['已转工单', 'success'],
}

export const workOrderStatus = {
  PENDING_RECEPTION: ['待接车', 'warning'],
  INSPECTING: ['检测中', 'info'],
  QUOTE_PENDING: ['待车主确认报价', 'warning'],
  REPAIRING: ['维修中', 'info'],
  QUALITY_PENDING: ['待质检', 'warning'],
  SETTLEMENT_PENDING: ['待结算', 'warning'],
  PENDING_DELIVERY: ['待交车', 'info'],
  DELIVERED: ['已交车', 'success'],
  CANCELLED: ['已取消', 'neutral'],
}

export const requisitionStatus = {
  PENDING: ['待发料', 'warning'],
  ISSUED: ['已发料', 'success'],
  CANCELLED: ['已取消', 'neutral'],
}

export const qualityResult = {
  PASSED: ['质检通过', 'success'],
  FAILED: ['质检驳回', 'danger'],
}

export const settlementStatus = {
  UNPAID: ['待收款', 'warning'],
  PAID: ['已收款', 'success'],
}

export const inventoryType = {
  STOCK_IN: ['入库', 'success'],
  ISSUE: ['发料出库', 'danger'],
  RETURN: ['退料入库', 'info'],
}

export const paymentMethods = {
  CASH: '现金',
  CARD: '银行卡',
  WECHAT: '微信支付',
  ALIPAY: '支付宝',
}

export function statusLabel(map, value) {
  return message(map[value]?.[0]) || value || '—'
}

export function money(cents) {
  if (cents === null || cents === undefined) return '—'
  const value = Number(cents)
  if (!Number.isFinite(value)) return '—'
  const sign = value < 0 ? '-' : ''
  const absolute = Math.abs(Math.trunc(value))
  return `${sign}¥${Math.floor(absolute / 100).toLocaleString(locale.value === 'zh' ? 'zh-CN' : 'en-US')}.${String(absolute % 100).padStart(2, '0')}`
}

export function yuanToCents(value, label = tr('金额')) {
  const text = String(value ?? '').trim()
  if (!/^\d+(\.\d{1,2})?$/.test(text)) {
    throw new Error(tr('{0}须为不小于 0 的数字，最多两位小数', [label]))
  }
  const [yuan, decimal = ''] = text.split('.')
  return Number(yuan) * 100 + Number(decimal.padEnd(2, '0'))
}

export function centsToYuan(cents) {
  if (cents === null || cents === undefined) return ''
  const value = Math.trunc(Number(cents))
  return `${Math.floor(value / 100)}.${String(Math.abs(value) % 100).padStart(2, '0')}`
}

export function dateTime(value, seconds = false) {
  if (!value) return '—'
  return String(value)
    .replace('T', ' ')
    .slice(0, seconds ? 19 : 16)
}

export function inputDateTime(value) {
  return value ? String(value).slice(0, 16) : ''
}

export function localDateTime(value) {
  return value && value.length === 16 ? `${value}:00` : value
}

export function minAppointmentTime() {
  const date = new Date(Date.now() + 5 * 60 * 1000)
  const offset = date.getTimezoneOffset() * 60 * 1000
  return new Date(date.getTime() - offset).toISOString().slice(0, 16)
}

export function pageCount(total, size) {
  return Math.max(1, Math.ceil(Number(total || 0) / Number(size || 10)))
}

export function idNumber(value, label = 'ID') {
  const number = Number(value)
  if (!Number.isInteger(number) || number < 1) throw new Error(tr('请选择有效的{0}', [label]))
  return number
}

export const emptyPage = { records: [], total: 0, page: 1, size: 10 }
