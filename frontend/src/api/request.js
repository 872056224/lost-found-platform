import axios from 'axios'
import { getToken, removeToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'

/**
 * 创建 axios 请求实例，配置基础 URL 和超时时间
 * - baseURL: 所有请求统一以 /api 为前缀
 * - timeout: 请求超时时间设置为 10 秒
 */
const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

/**
 * 请求拦截器
 * 在每次请求发出前，从本地存储中读取 token 并附加到请求头的 Authorization 字段中
 * 如果 token 不存在则不添加，兼容无需认证的接口
 */
request.interceptors.request.use(config => {
  const token = getToken()
  // 如果存在 token，则设置 Bearer 认证头
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})

/**
 * 响应拦截器
 * - 成功响应（状态码 2xx）：根据业务 code 判断，非 200 时弹出错误提示并抛出异常
 * - 失败响应：区分 401 未授权（清空 token 并跳转登录页）和其他网络/业务错误
 */
request.interceptors.response.use(
  // 成功回调：统一处理业务层返回的 code
  response => {
    const data = response.data
    // 业务状态码不为 200 且 code 字段存在时，视为业务异常
    if (data.code !== 200 && data.code !== undefined) {
      ElMessage.error(data.message || '请求失败')
      throw new Error(data.message)
    }
    // 正常返回时只取出 data.data 部分，简化调用方取值逻辑
    return data.data
  },
  // 失败回调：处理 HTTP 错误或网络异常
  error => {
    // 401 未授权：清除本地 token 并重定向到登录页
    if (error.response?.status === 401) {
      removeToken()
      window.location.href = '/login'
      return Promise.reject(error)
    }
    // 其他错误：优先展示服务端返回的错误信息，其次展示 error 自身的 message，最后兜底为"网络异常"
    ElMessage.error(error.response?.data?.message || error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default request
