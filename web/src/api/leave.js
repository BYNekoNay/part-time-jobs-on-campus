import request from './request'

export const createLeave = (data) => request.post('/leaves', data)

export const getLeaves = (params) => request.get('/leaves', { params })

export const auditLeave = (id, data) => request.post(`/leaves/${id}/audit`, data)