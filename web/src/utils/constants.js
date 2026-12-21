export const JOB_STATUS = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  PUBLISHED: { label: '已发布', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  OFFLINE: { label: '已下架', type: 'info' }
}

export const APPLICATION_STATUS = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  AWAIT_STUDENT_CONFIRM: { label: '待确认录用', type: 'warning' },
  ACTIVE: { label: '已录用', type: 'success' },
  UNIT_REJECTED: { label: '已被拒绝', type: 'danger' },
  CANCELLED: { label: '已取消', type: 'info' },
  APPEALING: { label: '申诉中', type: 'danger' }
}

export const EMPLOYMENT_STATUS = {
  ACTIVE: { label: '生效中', type: 'success' },
  EXIT_PENDING: { label: '退出申请中', type: 'warning' },
  EXITED: { label: '已退出', type: 'info' },
  COMPLETED: { label: '已结束', type: 'primary' }
}

export const SETTLEMENT_TYPE = {
  HOURLY: { label: '按小时', type: 'success' },
  PER_SHIFT: { label: '按班次', type: 'primary' }
}

export const WORK_INTENSITY = {
  LOW: { label: '轻松', type: 'success' },
  MEDIUM: { label: '适中', type: 'primary' },
  HIGH: { label: '较重', type: 'danger' }
}

export const ATTENDANCE_STATUS = {
  NORMAL: { label: '正常', type: 'success' },
  LATE: { label: '迟到', type: 'warning' },
  EARLY_LEAVE: { label: '早退', type: 'warning' },
  ABSENT: { label: '缺勤', type: 'danger' },
  LEAVE_APPROVED: { label: '请假', type: 'info' }
}

export const LEAVE_TYPE = {
  SICK: { label: '病假', type: 'danger' },
  PERSONAL: { label: '事假', type: 'warning' },
  OTHER: { label: '其他', type: 'info' }
}

export const LEAVE_STATUS = {
  PENDING_REVIEW: { label: '待审批', type: 'warning' },
  APPROVED: { label: '已批准', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' }
}

export const WORKHOUR_CONFIRM = {
  PENDING: { label: '待确认', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'success' },
  DISPUTING: { label: '申诉中', type: 'danger' }
}

export const COMMON_APPEAL_STATUS = {
  PENDING_REVIEW: { label: '待处理', type: 'warning' },
  APPROVED: { label: '已同意', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' }
}

export const SALARY_STATUS = {
  PENDING_SUBMIT: { label: '待提交', type: 'warning' },
  PENDING_ADMIN_REVIEW: { label: '待管理员审核', type: 'warning' },
  APPROVED: { label: '已审核待发放', type: 'primary' },
  PAID: { label: '已发放', type: 'success' },
  DISPUTING: { label: '申诉中', type: 'danger' }
}

export const SALARY_CONFIRM = {
  UNCONFIRMED: { label: '待确认', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'success' }
}

export const SALARY_APPEAL_TYPE = {
  TIMELINESS: { label: '及时性', type: 'danger' },
  ACCURACY: { label: '准确性', type: 'warning' }
}

export const salaryStatus = (s) => SALARY_STATUS[s] || { label: s || '-', type: 'info' }
export const salaryConfirm = (s) => SALARY_CONFIRM[s] || { label: s || '-', type: 'info' }
export const salaryAppealType = (s) => SALARY_APPEAL_TYPE[s] || { label: s || '-', type: 'info' }

// 单位档案审核
export const EMPLOYER_STATUS = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  BLACKLISTED: { label: '已拉黑', type: 'danger' }
}

export const employerStatus = (s) => EMPLOYER_STATUS[s] || { label: s || '-', type: 'info' }

// 信誉评价与仲裁
export const REPUTATION_CHANGE = {
  INIT: { label: '初始', type: 'info' },
  EVALUATION: { label: '评价变动', type: 'primary' },
  ARBITRATION_PASS: { label: '仲裁通过', type: 'success' },
  ADMIN_ADJUST: { label: '管理员调整', type: 'warning' },
  PENALTY: { label: '违规惩罚', type: 'danger' }
}

export const EVALUATION_DIMS = {
  dim_work_arrange: { label: '工作安排' },
  dim_salary_timely: { label: '工资及时' },
  dim_environment: { label: '工作环境' },
  dim_communication: { label: '沟通顺畅' },
  dim_attitude: { label: '工作态度' },
  dim_attendance: { label: '出勤情况' },
  dim_quality: { label: '完成质量' }
}

export const EVALUATION_STATUS = {
  VALID: { label: '有效', type: 'success' },
  INVALID: { label: '无效', type: 'info' },
  UNDER_ARBITRATION: { label: '仲裁中', type: 'warning' }
}

export const ARBITRATION_STATUS = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  APPROVED: { label: '通过', type: 'success' },
  REJECTED: { label: '驳回', type: 'danger' }
}

