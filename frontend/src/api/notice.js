import request from './request'
export const getNotices = () => request.get('/notices')
export const getPublishedNotices = () => request.get('/notices/published')
export const addNotice = (data) => request.post('/notices', data)
export const updateNotice = (id, data) => request.put(`/notices/${id}`, data)
export const deleteNotice = (id) => request.delete(`/notices/${id}`)
