import request from './request'

export const createApplication = (data) => request.post('/applications', data)

export const getApplications = (params) => request.get('/applications', { params })

export const getApplication = (id) => request.get(`/applications/${id}`)

export const cancelApplication = (id) => request.post(`/applications/${id}/cancel`)

export const reviewApplication = (data) => request.post('/applications/review', data)

export const batchReviewApplications = (data) => request.post('/applications/batch-review', data)

export const confirmApplication = (id, confirmed) =>
  request.post(`/applications/${id}/confirm`, { confirmed })
export const submitAppeal = (data) => request.post('/appeals', data)

export const getAppeals = (params) => request.get('/appeals', { params })

export const auditAppeal = (id, data) => request.post(`/appeals/${id}/audit`, data)