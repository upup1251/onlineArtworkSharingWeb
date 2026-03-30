/**
 * 作用：获取stored用户。
 * 输入：无。
 * 输出：对应处理结果。
 */
export function getStoredUser() {
  try {
    const raw = localStorage.getItem('user')
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

/**
 * 作用：处理isStoredUserBanned相关逻辑。
 * 输入：无。
 * 输出：布尔判断结果。
 */
export function isStoredUserBanned() {
  return Number(getStoredUser()?.status) === 1
}
