import request from './request'

export const login = (data) => request.post('/auth/login', data)

export const register = (data) => request.post('/auth/register', data)

export const refreshToken = (refreshToken) => request.post('/auth/refresh', { refreshToken })

export const getProfile = () => request.get('/auth/profile')

export const updateProfile = (data) => request.put('/auth/profile', data)

export const changePassword = (data) => request.put('/auth/password', data)

export const getPermissions = () => request.get('/auth/permissions')

export const logout = () => request.post('/auth/logout')

export const health = () => request.get('/health')

export const resubmitEmployer = (data) => request.post('/employers/profile/resubmit', data)