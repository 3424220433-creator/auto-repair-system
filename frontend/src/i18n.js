import { createI18n } from 'vue-i18n'
import { watchEffect } from 'vue'
import copy from './messages.json'
import { localizeStatusCodes, statusLabel } from './utils/statuses.js'

// Chinese source text is the stable key for the existing service vocabulary.
const key = 'revline.locale'
let initial = 'en'
try {
  if (localStorage.getItem(key) === 'zh') initial = 'zh'
} catch {
  /* private storage */
}
// Keep translation keys stable. Only change punctuation in Chinese display copy.
function chineseCopy(text) {
  return text.replace(/。+(?=\s|$)/g, '').replaceAll('。', '，')
}
export const i18n = createI18n({
  legacy: false,
  locale: initial,
  fallbackLocale: 'zh',
  messageResolver: (bundle, id) => (Object.hasOwn(bundle, id) ? bundle[id] : null),
  messages: { en: copy, zh: Object.fromEntries(Object.keys(copy).map((id) => [id, chineseCopy(id)])) },
})
export const { locale, t: tr } = i18n.global
watchEffect(() => {
  document.documentElement.lang = locale.value === 'en' ? 'en' : 'zh-CN'
  try {
    localStorage.setItem(key, locale.value)
  } catch {
    /* session only */
  }
})
const roles = {
  ADMIN: '系统管理员',
  OWNER: '车主',
  ADVISOR: '服务顾问',
  TECHNICIAN: '维修技师',
  PARTS_MANAGER: '配件管理员',
  INSPECTOR: '质检员',
  CASHIER: '结算员',
}
export function rolesLabel(codes) {
  return codes?.map((code) => (Object.hasOwn(roles, code) ? tr(roles[code]) : code)).join(' / ')
}

// Restrict interpolation to the server's known templates. Keep IDs and user remarks verbatim.
const patterns = Object.keys(copy)
  .filter(
    (id) =>
      /^(工单 |领料单 |配件 |AI 服务响应|调用 AI 服务|(?:预约|工单|领料单)当前状态为)/.test(id) && id.includes('{0}'),
  )
  .map((id) => [id, new RegExp('^' + id.replace(/\{\d\}/g, '([\\s\\S]*?)') + '$')])
export function displayCopy(text) {
  if (typeof text !== 'string') return text
  return locale.value === 'zh' ? chineseCopy(localizeStatusCodes(text, 'zh')) : localizeStatusCodes(text, 'en')
}

function isStatusTemplate(id) {
  return id.includes('当前状态为')
}

export function noticeText(value) {
  for (const [key, pattern] of patterns) {
    const match = pattern.exec(value)
    if (!match) continue
    const args = match.slice(1).map((arg) => {
      if (!isStatusTemplate(key)) return arg
      return statusLabel(arg.trim(), locale.value === 'zh' ? 'zh' : 'en', key) || arg
    })
    return locale.value === 'zh' ? chineseCopy(tr(key, args)) : tr(key, args)
  }
  return displayCopy(value)
}
export function message(value) {
  if (typeof value !== 'string') return value
  if (locale.value === 'zh') return chineseCopy(localizeStatusCodes(value, 'zh'))
  if (Object.hasOwn(copy, value)) return tr(value)
  if (/^\w+: /.test(value)) {
    return value
      .split('; ')
      .map((part) => {
        const detail = part.slice(part.indexOf(': ') + 2)
        return Object.hasOwn(copy, detail) ? tr(detail) : localizeStatusCodes(part, 'en')
      })
      .join(' ')
  }
  return noticeText(value)
}
