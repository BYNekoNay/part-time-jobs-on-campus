import request from './request'

export const listCategories = () => request.get('/jobs/categories')

export const createCategory = (data) => request.post('/jobs/categories', data)

export const searchJobs = (params) => request.get('/jobs', { params })

export const getJob = (id) => request.get(`/jobs/${id}`)

export const createJob = (data) => request.post('/jobs', data)

export const updateJob = (id, data) => request.put(`/jobs/${id}`, data)

export const offlineJob = (id) => request.post(`/jobs/${id}/offline`)

export const deleteJob = (id) => request.delete(`/jobs/${id}`)

export const auditJob = (id, data) => request.post(`/jobs/${id}/audit`, data)

export const batchAuditJobs = (data) => request.post('/jobs/batch-audit', data)

export const favJob = (data) => request.post('/jobs/favorites', data)

export const getMyFavorites = (params) => request.get('/jobs/favorites/my', { params })

export const unfavJob = (id) => request.delete(`/jobs/favorites/${id}`)
export const unfavJobByJobId = (jobId) => request.delete(`/jobs/favorites/job/${jobId}`)
