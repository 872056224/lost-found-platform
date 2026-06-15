<template>
  <div class="home">
    <!-- ==================== Hero 头部横幅区域 ==================== -->
    <section class="hero">
      <h1>丢了东西？<span>捡到物品？</span></h1>
      <p>让每一件物品都能找到回家的路</p>
      <!-- 搜索栏：支持关键词搜索物品名称、地点、特征等 -->
      <div class="search">
        <!-- 搜索图标（SVG 放大镜） -->
        <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.5" class="s-icon"><circle cx="6.5" cy="6.5" r="5"/><path d="M10.5 10.5L15 15"/></svg>
        <input v-model="keyword" placeholder="搜索物品名称、地点、特征..." @keyup.enter="goSearch">
        <button @click="goSearch">搜索</button>
      </div>
    </section>

    <!-- ==================== 统计数据展示区域 ==================== -->
    <div class="stats">
      <div class="stat"><strong>{{ stats.lostPending }}</strong><span>待认领失物</span></div>
      <div class="stat"><strong>{{ stats.foundPending }}</strong><span>待认领拾物</span></div>
      <div class="stat"><strong>{{ stats.completed }}</strong><span>已成功归还</span></div>
    </div>

    <!-- ==================== 公告通知横条（有公告时才显示） ==================== -->
    <div class="notice" v-if="notices.length" @click="$router.push('/admin/notices')">
      <span class="n-dot" />{{ notices[0]?.title }}<span class="n-arrow">›</span>
    </div>

    <!-- ==================== 物品分类筛选区域 ==================== -->
    <div class="section">
      <div class="sec-head">物品分类</div>
      <div class="cats">
        <!-- 分类按钮，点击切换筛选，再次点击取消筛选 -->
        <button v-for="(c,i) in categories" :key="c.id" :class="{active:activeCat===c.id}" @click="goCat(c.id)">{{ c.name }}</button>
      </div>
    </div>

    <!-- ==================== 物品列表区域 ==================== -->
    <div class="section">
      <div class="sec-row">
        <div class="sec-head">{{ activeTab===0?'最新失物':'最新拾物' }}</div>
        <!-- 失物/拾物 选项卡切换 -->
        <div class="tabs">
          <button :class="{active:activeTab===0}" @click="activeTab=0">失物</button>
          <button :class="{active:activeTab===1}" @click="activeTab=1">拾物</button>
        </div>
      </div>
      <!-- 物品卡片网格，带 loading 状态 -->
      <div class="grid" v-loading="loading" element-loading-background="rgba(245,245,247,0.7)">
        <ItemCard v-for="item in items" :key="item.id" :item="item" @action="onAction" />
      </div>
      <!-- 空数据提示 -->
      <el-empty v-if="!loading && items.length===0" description="暂无物品" />
      <!-- 分页器：总数超过12条时才显示 -->
      <div style="text-align:center;margin-top:24px" v-if="total>12">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="12" v-model:current-page="page" @change="fetchItems" />
      </div>
    </div>

    <!-- ==================== 弹窗组件 ==================== -->
    <!-- 认领弹窗：失物模式下用户点击物品时弹出 -->
    <ClaimDialog v-model="claimVisible" :item-id="claimItemId" @submitted="fetchItems" />
    <!-- 归还弹窗：拾物模式下用户点击物品时弹出 -->
    <ReturnDialog v-model="returnVisible" :item-id="returnItemId" @submitted="fetchItems" />
  </div>
</template>

<script setup>
/**
 * Home.vue — 首页组件
 *
 * 职责：
 * 1. 展示失物招领平台首页，包含搜索、统计、分类筛选、物品列表
 * 2. 支持失物/拾物 Tab 切换，按分类筛选物品
 * 3. 提供认领和归还操作的入口
 */

import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getItems, getItemStats } from '@/api/item'
import { getCategories } from '@/api/category'
import { getPublishedNotices } from '@/api/notice'
import ItemCard from '@/components/ItemCard.vue'
import ClaimDialog from '@/components/ClaimDialog.vue'
import ReturnDialog from '@/components/ReturnDialog.vue'

