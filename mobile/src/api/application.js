import { http } from '@/utils/request'

export const createApplication = (data) => http.post('/applications', data)

export const getApplications = (params) => http.get('/applications', params)

export const cancelApplication = (id) => http.post(`/applications/${id}/cancel`)

export const confirmApplication = (id, confirmed) => http.post(`/applications/${id}/confirm`, { confirmed })

export const reviewApplication = (id, data) => http.post('/applications/review', { applicationId: id, ...data })

export const submitAppeal = (data) => http.post('/appeals', data)

export const getAppeals = (params) => http.get('/appeals', params)

export const auditAppeal = (id, data) => http.post(`/appeals/${id}/audit`, data)