import { http } from '@/utils/request'

export const getMessages = (params) => http.get('/messages', params)

export const getUnreadCount = () => http.get('/messages/unread-count')

export const readMessage = (id) => http.post(`/messages/${id}/read`)

export const readAllMessages = () => http.post('/messages/read-all')
