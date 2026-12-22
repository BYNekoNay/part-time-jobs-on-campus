import request from './request'

export const getStudents = (params) => request.get('/admin/students', { params })
export const updateStudent = (id, data) => request.put(`/admin/students/${id}`, data)
export const freezeStudent = (id, freeze) => request.post(`/admin/students/${id}/freeze`, null, { params: { freeze } })
export const getBlacklist = (params) => request.get('/admin/blacklist', { params })
export const addBlacklist = (data) => request.post('/admin/blacklist', data)
export const releaseBlacklist = (id) => request.post(`/admin/blacklist/${id}/release`)
