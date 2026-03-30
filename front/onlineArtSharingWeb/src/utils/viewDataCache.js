const userSummaryCache = new Map()
const artworkLikeStatusCache = new Map()
const artworkAuditReasonCache = new Map()

/**
 * 作用：处理cachePromise相关逻辑。
 * 输入：map；key；loader。
 * 输出：无返回值或对应处理结果。
 */
function cachePromise(map, key, loader) {
  if (key == null) return Promise.resolve(null)
  if (map.has(key)) return map.get(key)

  const promise = Promise.resolve()
    .then(loader)
    .catch(error => {
      map.delete(key)
      throw error
    })

  map.set(key, promise)
  return promise
}

/**
 * 作用：获取cached用户摘要。
 * 输入：api（接口实例）；userId（用户ID）。
 * 输出：对应处理结果。
 */
export function getCachedUserSummary(api, userId) {
  if (!userId) return Promise.resolve(null)
  return cachePromise(userSummaryCache, userId, async () => {
    const res = await api.get(`/users/${userId}`)
    return {
      id: userId,
      username: res.data.username,
      avatar: res.data.avatar
    }
  })
}

/**
 * 作用：预热用户summaries。
 * 输入：api（接口实例）；userIds。
 * 输出：无返回值或对应处理结果。
 */
export async function primeUserSummaries(api, userIds) {
  const ids = [...new Set((userIds || []).filter(id => id != null && id !== 0))]
  const missingIds = ids.filter(id => !userSummaryCache.has(id))
  if (!missingIds.length) return

  const res = await api.get('/users/batch/summary', {
    params: {
      ids: missingIds.join(',')
    }
  })
  const users = Array.isArray(res.data?.data) ? res.data.data : []
  const userMap = new Map(users.map(user => [user.id, user]))

  missingIds.forEach(id => {
    const user = userMap.get(id)
    userSummaryCache.set(id, Promise.resolve(user ? {
      id,
      username: user.username,
      avatar: user.avatar
    } : null))
  })
}

/**
 * 作用：获取cached作品点赞状态。
 * 输入：api（接口实例）；artworkId（作品ID）。
 * 输出：对应处理结果。
 */
export function getCachedArtworkLikeStatus(api, artworkId) {
  if (!artworkId) return Promise.resolve(false)
  return cachePromise(artworkLikeStatusCache, artworkId, async () => {
    const res = await api.get(`/artworks/like/${artworkId}`)
    return Boolean(res.data.data)
  })
}

/**
 * 作用：预热作品点赞statuses。
 * 输入：api（接口实例）；artworkIds。
 * 输出：无返回值或对应处理结果。
 */
export async function primeArtworkLikeStatuses(api, artworkIds) {
  const ids = [...new Set((artworkIds || []).filter(id => id != null && id !== 0))]
  const missingIds = ids.filter(id => !artworkLikeStatusCache.has(id))
  if (!missingIds.length) return

  const res = await api.get('/artworks/like/batch', {
    params: {
      ids: missingIds.join(',')
    }
  })
  const likeMap = res.data?.data || {}

  missingIds.forEach(id => {
    artworkLikeStatusCache.set(id, Promise.resolve(Boolean(likeMap[id])))
  })
}

/**
 * 作用：处理setCachedArtworkLikeStatus相关逻辑。
 * 输入：artworkId（作品ID）；liked。
 * 输出：无返回值或对应处理结果。
 */
export function setCachedArtworkLikeStatus(artworkId, liked) {
  if (!artworkId) return
  artworkLikeStatusCache.set(artworkId, Promise.resolve(Boolean(liked)))
}

/**
 * 作用：获取cached作品最新审核原因。
 * 输入：api（接口实例）；artworkId（作品ID）。
 * 输出：对应处理结果。
 */
export function getCachedArtworkLatestAuditReason(api, artworkId) {
  if (!artworkId) return Promise.resolve('')
  return cachePromise(artworkAuditReasonCache, artworkId, async () => {
    const res = await api.get(`/auditLog/artwork/${artworkId}/latest`)
    return res.data.data?.reason || ''
  })
}

/**
 * 作用：预热作品最新审核reasons。
 * 输入：api（接口实例）；artworkIds。
 * 输出：无返回值或对应处理结果。
 */
export async function primeArtworkLatestAuditReasons(api, artworkIds) {
  const ids = [...new Set((artworkIds || []).filter(id => id != null && id !== 0))]
  const missingIds = ids.filter(id => !artworkAuditReasonCache.has(id))
  if (!missingIds.length) return

  const res = await api.get('/auditLog/artwork/latest/batch', {
    params: {
      artworkIds: missingIds.join(',')
    }
  })
  const reasonMap = res.data?.data || {}

  missingIds.forEach(id => {
    artworkAuditReasonCache.set(id, Promise.resolve(reasonMap[id] || ''))
  })
}

/**
 * 作用：清空cached作品最新审核原因。
 * 输入：artworkId（作品ID）。
 * 输出：无返回值或对应处理结果。
 */
export function clearCachedArtworkLatestAuditReason(artworkId) {
  if (!artworkId) return
  artworkAuditReasonCache.delete(artworkId)
}
