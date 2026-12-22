import { http } from '@/utils/request'

export const getProfile = () => http.get('/auth/profile')

export const updateProfile = (data) => http.put('/auth/profile', data)

export const changePassword = (data) => http.put('/auth/password', data)

export const logout = () => http.post('/auth/logout')

export const resubmitEmployer = (data) => http.post('/employers/profile/resubmit', data)
