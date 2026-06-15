import request from './request'

export const applyClaim = (data) => request.post('/claims', data)
export const applyReturn = (data) => request.post('/returns', data)
export const getAuditList = (params) => request.get('/applications/admin', { params })
export const getAuditDetail = (id) => request.get(`/applications/admin/${id}`)
export const auditApplication = (id, data) => request.put(`/applications/${id}/audit`, data)
export const getMyApplications = (params) => request.get('/applications/my', { params })
