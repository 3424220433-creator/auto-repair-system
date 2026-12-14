import { createI18n } from 'vue-i18n'
import { watchEffect } from 'vue'
import copy from './messages.json'

// Chinese source text is the stable key for the existing service vocabulary.
const key = 'revline.locale'
let initial = 'en'
try { if (localStorage.getItem(key) === 'zh') initial = 'zh' } catch { /* private storage */ }
export const i18n = createI18n({
  legacy: false, locale: initial, fallbackLocale: 'zh',
  messageResolver: (bundle, id) => Object.hasOwn(bundle, id) ? bundle[id] : null,
  messages: { en: copy, zh: Object.fromEntries(Object.keys(copy).map(id => [id, id])) }
})
export const { locale, t: tr } = i18n.global
watchEffect(() => {
  document.documentElement.lang = locale.value === 'en' ? 'en' : 'zh-CN'
  try { localStorage.setItem(key, locale.value) } catch { /* session only */ }
})
export function message(value) {
  return typeof value === 'string' && Object.hasOwn(copy, value) ? tr(value) : value
}
