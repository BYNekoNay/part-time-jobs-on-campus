import { http } from '@/utils/request'

export const listDisputes = (params) => http.get('/disputes', params)

export const createDispute = (data) => http.post('/disputes', data)

export const submitStatement = (id, data) => http.post(`/disputes/${id}/statement`, data)
