import request from './request'

export const listDisputes = (params) => request.get('/disputes', { params })

export const createDispute = (data) => request.post('/disputes', data)

export const submitStatement = (id, data) => request.post(`/disputes/${id}/statement`, data)

export const acceptDispute = (id, data) => request.post(`/disputes/${id}/accept`, data)

export const resolveDispute = (id, data) => request.post(`/disputes/${id}/resolve`, data)
