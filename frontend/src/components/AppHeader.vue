<template>
  <!-- 顶部导航栏：固定在页面顶部，毛玻璃效果 -->
  <nav class="nav">
    <!-- Logo区域：点击返回首页，包含搜索图标和文字 -->
    <router-link to="/" class="nav-logo">
      <svg viewBox="0 0 18 18" fill="none" stroke="currentColor" stroke-width="1.6"><circle cx="6.5" cy="6.5" r="5.2"/><path d="M10.5 10.5l6.5 6.5"/></svg>
      <span>失物招领</span>
    </router-link>
    <!-- 导航链接区域 -->
    <div class="nav-links">
      <!-- 首页入口 -->
      <router-link to="/" :class="{active:$route.path==='/'}">首页</router-link>
      <!-- 失物广场入口 -->
      <router-link to="/items/lost" :class="{active:$route.path.startsWith('/items/lost')}">失物广场</router-link>
      <!-- 拾物广场入口 -->
      <router-link to="/items/found" :class="{active:$route.path.startsWith('/items/found')}">拾物广场</router-link>
      <!-- 已登录状态：显示发布入口、个人菜单、退出按钮 -->
      <template v-if="userStore.isLoggedIn">
        <router-link to="/publish/lost" class="btn-fill">发布失物</router-link>
        <router-link to="/publish/found" class="btn-fill">发布拾物</router-link>
        <a href="#" class="btn-ghost" @click.prevent="menuOpen=true">我的</a>
        <a href="#" class="btn-ghost logout" @click.prevent="logout">退出</a>
      </template>
      <!-- 未登录状态：显示登录按钮 -->
      <router-link v-else to="/login" class="btn-fill">登录</router-link>
    </div>
    <!-- 个人中心气泡菜单 -->
    <BubbleMenu v-model="menuOpen" />
  </nav>
</template>

<script setup>
// ==================== 依赖导入 ====================
import { ref } from 'vue'                          // ref: 用于创建响应式数据
import { useRouter } from 'vue-router'              // useRouter: 路由实例，用于编程式导航
import { useUserStore } from '@/store/user'         // useUserStore: 用户状态管理（Pinia store）
import BubbleMenu from '@/components/BubbleMenu.vue' // BubbleMenu: 个人中心气泡菜单组件

// ==================== 全局状态与路由 ====================
const userStore = useUserStore(); // 获取用户 store 实例，管理登录状态和用户信息
const router = useRouter()        // 获取路由实例，用于页面跳转

// ==================== 响应式状态 ====================
/** 控制"我的"气泡菜单的显示/隐藏 */
const menuOpen = ref(false)

// ==================== 方法 ====================
/** 退出登录：清除用户状态并跳转到首页 */
const logout = () => {
  userStore.logout()  // 调用 store 的退出方法，清除 token 和用户信息
  router.push('/')     // 导航回首页
}
</script>

<style scoped>
/* ==================== 导航栏容器 ==================== */
.nav {
  position: fixed; top: 0; left: 0; right: 0; z-index: 99; /* 固定在视口顶部，高层级确保不被覆盖 */
  display: flex; align-items: center; justify-content: space-between; /* 左右两端分布 */
  padding: 12px 28px;
  background: rgba(245,245,247,0.85); backdrop-filter: saturate(180%) blur(20px); /* 毛玻璃效果背景 */
  border-bottom: 1px solid var(--border);
}

/* ==================== Logo 区域 ==================== */
.nav-logo {
  display: flex; align-items: center; gap: 7px; font-size: 15px; font-weight: 600;
  color: var(--text); text-decoration: none;
}
.nav-logo svg { width: 16px; height: 16px; } /* 搜索图标尺寸 */

/* ==================== 导航链接容器 ==================== */
.nav-links { display: flex; align-items: center; gap: 6px; }

/* ==================== 导航链接通用样式（普通文字链接） ==================== */
.nav-links a {
  padding: 7px 18px; border-radius: 20px; font-size: 13px; font-weight: 500; /* 胶囊形按钮 */
  color: var(--text-secondary); text-decoration: none; transition: all 0.15s; /* 悬停平滑过渡 */
}
.nav-links a:hover { color: var(--text); background: rgba(0,0,0,0.04); } /* 悬停时微微高亮 */
.nav-links a.active { color: var(--text); font-weight: 600; } /* 当前路由激活时字体加粗 */

/* ==================== 填充按钮（实心深色背景） ==================== */
.btn-fill {
  background: #1D1D1F !important; color: #FFFFFF !important;
  padding: 7px 18px !important; border-radius: 20px !important;
}
.btn-fill:hover { background: #3A3A3C !important; color: #FFFFFF !important; } /* 悬停时背景略浅 */

/* ==================== 幽灵按钮（透明背景） ==================== */
.btn-ghost {
  padding: 7px 14px !important; border-radius: 20px !important;
  font-size: 12px !important; color: var(--text-secondary) !important;
}
.btn-ghost:hover { background: rgba(0,0,0,0.04) !important; } /* 悬停时显示浅灰底色 */

/* ==================== 退出按钮特殊样式 ==================== */
.logout:hover { color: var(--red) !important; } /* 悬停时变红，起到警示作用 */

/* ==================== 移动端适配 ==================== */
@media (max-width: 768px) {
  .nav { padding: 10px 16px; }          /* 减小水平内边距 */
  .nav-links a { padding: 6px 12px; font-size: 12px; } /* 缩小按钮尺寸和字号 */
}
</style>
