import { http } from '@/utils/request'

export const getEmployments = (params) => http.get('/employments', params)

export const requestExitEmployment = (id, reason) => http.post(`/employments/${id}/exit`, { reason })

export const auditExitEmployment = (id, approved) => http.post(`/employments/${id}/exit/audit`, null, { params: { approved } })

export const terminateEmployment = (id) => http.post(`/employments/${id}/terminate`)