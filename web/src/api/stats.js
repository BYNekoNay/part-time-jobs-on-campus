import request from './request'

export const getOverview = () => request.get('/stats/overview')

export const getEmployerStats = () => request.get('/stats/employer')