export const reputationChange = (s) => REPUTATION_CHANGE[s] || { label: s || '-', type: 'info' }
export const evaluationStatus = (s) => EVALUATION_STATUS[s] || { label: s || '-', type: 'info' }
export const arbitrationStatus = (s) => ARBITRATION_STATUS[s] || { label: s || '-', type: 'info' }

// 劳动纠纷与统计
export const DISPUTE_STATUS = {
  PENDING: { label: '待受理', type: 'warning' },
  PROCESSING: { label: '处理中', type: 'primary' },
  RESOLVED: { label: '已解决', type: 'success' }
}

export const DISPUTE_TYPE = {
  WAGE_ARREARS: { label: '工资拖欠' },
  JOB_MISMATCH: { label: '岗位不符' },
  WORK_TIME_ABNORMAL: { label: '工时异常' },
  MALICIOUS_EVAL: { label: '恶意评价' },
  OTHER: { label: '其他' }
}

export const DISPUTE_RESOLUTION = {
  DEDUCT: { label: '扣减保证金', type: 'danger' },
  UNFREEZE: { label: '解冻保证金', type: 'primary' },
  REFUND: { label: '退还保证金', type: 'success' },
  NORMAL: { label: '其他处理', type: 'info' }
}

const RESOLUTION_ALIAS = { UNFROZEN: 'UNFREEZE', OTHER: 'NORMAL' }

export const disputeStatus = (s) => DISPUTE_STATUS[s] || { label: s || '-', type: 'info' }
export const disputeTypeLabel = (s) => (DISPUTE_TYPE[s] || { label: s || '-' }).label
export const disputeResolution = (s) => DISPUTE_RESOLUTION[RESOLUTION_ALIAS[s] || s] || { label: s || '-', type: 'info' }

export const jobStatus = (s) => JOB_STATUS[s] || { label: s || '-', type: 'info' }
export const appStatus = (s) => APPLICATION_STATUS[s] || { label: s || '-', type: 'info' }
export const empStatus = (s) => EMPLOYMENT_STATUS[s] || { label: s || '-', type: 'info' }
export const attStatus = (s) => ATTENDANCE_STATUS[s] || { label: s || '-', type: 'info' }
export const leaveTypeLabel = (s) => LEAVE_TYPE[s] || { label: s || '-', type: 'info' }
export const leaveStatus = (s) => LEAVE_STATUS[s] || { label: s || '-', type: 'info' }
export const whStatus = (s) => WORKHOUR_CONFIRM[s] || { label: s || '-', type: 'info' }
export const appealStatus = (s) => COMMON_APPEAL_STATUS[s] || { label: s || '-', type: 'info' }
export const settle = (s) => SETTLEMENT_TYPE[s] || { label: s || '-', type: 'info' }
export const intensity = (s) => WORK_INTENSITY[s] || { label: s || '-', type: 'info' }
export const fmtMoney = (v) => Number(v || 0).toFixed(2)
export const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
const NO_DEDUCTION_VALUES = ['', '无', '无扣除', '?']
export const hasDeduction = (row) => Number(row.deductionAmount || 0) > 0 &&
  !NO_DEDUCTION_VALUES.includes(String(row.deductionDetail ?? '').trim())
export const deductionText = (row) => (hasDeduction(row) ? row.deductionDetail : '无扣除')

