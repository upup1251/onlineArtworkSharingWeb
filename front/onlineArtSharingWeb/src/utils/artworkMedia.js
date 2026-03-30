const ARTWORK_PLACEHOLDER_URL = '/default.png'

const displayUrlCache = new Map()
const aspectRatioCache = new Map()

/**
 * 作用：解析并获取作品image预览url。
 * 输入：resourceId（资源ID）；mode（模式）。
 * 输出：对应处理结果。
 */
export function resolveArtworkImagePreviewUrl(resourceId, mode = 'detail') {
  if (!resourceId) {
    return ARTWORK_PLACEHOLDER_URL
  }
  return `http://localhost:8080/artworks/resources/preview/${resourceId}?mode=${mode}`
}

/**
 * 作用：解析并获取作品原始资源url。
 * 输入：resourceId（资源ID）。
 * 输出：对应处理结果。
 */
export function resolveArtworkRawResourceUrl(resourceId) {
  if (!resourceId) {
    return ARTWORK_PLACEHOLDER_URL
  }
  return `http://localhost:8080/artworks/resources/raw/${resourceId}`
}

/**
 * 作用：解析并获取作品videoposterurl。
 * 输入：resourceId（资源ID）；mode（模式）。
 * 输出：对应处理结果。
 */
export function resolveArtworkVideoPosterUrl(resourceId, mode = 'thumb') {
  if (!resourceId) {
    return ARTWORK_PLACEHOLDER_URL
  }
  return `http://localhost:8080/artworks/resources/preview/${resourceId}?mode=${mode}`
}

/**
 * 作用：解析并获取作品placeholderurl。
 * 输入：无。
 * 输出：对应处理结果。
 */
export function resolveArtworkPlaceholderUrl() {
  return ARTWORK_PLACEHOLDER_URL
}

/**
 * 作用：获取作品placeholderaspectratio。
 * 输入：无。
 * 输出：对应处理结果。
 */
export function getArtworkPlaceholderAspectRatio() {
  return 4 / 5
}

/**
 * 作用：处理isArtworkApprovedStatus相关逻辑。
 * 输入：status（状态值）。
 * 输出：布尔判断结果。
 */
export function isArtworkApprovedStatus(status) {
  return Number(status) === 2
}

export async function resolveArtworkResourceDisplayUrl(api, {
  resourceId,
  mediaType = 0,
  status = 2,
  mode = 'thumb'
} = {}) {
  if (!resourceId) {
    return resolveArtworkPlaceholderUrl()
  }

  const cacheKey = `${resourceId}:${mediaType}:${status}:${mode}`
  if (displayUrlCache.has(cacheKey)) {
    return displayUrlCache.get(cacheKey)
  }

  const isVideo = Number(mediaType) === 2
  const approved = isArtworkApprovedStatus(status)

  if (approved) {
    const directUrl = isVideo && mode === 'detail'
      ? resolveArtworkRawResourceUrl(resourceId)
      : resolveArtworkImagePreviewUrl(resourceId, mode)
    displayUrlCache.set(cacheKey, directUrl)
    return directUrl
  }

  const endpoint = isVideo && mode === 'detail'
    ? `/artworks/resources/raw/${resourceId}`
    : `/artworks/resources/preview/${resourceId}?mode=${mode}`
  const response = await api.get(endpoint, { responseType: 'blob' })
  const objectUrl = URL.createObjectURL(response.data)
  displayUrlCache.set(cacheKey, objectUrl)
  return objectUrl
}

/**
 * 作用：加载作品媒体aspectratio。
 * 输入：url（资源地址）；mediaType。
 * 输出：对应处理结果。
 */
export function loadArtworkMediaAspectRatio(url, mediaType = 0) {
  if (!url) {
    return Promise.resolve(getArtworkPlaceholderAspectRatio())
  }

  const cacheKey = `${mediaType}:${url}`
  if (aspectRatioCache.has(cacheKey)) {
    return Promise.resolve(aspectRatioCache.get(cacheKey))
  }

  if (Number(mediaType) === 2) {
    return new Promise((resolve) => {
      const video = document.createElement('video')
      /**
       * 作用：处理cleanup相关逻辑。
       * 输入：无。
       * 输出：无返回值或对应处理结果。
       */
      const cleanup = () => {
        video.removeAttribute('src')
        video.load?.()
      }
      video.preload = 'metadata'
      video.muted = true
      video.playsInline = true
      video.onloadedmetadata = () => {
        const width = Number(video.videoWidth) || 0
        const height = Number(video.videoHeight) || 0
        const ratio = width > 0 && height > 0 ? width / height : getArtworkPlaceholderAspectRatio()
        aspectRatioCache.set(cacheKey, ratio)
        cleanup()
        resolve(ratio)
      }
      video.onerror = () => {
        cleanup()
        const ratio = getArtworkPlaceholderAspectRatio()
        aspectRatioCache.set(cacheKey, ratio)
        resolve(ratio)
      }
      video.src = url
    })
  }

  return new Promise((resolve) => {
    const image = new Image()
    image.onload = () => {
      const width = Number(image.naturalWidth) || 0
      const height = Number(image.naturalHeight) || 0
      const ratio = width > 0 && height > 0 ? width / height : getArtworkPlaceholderAspectRatio()
      aspectRatioCache.set(cacheKey, ratio)
      resolve(ratio)
    }
    image.onerror = () => {
      const ratio = getArtworkPlaceholderAspectRatio()
      aspectRatioCache.set(cacheKey, ratio)
      resolve(ratio)
    }
    image.src = url
  })
}
