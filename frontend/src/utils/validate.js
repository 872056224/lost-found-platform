export const phoneRule = { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
export const required = (msg = '不能为空') => ({ required: true, message: msg, trigger: 'blur' })
export const lengthRule = (min, max, msg) => ({ min, max, message: msg || `${min}-${max}位`, trigger: 'blur' })
