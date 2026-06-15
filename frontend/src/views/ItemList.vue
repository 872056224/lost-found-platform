<template>
  <!-- 页面容器：顶部留出导航栏空间 -->
  <div class="page-container" style="padding-top:80px">
    <!-- 页面标题：根据type切换失物/拾物广场 -->
    <h2 style="font-size:28px;font-weight:700;margin-bottom:24px">{{ type===0?'失物广场':'拾物广场' }}</h2>

    <!-- ==================== 筛选条件区域 ==================== -->
    <div class="filters">
      <!-- 关键词搜索框 -->
      <el-input v-model="keyword" placeholder="搜索..." style="width:180px" clearable @change="search" />
      <!-- 分类下拉筛选 -->
      <el-select v-model="categoryId" placeholder="分类" clearable style="width:130px" @change="search">
        <el-option label="全部分类" :value="null" />
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <!-- 状态下拉筛选：管理员可见"待审核"和"已驳回" -->
      <el-select v-model="status" placeholder="状态" clearable style="width:130px" @change="search">
        <el-option label="全部状态" :value="null" />
        <el-option v-if="isAdmin" label="待审核" :value="0" />
        <el-option label="待认领" :value="1" />
        <el-option label="已完成" :value="2" />
        <el-option v-if="isAdmin" label="已驳回" :value="3" />
      </el-select>
      <!-- 开始日期选择器 -->
      <el-date-picker v-model="startDate" type="date" placeholder="开始日期"
        style="width:150px" @change="search" />
      <span style="color:var(--text-tertiary);line-height:32px">至</span>
      <!-- 结束日期选择器 -->
      <el-date-picker v-model="endDate" type="date" placeholder="结束日期"
        style="width:150px" @change="search" />
    </div>

    <!-- ==================== 物品卡片网格 ==================== -->
    <div class="grid" v-loading="loading" element-loading-background="rgba(245,245,247,0.7)">
      <!-- 使用ItemCard组件渲染每个物品，点击时触发onAction -->
      <ItemCard v-for="item in items" :key="item.id" :item="item" @action="onAction" />
    </div>
    <!-- 数据加载完成且无结果时，显示空状态提示 -->
    <el-empty v-if="!loading && items.length===0" description="暂无物品" />
    <!-- 分页器：仅在总数超过首页容量时显示，每页12条 -->
    <div style="text-align:center;margin-top:24px" v-if="total>12">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="12" v-model:current-page="page" @change="fetchItems" />
    </div>

    <!-- 认领对话框（拾物广场） -->
    <ClaimDialog v-model="claimVisible" :item-id="claimItemId" @submitted="fetchItems" />
    <!-- 归还对话框（失物广场） -->
    <ReturnDialog v-model="returnVisible" :item-id="returnItemId" @submitted="fetchItems" />
  </div>
</template>

<script setup>
/**
 * ItemList.vue - 物品广场页面
 *
 * 根据 props.type 区分失物广场（type=0）和拾物广场（type=1）
 * 支持按关键词、分类、状态、日期范围筛选物品
 * 提供认领/归还操作入口，管理员可查看待审核和已驳回状态的物品
 */
import { ref, onMounted, watch, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getItems } from '@/api/item'
import { getCategories } from '@/api/category'
import { isAdmin } from '@/utils/auth'
import ItemCard from '@/components/ItemCard.vue'
import ClaimDialog from '@/components/ClaimDialog.vue'
import ReturnDialog from '@/components/ReturnDialog.vue'

// 接收父组件传入的type属性：0=失物，1=拾物
const props = defineProps({ type: Number })
const router = useRouter(); const route = useRoute()

// ==================== 响应式状态 ====================
const categories = ref([])   // 分类列表（全部类型共用）
const items = ref([])        // 当前页物品数据
const total = ref(0)         // 符合筛选条件的物品总数
const page = ref(1)          // 当前页码，默认第1页
const loading = ref(false)   // 是否正在加载数据

