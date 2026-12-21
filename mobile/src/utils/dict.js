export const JOB_STATUS = {
  PENDING_REVIEW: '待审核',
  PUBLISHED: '已发布',
  REJECTED: '已驳回',
  OFFLINE: '已下架'
}

export const APPLICATION_STATUS = {
  PENDING_REVIEW: '待审核',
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

export const ATTENDANCE_STATUS = {
  NORMAL: '正常',
  LATE: '迟到',
  EARLY_LEAVE: '早退',
  ABSENT: '缺勤',
  LEAVE_APPROVED: '请假'
}

export const LEAVE_TYPE = {
  SICK: '病假',
  PERSONAL: '事假',
  OTHER: '其他'
}

export const LEAVE_STATUS = {
  PENDING_REVIEW: '待审批',
  APPROVED: '已批准',
  REJECTED: '已驳回'
}

export const WORKHOUR_CONFIRM = {
  PENDING: '待确认',
  CONFIRMED: '已确认',
  DISPUTING: '申诉中'
}

export const COMMON_APPEAL_STATUS = {
  PENDING_REVIEW: '待处理',
  APPROVED: '已同意',
  REJECTED: '已驳回'
}

export const SALARY_STATUS = {
  PENDING_SUBMIT: '待提交',
  PENDING_ADMIN_REVIEW: '待管理员审核',
  APPROVED: '已审核待发放',
  PAID: '已发放',
  DISPUTING: '申诉中'
}

export const SALARY_CONFIRM = {
  UNCONFIRMED: '待确认',
  CONFIRMED: '已确认'
}

export const SALARY_APPEAL_TYPE = {
  TIMELINESS: '及时性',
  ACCURACY: '准确性'
}

export const EVALUATION_STATUS = {
  VALID: '有效',
  INVALID: '无效',
  UNDER_ARBITRATION: '仲裁中'
}

export const ARBITRATION_STATUS = {
  PENDING_REVIEW: '待审核',
  APPROVED: '通过',
  REJECTED: '驳回'
}

export const DISPUTE_STATUS = {
  PENDING: '待受理',
  PROCESSING: '处理中',
  RESOLVED: '已解决'
}

export const DISPUTE_TYPE = {
  WAGE_ARREARS: '工资拖欠',
  JOB_MISMATCH: '岗位不符',
  WORK_TIME_ABNORMAL: '工时异常',
  MALICIOUS_EVAL: '恶意评价',
  OTHER: '其他'
}

export const DISPUTE_RESOLUTION = {
  DEDUCT: '扣除保证金',
  UNFREEZE: '解冻保证金',
  REFUND: '退还保证金',
  NORMAL: '其他处理'
}
const RESOLUTION_ALIAS = { UNFROZEN: 'UNFREEZE', OTHER: 'NORMAL' }

const dict = (map, key) => map[key] || key || '-'

export const jobStatus = (s) => dict(JOB_STATUS, s)
export const appStatus = (s) => dict(APPLICATION_STATUS, s)
export const empStatus = (s) => dict(EMPLOYMENT_STATUS, s)
export const settleLabel = (s) => dict(SETTLEMENT_TYPE, s)
export const intensityLabel = (s) => dict(WORK_INTENSITY, s)
export const attStatus = (s) => dict(ATTENDANCE_STATUS, s)
export const leaveTypeLabel = (s) => dict(LEAVE_TYPE, s)
export const leaveStatus = (s) => dict(LEAVE_STATUS, s)
export const whStatus = (s) => dict(WORKHOUR_CONFIRM, s)
export const appealStatus = (s) => dict(COMMON_APPEAL_STATUS, s)
export const salaryStatus = (s) => dict(SALARY_STATUS, s)
export const salaryConfirm = (s) => dict(SALARY_CONFIRM, s)
export const salaryAppealType = (s) => dict(SALARY_APPEAL_TYPE, s)
export const evaluationStatus = (s) => dict(EVALUATION_STATUS, s)
export const arbitrationStatus = (s) => dict(ARBITRATION_STATUS, s)
export const disputeStatus = (s) => dict(DISPUTE_STATUS, s)
export const disputeTypeLabel = (s) => dict(DISPUTE_TYPE, s)
export const disputeResolutionLabel = (s) => dict(DISPUTE_RESOLUTION, RESOLUTION_ALIAS[s] || s)

export const fmtMoney = (v) => Number(v || 0).toFixed(2)

const NO_DEDUCTION_VALUES = ['', '无', '无扣除', '?']
export const hasDeduction = (row) => Number(row.deductionAmount) > 0 &&
  !NO_DEDUCTION_VALUES.includes(String(row.deductionDetail ?? '').trim())
export const deductionText = (row) => (hasDeduction(row) ? row.deductionDetail : '无扣除')

export const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')

export const fmtDate = (t) => (t ? String(t).slice(0, 10) : '-')
