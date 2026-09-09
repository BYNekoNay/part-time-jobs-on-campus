import { http } from '@/utils/request'

export const getProfile = () => http.get('/auth/profile')

export const changePassword = (data) => http.put('/auth/password', data)

export const logout = () => http.post('/auth/logout')
