import request from './request'

export const getDepositBalance = () => request.get('/deposits/balance')

export const getDepositRecords = (params) => request.get('/deposits/records', { params })