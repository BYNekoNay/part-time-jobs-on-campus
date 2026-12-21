import test from 'node:test'
import assert from 'node:assert/strict'
import { SALARY_STATUS, APPLICATION_STATUS, DISPUTE_RESOLUTION, disputeResolution, hasDeduction, deductionText, fmtTime } from '../src/utils/constants.js'

test('工资状态字典覆盖全流程状态', () => {
  for (const s of ['PENDING_SUBMIT', 'PENDING_ADMIN_REVIEW', 'APPROVED', 'PAID', 'DISPUTING']) {
    assert.ok(SALARY_STATUS[s], `缺少状态 ${s}`)
  }
})

test('扣除项识别不把占位符当作有效扣除', () => {
  assert.equal(hasDeduction({ deductionAmount: 10, deductionDetail: '迟到扣款' }), true)
  assert.equal(hasDeduction({ deductionAmount: 10, deductionDetail: '无' }), false)
  assert.equal(hasDeduction({ deductionAmount: 10, deductionDetail: ' ? ' }), false)
  assert.equal(hasDeduction({ deductionAmount: 10, deductionDetail: ' 无扣除 ' }), false)
  assert.equal(deductionText({ deductionAmount: 0, deductionDetail: '无' }), '无扣除')
})

test('无 UNIT_APPROVED 幽灵枚举且纠纷结论兼容别名', () => {
  assert.equal(Object.prototype.hasOwnProperty.call(APPLICATION_STATUS, 'UNIT_APPROVED'), false)
  assert.ok(APPLICATION_STATUS.AWAIT_STUDENT_CONFIRM)
  assert.equal(DISPUTE_RESOLUTION.UNFREEZE.label, '解冻保证金')
  assert.equal(disputeResolution('UNFROZEN').label, '解冻保证金')
  assert.equal(disputeResolution('OTHER').label, '其他处理')
})

test('时间格式化兼容 ISO T 分隔', () => {
  assert.equal(fmtTime('2026-12-21T09:30:00'), '2026-12-21 09:30')
})
