/**
 * 作用：规范化作品状态。
 * 输入：status（状态值）。
 * 输出：对应处理结果。
 */
export function normalizeArtworkStatus(status) {
  if (typeof status === 'number') return status
  if (typeof status === 'string') {
    const statusMap = { DRAFT: 0, PENDING: 1, APPROVED: 2, REJECTED: 3 }
    return statusMap[status] ?? null
  }
  if (status && typeof status === 'object' && 'code' in status) {
    return status.code
  }
  return null
}

/**
 * 作用：处理isReportRemovedArtwork相关逻辑。
 * 输入：结构化参数。
 * 输出：布尔判断结果。
 */
export function isReportRemovedArtwork({ status, reportRemoved = false, reason = '' } = {}) {
  if (reportRemoved) return true
  if (normalizeArtworkStatus(status) !== 3) return false
  const normalizedReason = `${reason || ''}`.trim()
  if (!normalizedReason) return false
  return normalizedReason.includes('举报') || normalizedReason.includes('下架')
}

/**
 * 作用：获取作品owner状态meta。
 * 输入：结构化参数。
 * 输出：对应处理结果。
 */
export function getArtworkOwnerStatusMeta({ status, reportRemoved = false, reason = '' } = {}) {
  const normalizedStatus = normalizeArtworkStatus(status)

  if (normalizedStatus === 0) {
    return {
      code: 0,
      text: '草稿',
      className: 'is-draft',
      reasonLabel: ''
    }
  }

  if (normalizedStatus === 1) {
    return {
      code: 1,
      text: '待审核',
      className: 'is-pending',
      reasonLabel: ''
    }
  }

  if (normalizedStatus === 2) {
    return {
      code: 2,
      text: '已通过',
      className: 'is-approved',
      reasonLabel: ''
    }
  }

  if (normalizedStatus === 3) {
    const reportRemovedState = isReportRemovedArtwork({ status, reportRemoved, reason })
    return {
      code: 3,
      text: reportRemovedState ? '已下架' : '已驳回',
      className: 'is-rejected',
      reasonLabel: reportRemovedState ? '下架原因' : '驳回原因',
      noticeTitle: reportRemovedState ? '这件作品已被下架' : '这件作品审核未通过',
      noticeSubtitle: reportRemovedState
        ? '作品因举报处理被下架，你可以联系平台了解处理原因。'
        : '暂未提供具体驳回原因，你可以修改后重新提交。',
      canAppeal: true,
      reportRemoved: reportRemovedState
    }
  }

  return {
    code: null,
    text: '未知状态',
    className: 'is-draft',
    reasonLabel: ''
  }
}

/**
 * 作用：处理canAppealFromNotification相关逻辑。
 * 输入：notification。
 * 输出：布尔判断结果。
 */
export function canAppealFromNotification(notification) {
  if (Number(notification?.actionType) !== 5) return false
  const title = `${notification?.title || ''}`.trim()
  return title === '作品审核驳回' || title === '作品因举报处理被下架'
}

/**
 * 作用：获取作品审核状态meta。
 * 输入：status（状态值）。
 * 输出：对应处理结果。
 */
export function getArtworkAuditStatusMeta(status) {
  const normalizedStatus = normalizeArtworkStatus(status)

  if (normalizedStatus === 1) {
    return {
      code: 1,
      text: '待审核',
      className: 'is-pending',
      emptyText: '当前没有待审核作品'
    }
  }

  if (normalizedStatus === 2) {
    return {
      code: 2,
      text: '已通过',
      className: 'is-approved',
      emptyText: '当前没有已通过作品'
    }
  }

  if (normalizedStatus === 3) {
    return {
      code: 3,
      text: '已驳回',
      className: 'is-rejected',
      emptyText: '当前没有已驳回作品'
    }
  }

  return {
    code: normalizedStatus,
    text: '未知状态',
    className: '',
    emptyText: '当前没有相关作品'
  }
}
