import request from './request'

// ===== 公告 =====
export const getNotices = (params) => request.get('/notices', { params })

export const createNotice = (data) => request.post('/notices', data)

export const updateNotice = (id, data) => request.put(`/notices/${id}`, data)

// ===== 站内消息 =====
export const getMessages = (params) => request.get('/messages', { params })

export const getUnreadCount = () => request.get('/messages/unread-count')

export const markMessageRead = (id) => request.post(`/messages/${id}/read`)

export const markAllRead = () => request.post('/messages/read-all')
