import request from './request'

export const queryWorkhours = (params) => request.get('/workhours', { params })

export const confirmWorkhour = (id) => request.post(`/workhours/${id}/confirm`)

export const appealWorkhour = (id, data) => request.post(`/workhours/${id}/appeal`, data)

export const getWorkhourAppeals = (params) => request.get('/workhours/appeals', { params })

export const auditWorkhourAppeal = (id, data) => request.post(`/workhours/appeals/${id}/audit`, data)
export const confirmWorkhourPeriod = (params) => request.post('/workhours/confirm-period', null, { params })
