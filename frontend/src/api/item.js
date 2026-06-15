import request from './request'

export const getItems = (params) => request.get('/items', { params })
export const getItemDetail = (id) => request.get(`/items/${id}`)
export const getItemSecret = (id) => request.get(`/items/${id}/secret`)
export const getDetailImages = (id) => request.get(`/items/${id}/detail-images`)
export const publishItem = (data) => request.post('/items', data)
export const auditItem = (id, approved, remark) => request.put(`/items/${id}/audit`, null, { params: { approved, remark } })
export const offlineItem = (id) => request.put(`/items/${id}/offline`)
export const getMyItems = (params) => request.get('/items/my', { params })
export const getItemStats = () => request.get('/items/stats')
export const checkDuplicate = (data) => request.post('/items/check-duplicate', data)
