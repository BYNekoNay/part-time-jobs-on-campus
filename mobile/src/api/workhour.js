import { http } from '@/utils/request'

export const queryWorkhours = (params) => http.get('/workhours', params)

export const confirmWorkhour = (id) => http.post(`/workhours/${id}/confirm`)

export const appealWorkhour = (id, data) => http.post(`/workhours/${id}/appeal`, data)

export const getWorkhourAppeals = (params) => http.get('/workhours/appeals', params)

export const auditWorkhourAppeal = (id, data) => http.post(`/workhours/appeals/${id}/audit`, data)

export const confirmWorkhourPeriod = (params) => http.post('/workhours/confirm-period', null, { params })