// ==================== 筛选条件 ====================
const keyword = ref('')      // 关键词搜索
const categoryId = ref(null) // 选中分类id，null表示全部分类
const status = ref(null)     // 选中状态，null表示全部状态
const startDate = ref(null)  // 日期范围起始
const endDate = ref(null)    // 日期范围结束

// ==================== 对话框控制 ====================
const claimVisible = ref(false)   // 认领对话框是否可见（拾物广场用）
const claimItemId = ref(null)     // 当前认领的物品id
const returnVisible = ref(false)  // 归还对话框是否可见（失物广场用）
const returnItemId = ref(null)    // 当前归还/挂失声明的物品id

// 隐藏已过期物品（status=4）的处理逻辑：
// ——由 API 层 getItems 的筛选参数控制，非管理员请求默认排除 status=4 的记录——

/**
 * 获取物品列表
 * 根据当前筛选条件和分页参数，调用接口拉取数据
 * 将返回的 list 赋值给 items，total 赋值给 total
 */
const fetchItems = async () => {
  loading.value = true
  try {
    // 构造查询参数，过滤掉为空的筛选条件
    const params = {
      type: props.type,
      categoryId: categoryId.value || undefined,
      status: status.value !== null ? status.value : undefined,
      keyword: keyword.value || undefined,
      page: page.value, pageSize: 12
    }
    // 将日期转换为 YYYY-MM-DD 格式的字符串
    if (startDate.value) params.startDate = new Date(startDate.value).toISOString().split('T')[0]
    if (endDate.value) params.endDate = new Date(endDate.value).toISOString().split('T')[0]
    const res = await getItems(params)
    items.value = res.list; total.value = res.total
  } finally { loading.value = false } // 无论成功失败，最终都要关闭loading
}

/**
 * 搜索/筛选触发函数
 * 重置到第1页后重新拉取数据
 */
const search = () => { page.value = 1; fetchItems() }

/**
 * 物品点击操作回调
 * 未登录用户跳转登录页；已登录用户根据物品类型弹出对应对话框：
 * - 失物（type=0）：弹出归还声明对话框
 * - 拾物（type=1）：弹出认领对话框
 */
const onAction = (item) => {
  // 未登录则跳转登录页
  if (!localStorage.getItem('lost_found_token')) { router.push('/login'); return }
  // 失物：失主想要归还，弹出归还对话框
  if (item.type===0) { returnItemId.value=item.id; returnVisible.value=true }
  // 拾物：捡到者想要认领，弹出认领对话框
  else { claimItemId.value=item.id; claimVisible.value=true }
}

/**
 * 组件挂载生命周期
 * - 加载全部分类列表
 * - 如果 URL 中带有 category 参数，则将其作为默认筛选条件
 * - 拉取物品列表
 */
onMounted(async () => {
  // 加载分类，失败时回退为空数组
  categories.value = await getCategories().catch(() => [])
  // 从路由query中取出分类参数，用于外部链接跳转到指定分类
  const catParam = route.query.category
  if (catParam) categoryId.value = parseInt(catParam)
  fetchItems()
})

/**
 * 监听 type 属性变化（例如从失物广场切换到拾物广场）
 * 切换时重置所有筛选条件和分页，重新加载数据
 */
watch(() => props.type, () => { page.value = 1; categoryId.value = null; status.value = null; keyword.value = ''; startDate.value = null; endDate.value = null; fetchItems() })
</script>

<style scoped>
/* 筛选条件区域：水平排列，自动换行，垂直居中对齐 */
.filters { display: flex; gap: 10px; margin-bottom: 20px; flex-wrap: wrap; align-items: center; }
/* 物品卡片网格：默认4列布局 */
.grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
/* 中等屏幕（平板）：降为2列 */
@media (max-width:960px) { .grid { grid-template-columns: repeat(2, 1fr); } }
/* 小屏幕（手机）：降为单列 */
@media (max-width:500px) { .grid { grid-template-columns: 1fr; } }
</style>
