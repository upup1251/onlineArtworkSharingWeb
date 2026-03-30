/**
 * 作用：解析date。
 * 输入：value。
 * 输出：无返回值或对应处理结果。
 */
function parseDate(value) {
  if (!value) return null
  const date = value instanceof Date ? value : new Date(value)
  return Number.isNaN(date.getTime()) ? null : date
}

/**
 * 作用：处理pad相关逻辑。
 * 输入：value。
 * 输出：无返回值或对应处理结果。
 */
function pad(value) {
  return String(value).padStart(2, '0')
}

/**
 * 作用：格式化relativedatetime。
 * 输入：value；fallback。
 * 输出：对应处理结果。
 */
export function formatRelativeDateTime(value, fallback = '近期') {
  const date = parseDate(value)
  if (!date) return fallback

  const now = new Date()
  const diff = Math.floor((now.getTime() - date.getTime()) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)}分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)}小时前`
  if (diff < 2592000) return `${Math.floor(diff / 86400)}天前`

  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/**
 * 作用：格式化dateonly。
 * 输入：value；fallback。
 * 输出：对应处理结果。
 */
export function formatDateOnly(value, fallback = '未知时间') {
  const date = parseDate(value)
  if (!date) return fallback
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/**
 * 作用：格式化datetime。
 * 输入：value；fallback。
 * 输出：对应处理结果。
 */
export function formatDateTime(value, fallback = '未知时间') {
  const date = parseDate(value)
  if (!date) return fallback
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

/**
 * 作用：格式化monthdaytime。
 * 输入：value；fallback。
 * 输出：对应处理结果。
 */
export function formatMonthDayTime(value, fallback = '') {
  const date = parseDate(value)
  if (!date) return fallback
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

/**
 * 作用：格式化timeonly。
 * 输入：value；fallback。
 * 输出：对应处理结果。
 */
export function formatTimeOnly(value, fallback = '') {
  const date = parseDate(value)
  if (!date) return fallback
  return `${pad(date.getHours())}:${pad(date.getMinutes())}`
}
