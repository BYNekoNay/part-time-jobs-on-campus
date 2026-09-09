import { http } from '@/utils/request'

export const createLeave = (data) => http.post('/leaves', data)

export const getLeaves = (params) => http.get('/leaves', params)

export const auditLeave = (id, data) => http.post(`/leaves/${id}/audit`, data)
