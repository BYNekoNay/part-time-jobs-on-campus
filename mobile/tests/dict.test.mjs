import test from 'node:test'
import assert from 'node:assert/strict'
import { appStatus, whStatus, salaryStatus, leaveStatus, fmtMoney } from '../src/utils/dict.js'

test('移动端字典无幽灵枚举且关键字可读', () => {
  assert.equal(whStatus('PENDING'), '待确认')
  assert.equal(whStatus('DISPUTING'), '申诉中')
  assert.equal(salaryStatus('DISPUTING'), '申诉中')
  assert.equal(leaveStatus('APPROVED'), '已批准')
  assert.notEqual(appStatus('UNIT_APPROVED'), 'UNIT_APPROVED')
})

test('金额格式化两位小数', () => {
  assert.equal(fmtMoney(12), '12.00')
  assert.equal(fmtMoney(null), '0.00')
})
