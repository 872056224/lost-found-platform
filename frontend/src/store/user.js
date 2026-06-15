// 引入 Pinia 的 defineStore 方法，用于定义状态管理仓库
import { defineStore } from 'pinia'
// 引入认证相关 API（登录、注册、获取当前用户信息），使用别名避免命名冲突
import { login as loginApi, register as registerApi, getMe } from '@/api/auth'
// 引入 token 管理工具函数（设置、获取、移除 token）
import { setToken, getToken, removeToken } from '@/utils/auth'

/**
 * 用户状态管理仓库
 * 管理用户认证状态、用户信息和角色信息
 */
export const useUserStore = defineStore('user', {
  // 状态数据
  state: () => ({
    // 认证 token，初始化时尝试从本地存储中读取（支持页面刷新后保持登录）
    token: getToken() || '',
    // 当前用户详细信息对象
    userInfo: null,
    // 用户角色：1-管理员，其他为普通用户
    role: null
  }),
  // 计算属性
  getters: {
    // 判断用户是否已登录：token 存在即为已登录
    isLoggedIn: (state) => !!state.token,
    // 判断当前用户是否为管理员：role === 1 表示管理员
    isAdmin: (state) => state.role === 1
  },
  // 操作方法
  actions: {
    /**
     * 用户登录
     * @param {string} username - 用户名
     * @param {string} password - 密码
     * @returns {Promise<Object>} 登录响应数据（包含 token 和 role）
     */
    async login(username, password) {
      // 调用登录 API
      const res = await loginApi(username, password)
      // 将 token 保存到 store 和本地持久化存储中
      this.token = res.token
      setToken(res.token)
      // 保存用户角色信息到 store 和 localStorage
      this.role = res.role
      localStorage.setItem('role', String(res.role))
      return res
    },
    /**
     * 用户注册
     * @param {Object} data - 注册表单数据
     */
    async register(data) {
      await registerApi(data)
    },
    /**
     * 获取当前登录用户信息
     * 登录后调用此方法拉取完整的用户资料并更新 store
     */
    async fetchUserInfo() {
      const res = await getMe()
      // 更新用户信息到 store
      this.userInfo = res
      // 同步更新角色信息到 store 和 localStorage
      this.role = res.role
      localStorage.setItem('role', String(res.role))
    },
    /**
     * 用户登出
     * 清空所有用户状态，移除本地持久化的认证数据
     */
    logout() {
      // 重置 store 中的状态
      this.token = ''
      this.userInfo = null
      this.role = null
      // 移除本地存储中的 token
      removeToken()
      // 移除本地存储中的角色信息
      localStorage.removeItem('role')
    }
  }
})
