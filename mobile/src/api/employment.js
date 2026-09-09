import { http } from '@/utils/request'

export const getEmployments = (params) => http.get('/employments', params)
