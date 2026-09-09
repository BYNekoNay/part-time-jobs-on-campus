import request from './request'

export const getEmployments = (params) => request.get('/employments', { params })

export const getEmployment = (id) => request.get(`/employments/${id}`)