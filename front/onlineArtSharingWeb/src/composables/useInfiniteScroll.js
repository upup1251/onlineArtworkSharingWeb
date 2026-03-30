import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'

/**
 * 作用：处理useInfiniteScroll相关逻辑。
 * 输入：onReachBottom；options。
 * 输出：无返回值或对应处理结果。
 */
export function useInfiniteScroll(onReachBottom, options = {}) {
  const sentinelRef = ref(null)
  const threshold = Number.parseInt(options.rootMargin || options.threshold || '1200', 10) || 1200
  const getRoot = typeof options.getRoot === 'function'
    ? options.getRoot
    : () => document.querySelector('.app-main')
  let boundScrollHost = null
  let debounceTimer = null

  /**
   * 作用：清空debounce。
   * 输入：无。
   * 输出：无返回值或对应处理结果。
   */
  function clearDebounce() {
    if (debounceTimer) {
      window.clearTimeout(debounceTimer)
      debounceTimer = null
    }
  }

  /**
   * 作用：处理isNearSentinel相关逻辑。
   * 输入：无。
   * 输出：布尔判断结果。
   */
  function isNearSentinel() {
    const root = getRoot()
    const sentinel = sentinelRef.value
    if (!root || !sentinel) return false

    const rootRect = root.getBoundingClientRect()
    const sentinelRect = sentinel.getBoundingClientRect()
    return sentinelRect.top - rootRect.bottom <= threshold
  }

  /**
   * 作用：处理checkAndTrigger相关逻辑。
   * 输入：无。
   * 输出：无返回值或对应处理结果。
   */
  function checkAndTrigger() {
    clearDebounce()
    debounceTimer = window.setTimeout(() => {
      if (isNearSentinel()) {
        onReachBottom()
      }
      debounceTimer = null
    }, 120)
  }

  /**
   * 作用：处理bindScrollHost相关逻辑。
   * 输入：无。
   * 输出：无返回值或对应处理结果。
   */
  function bindScrollHost() {
    const nextHost = getRoot()
    if (!nextHost || boundScrollHost === nextHost) return

    if (boundScrollHost) {
      boundScrollHost.removeEventListener('scroll', checkAndTrigger)
    }

    boundScrollHost = nextHost
    boundScrollHost.addEventListener('scroll', checkAndTrigger, { passive: true })
    checkAndTrigger()
  }

  onMounted(async () => {
    await nextTick()
    bindScrollHost()
    window.addEventListener('resize', checkAndTrigger, { passive: true })
  })

  onBeforeUnmount(() => {
    clearDebounce()
    if (boundScrollHost) {
      boundScrollHost.removeEventListener('scroll', checkAndTrigger)
      boundScrollHost = null
    }
    window.removeEventListener('resize', checkAndTrigger)
  })

  watch(sentinelRef, async () => {
    await nextTick()
    bindScrollHost()
    checkAndTrigger()
  })

  return {
    sentinelRef
  }
}
