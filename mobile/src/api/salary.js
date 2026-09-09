import { http } from '@/utils/request'

export const getSalaries = (params) => http.get('/salaries', params)

export const createSalary = (data) => http.post('/salaries', data)

export const submitSalary = (id) => http.post(`/salaries/${id}/submit`)

export const auditSalary = (id, data) => http.post(`/salaries/${id}/audit`, data)

export const paySalary = (id, data) => http.post(`/salaries/${id}/pay`, data)

export const confirmSalary = (id) => http.post(`/salaries/${id}/confirm`)

export const appealSalary = (id, data) => http.post(`/salaries/${id}/appeal`, data)

export const getSalaryAppeals = (params) => http.get('/salaries/appeals', params)

export const auditSalaryAppeal = (id, data) => http.post(`/salaries/appeals/${id}/audit`, data)
