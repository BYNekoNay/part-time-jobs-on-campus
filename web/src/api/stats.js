import request from './request'

export const getOverview = () => request.get('/stats/overview')

export const getEmployerStats = () => request.get('/stats/employer')

export const getJobDistribution = () => request.get('/stats/job-distribution')

export const getSalaryTrend = (weeks = 8) => request.get('/stats/salary-trend', { params: { weeks } })
