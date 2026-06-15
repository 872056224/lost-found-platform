const TOKEN_KEY = 'lost_found_token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (token) => localStorage.setItem(TOKEN_KEY, token)
export const removeToken = () => localStorage.removeItem(TOKEN_KEY)
export const getRole = () => parseInt(localStorage.getItem('role') || '0')
export const isAdmin = () => getRole() === 1
