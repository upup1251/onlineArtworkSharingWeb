const AVATAR_BASE_URL = 'http://localhost:8080/avatar/'
const DEFAULT_AVATAR = `${AVATAR_BASE_URL}default.png`

/**
 * 作用：解析并获取头像url。
 * 输入：avatar。
 * 输出：对应处理结果。
 */
export function resolveAvatarUrl(avatar) {
  if (!avatar) {
    return DEFAULT_AVATAR
  }

  if (avatar.startsWith('http://') || avatar.startsWith('https://') || avatar.startsWith('data:')) {
    return avatar
  }

  return `${AVATAR_BASE_URL}${avatar}`
}

/**
 * 作用：获取默认头像url。
 * 输入：无。
 * 输出：对应处理结果。
 */
export function getDefaultAvatarUrl() {
  return DEFAULT_AVATAR
}

/**
 * 作用：应用默认头像。
 * 输入：event（事件对象）。
 * 输出：无返回值或对应处理结果。
 */
export function applyDefaultAvatar(event) {
  const target = event?.target
  if (!target) return
  if (target.dataset?.avatarFallbackApplied === 'true') return
  target.dataset.avatarFallbackApplied = 'true'
  target.src = DEFAULT_AVATAR
}