const router = useRouter()

// 搜索关键词，绑定到搜索输入框
const keyword = ref('')
// 当前选中的分类 ID，null 表示未筛选
const activeCat = ref(null)
// Tab 切换：0=失物，1=拾物（默认拾物）
const activeTab = ref(1)
// 物品分类列表
const categories = ref([])
// 公告列表
const notices = ref([])
// 当前页物品列表
const items = ref([])
// 物品总数（用于分页器）
const total = ref(0)
// 当前页码
const page = ref(1)
// 物品列表加载状态
const loading = ref(false)
// 认领弹窗是否可见
const claimVisible = ref(false)
// 当前要认领的物品 ID
const claimItemId = ref(null)
// 归还弹窗是否可见
const returnVisible = ref(false)
// 当前要归还的物品 ID
const returnItemId = ref(null)
// 统计数据：各状态物品数量
const stats = ref({ lostPending: 0, foundPending: 0, completed: 0 })

/**
 * 获取首页统计数据（各状态物品数量）
 * status 映射：0=拾物待认领, 1=失物待认领, 2=已归还
 */
const fetchStats = async () => {
  try {
    const data = await getItemStats()
    // 将接口返回的数组转为 key-value 映射，方便按状态取值
    const m = {}; (data||[]).forEach(d => { m[d.status] = d.cnt })
    stats.value = { lostPending: m[1]||0, foundPending: m[0]||0, completed: m[2]||0 }
  } catch {}
}

/**
 * 获取物品列表
 * 根据当前 Tab（失物/拾物）、分类筛选和页码请求数据
 */
const fetchItems = async () => {
  loading.value = true
  try {
    const res = await getItems({ type: activeTab.value, categoryId: activeCat.value, page: page.value, pageSize: 8 })
    items.value = res.list; total.value = res.total
  } finally { loading.value = false }
}

/**
 * 搜索跳转
 * 将输入的关键词拼接到路由参数，跳转到失物列表页（带搜索条件）
 */
const goSearch = () => { if (keyword.value.trim()) router.push(`/items/lost?keyword=${keyword.value}`) }

/**
 * 分类筛选切换
 * 点击已选中的分类则取消筛选（置为 null），否则选中该分类
 * 切换分类时重置页码并重新请求数据
 */
const goCat = (id) => { activeCat.value = activeCat.value===id ? null : id; page.value=1; fetchItems() }

/**
 * 物品卡片操作回调
 * 未登录用户跳转到登录页；已登录用户根据物品类型弹出对应弹窗
 * type=0：拾物 → 弹出归还弹窗
 * type≠0：失物 → 弹出认领弹窗
 */
const onAction = (item) => {
  if (!localStorage.getItem('lost_found_token')) { router.push('/login'); return }
  if (item.type===0) { returnItemId.value=item.id; returnVisible.value=true }
  else { claimItemId.value=item.id; claimVisible.value=true }
}

// 监听 Tab 切换，重置页码并重新加载数据
watch(activeTab, () => { page.value=1; fetchItems() })

// 页面挂载时初始化：获取统计数据、分类列表、公告列表，并加载物品
onMounted(async () => {
  fetchStats()
  categories.value = await getCategories().catch(() => [])
  notices.value = await getPublishedNotices().catch(() => [])
  fetchItems()
})
</script>

<style scoped>
/* ==================== 整体布局 ==================== */
.home { padding-top: 64px; min-height: 100vh; }

