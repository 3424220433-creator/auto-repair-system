// Server status codes are rendered inside messages such as
// "工单当前状态为 PENDING，不能执行该操作", so they need a localised label
// before the message reaches the UI.
export const statusLabels = {
  PENDING: { zh: '待受理', en: 'Pending' },
  ACCEPTED: { zh: '已受理', en: 'Accepted' },
  REJECTED: { zh: '已驳回', en: 'Rejected' },
  CANCELLED: { zh: '已取消', en: 'Cancelled' },
  CONVERTED: { zh: '已转工单', en: 'Converted' },
  PENDING_RECEPTION: { zh: '待接车', en: 'Awaiting reception' },
  INSPECTING: { zh: '检测中', en: 'Inspecting' },
  QUOTE_PENDING: { zh: '待车主确认报价', en: 'Awaiting owner approval' },
  REPAIRING: { zh: '维修中', en: 'Repairing' },
  QUALITY_PENDING: { zh: '待质检', en: 'Awaiting quality check' },
  SETTLEMENT_PENDING: { zh: '待结算', en: 'Awaiting settlement' },
  PENDING_DELIVERY: { zh: '待交车', en: 'Awaiting delivery' },
  DELIVERED: { zh: '已交车', en: 'Delivered' },
  ISSUED: { zh: '已发料', en: 'Issued' },
  PASSED: { zh: '质检通过', en: 'Passed' },
  FAILED: { zh: '质检驳回', en: 'Failed' },
  UNPAID: { zh: '待收款', en: 'Unpaid' },
  PAID: { zh: '已收款', en: 'Paid' },
  STOCK_IN: { zh: '入库', en: 'Stock in' },
  ISSUE: { zh: '发料出库', en: 'Issued out' },
  RETURN: { zh: '退料入库', en: 'Returned' },
  ACTIVE: { zh: '有效', en: 'Active' },
  USED: { zh: '已使用', en: 'Used' },
  EXPIRED: { zh: '已过期', en: 'Expired' },
  REVOKED: { zh: '已作废', en: 'Revoked' },
}

// The same code means different things per business object.
const contextLabels = {
  领料单: { PENDING: { zh: '待发料', en: 'Pending issue' } },
  工单: { PENDING: { zh: '待受理', en: 'Pending' } },
}

export function statusLabel(code, lang, context = '') {
  const prefix = Object.keys(contextLabels).find((name) => context.startsWith(name))
  const scoped = prefix ? contextLabels[prefix][code] : null
  const label = scoped || statusLabels[code]
  return label ? label[lang] : null
}

const codePattern = /\b[A-Z][A-Z_]{2,}\b/g

export function localizeStatusCodes(text, lang, context = '') {
  if (typeof text !== 'string') return text
  return text.replace(codePattern, (code) => statusLabel(code, lang, context) || code)
}
