export const JOB_STATUS = {
  PENDING_REVIEW: '待审核',
  PUBLISHED: '已发布',
  REJECTED: '已驳回',
  OFFLINE: '已下架'
}

export const APPLICATION_STATUS = {
  PENDING_REVIEW: '待审核',
  UNIT_APPROVED: '单位已同意',
  AWAIT_STUDENT_CONFIRM: '待确认录用',
  ACTIVE: '已录用',
  UNIT_REJECTED: '已被拒绝',
  CANCELLED: '已取消',
  APPEALING: '申诉中'
}

export const EMPLOYMENT_STATUS = {
  ACTIVE: '生效中',
  EXIT_PENDING: '退出申请中',
  EXITED: '已退出',
  COMPLETED: '已结束'
}

export const SETTLEMENT_TYPE = {
  HOURLY: '按小时',
  PER_SHIFT: '按班次'
}

export const WORK_INTENSITY = {
  LOW: '轻松',
  MEDIUM: '适中',
  HIGH: '较重'
}

const dict = (map, key) => map[key] || key || '-'

export const jobStatus = (s) => dict(JOB_STATUS, s)
export const appStatus = (s) => dict(APPLICATION_STATUS, s)
export const empStatus = (s) => dict(EMPLOYMENT_STATUS, s)
export const settleLabel = (s) => dict(SETTLEMENT_TYPE, s)
export const intensityLabel = (s) => dict(WORK_INTENSITY, s)

export const fmtMoney = (v) => Number(v || 0).toFixed(2)

export const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
