import { http } from '@/utils/request'

export const getNotices = (params) => http.get('/notices', params)
