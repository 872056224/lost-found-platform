import request from './request'

export const login = (username, password) => request.post('/auth/login', { username, password })
export const register = (data) => request.post('/auth/register', data)
export const getMe = () => request.get('/auth/me')
export const updateProfile = (data) => request.put('/auth/profile', data)
