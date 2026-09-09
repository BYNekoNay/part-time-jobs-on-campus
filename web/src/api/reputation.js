import request from './request'

export const getMyReputation = () => request.get('/reputation')

export const getReputation = (targetType, targetId) => request.get(`/reputation/${targetType}/${targetId}`)

export const getEvaluations = (params) => request.get('/evaluations', { params })

export const createEvaluation = (data) => request.post('/evaluations', data)

export const invalidateEvaluation = (id, data) => request.post(`/evaluations/${id}/invalid`, data)

export const getArbitrations = (params) => request.get('/arbitrations', { params })

export const createArbitration = (data) => request.post('/arbitrations', data)

export const auditArbitration = (id, data) => request.post(`/arbitrations/${id}/audit`, data)