import request from './request'

export const getOssSignature = (type = 'overview') => request.get('/oss/signature', { params: { type } })
export const getOssUrl = (path, type = 'overview') => request.get('/oss/url', { params: { path, type } })

export const uploadFile = (file, type = 'overview') => {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('type', type)
  return request.post('/oss/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
