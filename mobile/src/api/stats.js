import { http } from '@/utils/request'

export const getEmployerStats = () => http.get('/stats/employer')
