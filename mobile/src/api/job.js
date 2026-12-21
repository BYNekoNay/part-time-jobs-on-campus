import { http } from '@/utils/request'

export const listCategories = () => http.get('/jobs/categories')

export const searchJobs = (params) => http.get('/jobs', params)

export const getJob = (id) => http.get(`/jobs/${id}`)

export const favJob = (data) => http.post('/jobs/favorites', data)

export const unfavJob = (jobId) => http.del(`/jobs/favorites/job/${jobId}`)