/* ==================== Hero 头部横幅 ==================== */
.hero { text-align: center; padding: 80px 24px 64px; }
.hero h1 { font-size: 48px; font-weight: 700; letter-spacing: -0.02em; margin-bottom: 8px; color: var(--text); }
.hero h1 span { color: #1D1D1F; }
.hero p { font-size: 17px; color: var(--text-secondary); margin-bottom: 36px; }

/* ==================== 搜索栏 ==================== */
.search {
  max-width: 480px; margin: 0 auto; display: flex; align-items: center;
  background: var(--white); border: 1px solid var(--border); border-radius: 28px;
  padding: 4px 4px 4px 16px; transition: all 0.2s;
}
.search:focus-within { border-color: #1D1D1F; box-shadow: 0 0 0 4px rgba(0,0,0,0.04); }
.s-icon { width: 15px; height: 15px; color: var(--text-tertiary); flex-shrink: 0; }
.search input {
  flex: 1; border: none; background: transparent; padding: 11px 12px;
  font-size: 15px; outline: none; color: var(--text);
}
.search input::placeholder { color: var(--text-tertiary); }
.search button {
  background: #1D1D1F; border: none; color: #fff; padding: 10px 22px;
  border-radius: 24px; font-size: 14px; font-weight: 500; cursor: pointer;
  transition: background 0.15s;
}
.search button:hover { background: #3A3A3C; }

/* ==================== 统计数据卡片 ==================== */
.stats { display: flex; gap: 12px; max-width: 720px; margin: -16px auto 0; padding: 0 24px; }
.stat { flex: 1; text-align: center; padding: 22px 16px; border-radius: var(--radius); background: var(--white); border: 1px solid var(--border); }
.stat strong { display: block; font-size: 28px; font-weight: 700; color: var(--text); margin-bottom: 2px; }
.stat span { font-size: 12px; color: var(--text-secondary); }

/* ==================== 公告通知横条 ==================== */
.notice {
  display: flex; align-items: center; gap: 10px; padding: 14px 18px;
  margin: 20px auto 0; max-width: 720px; border-radius: 28px;
  background: var(--white); border: 1px solid var(--border); cursor: pointer;
  font-size: 13px; color: var(--text); transition: border-color 0.15s;
}
.notice:hover { border-color: #1D1D1F; }
/* 公告前方小圆点指示器 */
.n-dot { width: 7px; height: 7px; border-radius: 50%; background: var(--orange); flex-shrink: 0; }
/* 公告右侧箭头 */
.n-arrow { margin-left: auto; color: var(--text-tertiary); font-size: 18px; }

/* ==================== 区块容器 ==================== */
.section { max-width: 1160px; margin: 0 auto; padding: 40px 24px; }
.sec-head { font-size: 20px; font-weight: 700; letter-spacing: -0.01em; margin-bottom: 14px; }
/* 标题栏同行布局：左侧标题 + 右侧 Tab */
.sec-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }

/* ==================== 分类按钮组 ==================== */
.cats { display: flex; gap: 8px; flex-wrap: wrap; }
.cats button {
  padding: 8px 18px; border-radius: 22px; font-size: 13px; font-weight: 500;
  color: var(--text-secondary); background: var(--white); border: 1px solid var(--border);
  cursor: pointer; transition: all 0.15s;
}
.cats button:hover { border-color: #1D1D1F; color: var(--text); }
/* 选中的分类按钮高亮为深色填充 */
.cats button.active { background: #1D1D1F; color: #fff; border-color: #1D1D1F; }

/* ==================== Tab 选项卡（失物/拾物切换） ==================== */
.tabs { display: flex; gap: 4px; background: #E5E5EA; border-radius: 10px; padding: 3px; }
.tabs button {
  padding: 7px 18px; border-radius: 8px; cursor: pointer; font-size: 13px;
  font-weight: 500; transition: all 0.15s; color: var(--text-secondary);
  border: none; background: none;
}
/* 选中的 Tab 按钮白色卡片凸起效果 */
.tabs button.active { background: #fff; color: var(--text); font-weight: 600; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

/* ==================== 物品卡片网格 ==================== */
.grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
/* 中等屏幕：2 列 */
@media (max-width: 960px) { .grid { grid-template-columns: repeat(2, 1fr); } }
/* 小屏手机端：单列，同时缩小标题字号，统计数据竖向排列 */
@media (max-width: 500px) { .grid { grid-template-columns: 1fr; } .hero h1 { font-size: 32px; } .stats { flex-direction: column; } }
</style>
