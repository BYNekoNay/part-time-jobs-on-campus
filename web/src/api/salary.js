import request from './request'

export const getSalaries = (params) => request.get('/salaries', { params })

export const createSalary = (data) => request.post('/salaries', data)

export const submitSalary = (id) => request.post(`/salaries/${id}/submit`)

export const auditSalary = (id, data) => request.post(`/salaries/${id}/audit`, data)

export const paySalary = (id, data) => request.post(`/salaries/${id}/pay`, data)

export const confirmSalary = (id) => request.post(`/salaries/${id}/confirm`)

export const appealSalary = (id, data) => request.post(`/salaries/${id}/appeal`, data)

export const getSalaryAppeals = (params) => request.get('/salaries/appeals', { params })

export const auditSalaryAppeal = (id, data) => request.post(`/salaries/appeals/${id}/audit`, data)
export const exportSalaries = (params) => request.get('/salaries/export', { params, responseType: 'blob' })

