import test from 'node:test'
import assert from 'node:assert/strict'
import { APPLICATION_STATUS, appStatus, whStatus, salaryStatus, leaveStatus, fmtMoney, hasDeduction, disputeResolutionLabel } from '../src/utils/dict.js'

test('移动端字典无幽灵枚举且关键字可读', () => {
  assert.equal(whStatus('PENDING'), '待确认')
  assert.equal(whStatus('DISPUTING'), '申诉中')
  assert.equal(salaryStatus('DISPUTING'), '申诉中')
  assert.equal(leaveStatus('APPROVED'), '已批准')
  assert.equal(Object.prototype.hasOwnProperty.call(APPLICATION_STATUS, 'UNIT_APPROVED'), false)
  assert.equal(appStatus('AWAIT_STUDENT_CONFIRM'), '待确认录用')
})

test('纠纷结论中文映射与 hasDeduction 口径', () => {
  assert.equal(disputeResolutionLabel('UNFROZEN'), '解冻保证金')
  assert.equal(disputeResolutionLabel('DEDUCT'), '扣除保证金')
  assert.equal(disputeResolutionLabel('OTHER'), '其他处理')
  assert.equal(hasDeduction({ deductionAmount: 50, deductionDetail: ' 无 ' }), false)
  assert.equal(hasDeduction({ deductionAmount: 50, deductionDetail: '?' }), false)
  assert.equal(hasDeduction({ deductionAmount: 50, deductionDetail: '迟到扣款' }), true)
})

test('金额格式化两位小数', () => {
  assert.equal(fmtMoney(12), '12.00')
  assert.equal(fmtMoney(null), '0.00')
})
