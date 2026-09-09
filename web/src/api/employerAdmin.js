import request from './request'

export const getEmployers = (params) => request.get('/admin/employers', { params })

export const auditEmployer = (id, data) => request.post(`/admin/employers/${id}/audit`, data)