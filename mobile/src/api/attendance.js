import { http } from '@/utils/request'

export const checkIn = (data) => http.post('/attendances/check-in', data)

export const checkOut = (data) => http.post('/attendances/check-out', data)

export const getAttendances = (params) => http.get('/attendances', params)

export const getTodayAttendance = () => http.get('/attendances/today')

export const correctAttendance = (id, data) => http.post(`/attendances/${id}/correct`, data)
