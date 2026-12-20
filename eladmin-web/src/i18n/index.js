import { createI18n } from 'vue-i18n'
import elZhCn from 'element-plus/es/locale/lang/zh-cn'
import elEn from 'element-plus/es/locale/lang/en'
import zhCN from './locales/zh-CN.json'
import enUS from './locales/en-US.json'
// English for texts stored in the database by the seed script (department, job, role names…)
import valuesEnUS from './locales/values.en-US.json'

const STORAGE_KEY = 'language'

export const LANGUAGES = [
  { value: 'zh-CN', label: '简体中文', element: elZhCn },
  { value: 'en-US', label: 'English', element: elEn }
]

const messages = { 'zh-CN': zhCN, 'en-US': enUS }

function detectLocale() {
  const saved = localStorage.getItem(STORAGE_KEY)
  if (saved && messages[saved]) return saved
  const nav = (navigator.language || '').toLowerCase()
  return nav.startsWith('zh') ? 'zh-CN' : 'en-US'
}

const locale = detectLocale()
document.documentElement.lang = locale

export const i18n = createI18n({
  legacy: false,
  globalInjection: true,
  locale,
  fallbackLocale: 'zh-CN',
  messages,
  missingWarn: false,
  fallbackWarn: false,
  warnHtmlMessage: false
})

/**
 * Translate outside of components (stores, utils, option objects).
 * Switching language reloads the page, so values computed at module load stay correct.
 */
export function t(...args) {
  return i18n.global.t(...args)
}

/** Translate when the key exists, otherwise return the fallback (used for data coming from the server). */
export function tOr(key, fallback) {
  return i18n.global.te(key) ? i18n.global.t(key) : fallback
}

export function getLocale() {
  return locale
}

export function getElementLocale() {
  return (LANGUAGES.find(l => l.value === locale) || LANGUAGES[0]).element
}

export function isZh() {
  return locale === 'zh-CN'
}

export function setLocale(lang) {
  if (!messages[lang] || lang === locale) return
  localStorage.setItem(STORAGE_KEY, lang)
  // reload so module-level texts, Element Plus locale and server-translated menus all switch together
  window.location.reload()
}

const SERVER_TEXT_RULES = [
  [/不足1分钟/g, '< 1 min'],
  [/未限制/g, 'Unlimited'],
  [/(\d+)\s*个物理CPU/g, '$1 physical CPU(s)'],
  [/(\d+)\s*个物理核心/g, '$1 physical core(s)'],
  [/(\d+)\s*个逻辑CPU/g, '$1 logical CPU(s)'],
  [/(\d+)\s*天/g, '$1d '],
  [/(\d+)\s*小时/g, '$1h '],
  [/(\d+)\s*毫秒/g, '$1ms '],
  [/(\d+)\s*分钟?/g, '$1min '],
  [/(\d+)\s*秒/g, '$1s ']
]

/**
 * Localize values the server formats in Chinese inside shared, cached snapshots
 * (uptime durations, "unlimited", CPU counts) such as the server and cache monitors.
 */
export function localizeServerText(value) {
  if (typeof value !== 'string' || locale === 'zh-CN' || !/[\u4e00-\u9fff]/.test(value)) return value
  let out = value
  for (const [re, rep] of SERVER_TEXT_RULES) out = out.replace(re, rep)
  return out.replace(/\s{2,}/g, ' ').trim()
}

/** Deeply apply {@link localizeServerText} to every string of a response object. */
export function localizeServerData(data) {
  if (locale === 'zh-CN' || data == null) return data
  if (typeof data === 'string') return localizeServerText(data)
  if (Array.isArray(data)) return data.map(localizeServerData)
  if (typeof data === 'object') {
    const out = {}
    for (const [k, v] of Object.entries(data)) out[k] = localizeServerData(v)
    return out
  }
  return data
}

/**
 * Translate a text stored in the database when it is a known seed value; anything else
 * (user input) is shown as stored. Use it for display only, never for values bound to forms.
 */
export function tv(text) {
  if (text == null || isZh()) {
    return text
  }
  const value = valuesEnUS[text]
  return value === undefined ? text : value
}

/** el-table-column formatter that shows a stored value through tv(). */
export function tvCell(row, column, cellValue) {
  return tv(cellValue)
}
