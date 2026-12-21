import test from 'node:test'
import assert from 'node:assert/strict'
import { SALARY_STATUS, hasDeduction, deductionText, fmtTime } from '../src/utils/constants.js'

test('工资状态字典覆盖全流程状态', () => {
  for (const s of ['PENDING_SUBMIT', 'PENDING_ADMIN_REVIEW', 'APPROVED', 'PAID', 'DISPUTING']) {
    assert.ok(SALARY_STATUS[s], `缺少状态 ${s}`)
  }
})

test('扣除项识别不把占位符当作有效扣除', () => {
  assert.equal(hasDeduction({ deductionAmount: 10, deductionDetail: '迟到扣款' }), true)
  assert.equal(hasDeduction({ deductionAmount: 10, deductionDetail: '无' }), false)
  assert.equal(deductionText({ deductionAmount: 0, deductionDetail: '无' }), '无扣除')
})

test('时间格式化兼容 ISO T 分隔', () => {
  assert.equal(fmtTime('2026-12-21T09:30:00'), '2026-12-21 09:30')
})
