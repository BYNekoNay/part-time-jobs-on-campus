import { http } from '@/utils/request'

export const getMyReputation = () => http.get('/reputation')

export const getEvaluations = (params) => http.get('/evaluations', params)

export const createEvaluation = (data) => http.post('/evaluations', data)

export const getArbitrations = (params) => http.get('/arbitrations', params)

export const createArbitration = (data) => http.post('/arbitrations', data)
