import request from './request'

export const getDepositBalance = () => request.get('/deposits/balance')

export const getDepositRecords = (params) => request.get('/deposits/records', { params })

export const rechargeDeposit = (data) => request.post('/deposits/recharge', data)

export const freezeDeposit = (data) => request.post('/deposits/freeze', data)

export const unfreezeDeposit = (data) => request.post('/deposits/unfreeze', data)

export const deductDeposit = (data) => request.post('/deposits/deduct', data)

export const refundDeposit = (data) => request.post('/deposits/refund', data)

export const getDepositConfig = () => request.get('/deposits/config')

export const updateDepositConfig = (data) => request.put('/deposits/config', data)

export const selfRechargeDeposit = (data) => request.post('/deposits/self-recharge', data)

