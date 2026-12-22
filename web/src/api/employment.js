import request from './request'

export const getEmployments = (params) => request.get('/employments', { params })

export const getEmployment = (id) => request.get(`/employments/${id}`)
export const requestExitEmployment = (id, reason) => request.post(`/employments/${id}/exit`, { reason })

export const auditExitEmployment = (id, approved) => request.post(`/employments/${id}/exit/audit`, null, { params: { approved } })

export const terminateEmployment = (id) => request.post(`/employments/${id}/terminate`)