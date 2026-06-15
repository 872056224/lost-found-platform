import { createRouter, createWebHistory } from 'vue-router'
import { getToken } from '@/utils/auth'

/**
 * 路由配置表
 * - 公共页面无需登录即可访问（首页、登录、列表、详情）
 * - meta.auth: true 表示需要登录才能访问
 * - meta.admin: true 表示需要管理员角色（role='1'）才能访问
 * - 组件使用动态 import 实现路由懒加载，减少首屏加载体积
 */
const routes = [
  // 首页
  { path: '/', name: 'Home', component: () => import('@/views/Home.vue') },
  // 登录页
  { path: '/login', name: 'Login', component: () => import('@/views/Login.vue') },
  // 失物列表（type=0 表示失物）
  { path: '/items/lost', name: 'LostItems', component: () => import('@/views/ItemList.vue'), props: { type: 0 } },
  // 招领列表（type=1 表示招领）
  { path: '/items/found', name: 'FoundItems', component: () => import('@/views/ItemList.vue'), props: { type: 1 } },
  // 物品详情（:id 为动态路由参数）
  { path: '/items/:id', name: 'ItemDetail', component: () => import('@/views/ItemDetail.vue') },
  // 发布失物（需登录）
  { path: '/publish/lost', name: 'PublishLost', component: () => import('@/views/PublishLost.vue'), meta: { auth: true } },
  // 发布招领（需登录）
  { path: '/publish/found', name: 'PublishFound', component: () => import('@/views/PublishFound.vue'), meta: { auth: true } },
  // 个人中心（需登录）
  { path: '/my/profile', name: 'Profile', component: () => import('@/views/Profile.vue'), meta: { auth: true } },
  // 我的失物（需登录，itemType=0 表示失物）
  { path: '/my/items/lost', name: 'MyLostItems', component: () => import('@/views/MyItems.vue'), meta: { auth: true }, props: { itemType: 0 } },
  // 我的招领（需登录，itemType=1 表示招领）
  { path: '/my/items/found', name: 'MyFoundItems', component: () => import('@/views/MyItems.vue'), meta: { auth: true }, props: { itemType: 1 } },
  // ==================== 管理员路由 ====================
  // 物品审核（需登录且管理员角色）
  { path: '/admin/items', name: 'ItemAudit', component: () => import('@/views/admin/ItemAudit.vue'), meta: { auth: true, admin: true } },
  // 认领审核（需登录且管理员角色）
  { path: '/admin/claims', name: 'ClaimAudit', component: () => import('@/views/admin/ClaimAudit.vue'), meta: { auth: true, admin: true } },
  // 归还审核（需登录且管理员角色）
  { path: '/admin/returns', name: 'ReturnAudit', component: () => import('@/views/admin/ReturnAudit.vue'), meta: { auth: true, admin: true } },
  // 分类管理（需登录且管理员角色）
  { path: '/admin/categories', name: 'CategoryManage', component: () => import('@/views/admin/CategoryManage.vue'), meta: { auth: true, admin: true } },
  // 公告管理（需登录且管理员角色）
  { path: '/admin/notices', name: 'NoticeManage', component: () => import('@/views/admin/NoticeManage.vue'), meta: { auth: true, admin: true } },
  // 仓库管理（需登录且管理员角色）
  { path: '/admin/warehouse', name: 'Warehouse', component: () => import('@/views/admin/WarehouseManage.vue'), meta: { auth: true, admin: true } },
  // 操作日志（需登录且管理员角色）
  { path: '/admin/operation-logs', name: 'OperationLog', component: () => import('@/views/admin/OperationLog.vue'), meta: { auth: true, admin: true } },
  // 403 无权限页面
  { path: '/403', name: 'Forbidden', component: () => import('@/views/Forbidden.vue') },
  // 兜底路由：匹配所有未定义的路径，重定向到首页
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

// 创建路由实例，使用 HTML5 History 模式（无 # 号的干净 URL）
const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 全局前置守卫：在每次路由跳转前执行权限校验
 * @param {Object} to   - 目标路由对象
 * @param {Object} from - 来源路由对象
 * @param {Function} next - 放行函数，调用 next() 放行，next(path) 重定向
 *
 * 校验逻辑：
 * 1. 若目标路由需要登录（meta.auth）且无 token，重定向到登录页
 * 2. 若目标路由需要管理员权限（meta.admin），检查 localStorage 中的 role：
 *    role='1' 为管理员，否则重定向到 403 无权限页面
 * 3. 通过校验则正常放行
 */
router.beforeEach((to, from, next) => {
  // 获取本地存储的登录凭证
  const token = getToken()
  // 需要登录但未登录，跳转到登录页
  if (to.meta.auth && !token) return next('/login')
  // 需要管理员权限
  if (to.meta.admin) {
    const role = localStorage.getItem('role')
    // role='1' 表示管理员，非管理员跳转到 403
    if (role !== '1') return next('/403')
  }
  next()
})

export default router
