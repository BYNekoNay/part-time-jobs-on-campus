import request from './request'

export const checkIn = (data) => request.post('/attendances/check-in', data)

export const checkOut = (data) => request.post('/attendances/check-out', data)

export const getAttendances = (params) => request.get('/attendances', { params })

export const getTodayAttendance = () => request.get('/attendances/today')

export const correctAttendance = (id, data) => request.post(`/attendances/${id}/correct`, data)
export const manualAttendance = (data) => request.post('/attendances/manual', data)

