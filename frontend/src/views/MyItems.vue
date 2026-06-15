<!--
  我的物品页面模板
  - 根据 itemType 切换显示"我的失物"或"我的拾物"
  - 合并展示：自己发布的物品 + 自己发起的申请（认领/归还）
  - 使用手风琴折叠展开方式展示详情
-->
<template>
  <!-- 页面容器，顶部留出导航栏空间 -->
  <div class="page-container" style="padding-top:80px">
    <!-- 页面标题，根据 itemType 动态切换 -->
    <h2 style="font-size:22px;font-weight:700;margin-bottom:20px">{{ itemType===0?'我的失物':'我的拾物' }}</h2>
    <!-- 页面副标题说明 -->
    <p style="font-size:13px;color:var(--text-secondary);margin-bottom:24px">
      {{ itemType===0 ? '包含你发布的失物+你去认领的拾物' : '包含你发布的拾物+你去归还的失物' }}
    </p>

    <!-- 加载状态容器，数据加载中显示 loading 遮罩 -->
    <div v-loading="loading" element-loading-background="rgba(245,245,247,0.7)">
      <!-- 空数据提示：加载完成且无数据时显示 -->
      <el-empty v-if="!loading && allItems.length===0" :description="'暂无'+(itemType===0?'失物':'拾物')+'记录'" />

      <!-- 遍历合并后的物品列表，每项为一个可折叠的卡片 -->
      <div v-for="block in allItems" :key="block.key" class="item-block">
        <!-- 卡片头部：点击可展开/收起详情 -->
        <div class="item-head" @click="toggle(block.key)">
          <div style="flex:1;display:flex;align-items:center;gap:10px">
            <!-- 来源标签：区分"我发布的"还是"我申请的" -->
            <span class="section-tag" :class="block.section==='mine'?'tag-mine':'tag-app'">
              {{ block.section==='mine' ? (itemType===0?'我发布的失物':'我发布的拾物') : (itemType===0?'我认领的拾物':'我归还的失物') }}
            </span>
            <!-- 物品标题 -->
            <span class="item-title">{{ block.title }}</span>
            <!-- 状态标签 -->
            <el-tag :type="stag(block.status)" size="small">{{ block.statusText }}</el-tag>
          </div>
          <!-- 发布时间 -->
          <span style="font-size:12px;color:var(--text-tertiary)">{{ fmt(block.time) }}</span>
          <!-- 展开/收起箭头指示器 -->
          <span style="margin-left:8px;font-size:18px;color:var(--text-tertiary)">{{ expanded===block.key?'▾':'▸' }}</span>
        </div>

        <!-- 展开的详情区域 -->
        <div v-if="expanded===block.key" class="item-detail">
          <!-- 我发布的物品：显示物品详情和收到的申请列表 -->
          <template v-if="block.section==='mine'">
            <!-- 物品基本描述信息 -->
            <div style="padding:14px 18px;font-size:13px;color:var(--text-secondary)">
              <p>{{ block.description }}</p>
              <p style="margin-top:4px">{{ block.location }} · {{ block.itemDate }}</p>
            </div>
            <!-- 收到的申请列表（认领/归还申请） -->
            <div v-if="block.apps && block.apps.length" class="apps">
              <div v-for="app in block.apps" :key="app.id" class="app-row">
                <div class="app-info">
                  <!-- 申请人和申请类型 -->
                  <span>{{ app.type===0?'认领人':'归还人' }}：{{ app.applicantName||'匿名' }}</span>
                  <!-- 申请审核状态 -->
                  <el-tag :type="app.status===1?'success':app.status===2?'danger':''" size="small">
                    {{ app.status===0?'待审核':app.status===1?'已通过':'已驳回' }}
                  </el-tag>
                  <!-- 审核通过后显示联系方式 -->
                  <span v-if="app.status===1 && app.contact" class="contact">
                    📞 {{ app.contact }}
                    <!-- resolutionType=0: 交换联系方式；=1: 仓库转交由管理员处理 -->
                    <span v-if="app.resolutionType===0">（对方联系方式）</span>
                    <span v-else-if="app.resolutionType===1">（请联系管理员取件）</span>
                  </span>
                  <!-- 待审核时提示审核后可见 -->
                  <span v-else-if="app.status===0" style="color:var(--text-tertiary);font-size:12px">审核后可见联系方式</span>
                </div>
                <!-- 申请时间 -->
                <span style="font-size:12px;color:var(--text-tertiary)">{{ fmt(app.createTime) }}</span>
              </div>
            </div>
            <!-- 无申请时的空状态提示 -->
            <div v-else style="padding:14px 18px;color:var(--text-tertiary);font-size:13px">暂无申请</div>
          </template>

          <!-- 我发起的申请（认领他人拾物 / 归还他人失物） -->
          <template v-else>
            <div style="padding:14px 18px;font-size:13px;color:var(--text-secondary)">
              <p>{{ block.description }}</p>
              <p style="margin-top:4px">{{ block.location }} · {{ block.itemDate }}</p>
              <!-- 我的申请审核状态 -->
              <div style="margin-top:8px">
                <span>我的申请状态：</span>
                <el-tag :type="block.appStatus===1?'success':block.appStatus===2?'danger':''" size="small">
                  {{ block.appStatus===0?'待审核':block.appStatus===1?'已通过':'已驳回' }}
                </el-tag>
                <!-- 交付方式说明 -->
                <span v-if="block.resolutionType===0" style="margin-left:8px;font-size:12px;color:var(--text-secondary)">交付方式：交换联系方式</span>
                <span v-else-if="block.resolutionType===1" style="margin-left:8px;font-size:12px;color:var(--text-secondary)">交付方式：仓库转交</span>
              </div>
              <!-- 审核通过后显示对方/管理员联系方式 -->
              <div v-if="block.appStatus===1" style="margin-top:8px">
                <!-- resolutionType=1: 仓库转交，需联系管理员 -->
                <span v-if="block.publisherPhone && block.resolutionType===1" class="contact">📞 请联系管理员取件：{{ block.publisherPhone }}</span>
                <!-- resolutionType=0: 交换联系方式，直接显示对方电话 -->
                <span v-else-if="block.publisherPhone && block.resolutionType===0" class="contact">📞 对方联系方式：{{ block.publisherPhone }}</span>
                <!-- 无电话时由管理员协调 -->
                <span v-else style="color:var(--text-tertiary);font-size:12px">联系方式由管理员协调</span>
              </div>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
/**
 * MyItems.vue — 我的物品页面
 * 功能：展示当前用户发布的失物/拾物以及相关申请记录
 * - itemType=0: 失物模式（我发布的失物 + 我认领他人拾物的申请）
 * - itemType=1: 拾物模式（我发布的拾物 + 我归还他人失物的申请）
 */
import { ref, onMounted, computed, watch } from 'vue'
import { getMyItems } from '@/api/item'
import request from '@/api/request'

// Props 定义：父组件传入的物品类型（0=失物，1=拾物）
const props = defineProps({ itemType: Number })

// 我发布的物品列表
const items = ref([])
// 我发起的申请列表
const apps = ref([])
// 数据加载状态
const loading = ref(false)
// 当前展开的卡片 key（null 表示全部收起）
const expanded = ref(null)

// 物品状态码到中文文本的映射表
const smap = {0:'待审核',1:'待认领',2:'已完成',3:'已驳回',4:'已过期'}

/**
 * 根据状态码返回 Element Plus tag 组件的 type 属性值
 * @param {number} s - 状态码
 * @returns {string} Element UI tag 类型（'warning'|''|'success'|'danger'|'info'）
 */
const stag = (s) => ({0:'warning',1:'',2:'success',3:'danger',4:'info'}[s])

/**
 * 格式化日期字符串，将 ISO 时间转换为 "YYYY-MM-DD HH:mm" 格式
 * @param {string} d - ISO 日期字符串
 * @returns {string} 格式化后的日期字符串，如 "2024-01-15 14:30"
 */
const fmt = (d) => d ? d.replace('T',' ').substring(0,16) : ''

/**
 * 切换卡片的展开/收起状态
 * 点击同一卡片：收起；点击不同卡片：展开新卡片
 * @param {string} key - 卡片唯一标识
 */
const toggle = (key) => { expanded.value = expanded.value===key ? null : key }

/**
 * 计算属性：构建合并后的统一展示列表
 * 将我发布的物品和我发起的申请合并为一个数组，按时间倒序排列
 * 每个 block 包含 section 字段区分来源（'mine'=我的发布，'application'=我的申请）
 */
const allItems = computed(() => {
  const blocks = []

  // 1. 将我发布的物品加入列表
  items.value.forEach(item => {
    // 根据物品类型和状态生成更精确的状态文本（失物待归还 / 拾物待认领）
    const st = (item.status===1 && item.type===0) ? '待归还'
            : (item.status===1 && item.type===1) ? '待认领'
            : smap[item.status]||''
    blocks.push({
      key: 'item-'+item.id,
      section: 'mine',
      title: item.title,
      status: item.status,
      statusText: st,
      time: item.createTime,
      description: item.description,
      location: item.location,
      itemDate: item.itemDate,
      apps: item._apps || [], // 该物品收到的申请列表
    })
  })

  // 2. 将我发起的申请加入列表
  apps.value.forEach(app => {
    // app.status 是我申请的审核状态
    const st = app.status
    blocks.push({
      key: 'app-'+app.id,
      section: 'application',
      title: app.itemTitle || '物品',
      status: app.itemStatus, // 物品本身的发布状态
      statusText: smap[app.itemStatus]||'',
      time: app.createTime,
      description: app.description || '',
      location: '',
      itemDate: '',
      appStatus: app.status, // 我的申请审核状态
      resolutionType: app.resolutionType, // 交付方式
      publisherPhone: app.publisherPhone || '',
    })
  })

  // 按时间倒序排列，最新的在前
  return blocks.sort((a,b) => new Date(b.time) - new Date(a.time))
})

/**
 * 获取所有数据的主方法
 * 并行请求：
 * 1. 获取我发布的物品（按 itemType 过滤）
 * 2. 获取我物品下收到的申请
 * 3. 获取我发起的申请（认领/归还）
 */
const fetch = async () => {
  loading.value = true
  try {
    // 1. 获取我发布的物品列表（分页获取前50条）
    const res = await getMyItems({ type: props.itemType, page: 1, pageSize: 50 })
    const itemList = res.list || []

    // 2. 如果有发布的物品，批量查询这些物品收到的申请
    if (itemList.length > 0) {
      const itemIds = itemList.map(i => i.id)
      try {
        const aRes = await request.get('/applications/by-items', { params: { itemIds: itemIds.join(',') } })
        // 将申请按 itemId 分组挂载到对应的物品上
        itemList.forEach(item => { item._apps = (aRes||[]).filter(a => a.itemId===item.id) })
      } catch {
        // 获取申请失败时，所有物品的申请列表置空
        itemList.forEach(item => { item._apps = [] })
      }
    }
    items.value = itemList

    // 3. 获取我发起的申请
    // itemType=0（失物页）→ 查询 type=0（我的认领申请）
    // itemType=1（拾物页）→ 查询 type=1（我的归还申请）
    const appType = props.itemType === 0 ? 0 : 1  // lost→claims, found→returns
    const aRes = await request.get('/applications/my', { params: { type: appType, page: 1, pageSize: 50 } })
    apps.value = aRes.list || []
  } finally {
    // 无论成功或失败，最终关闭 loading 状态
    loading.value = false
  }
}

// 组件挂载时首次获取数据
onMounted(fetch)

/**
 * 监听 itemType 变化，当父组件切换失物/拾物标签时：
 * - 清空旧数据
 * - 重置展开状态
 * - 重新请求对应类型的数据
 */
watch(() => props.itemType, () => { items.value=[]; apps.value=[]; expanded.value=null; fetch() })
</script>

<style scoped>
/* 页面容器：居中，最大宽度 900px */
.page-container { max-width:900px; margin:0 auto; padding:24px; }
/* 物品卡片：白色背景，圆角边框 */
.item-block { background:#fff; border:1px solid var(--border); border-radius:12px; margin-bottom:10px; overflow:hidden; }
/* 卡片头部：flex 布局，点击展开/收起，hover 时有浅色背景过渡 */
.item-head { display:flex; align-items:center; padding:16px 18px; cursor:pointer; transition:background 0.15s; }
.item-head:hover { background:#FAFAFA; }
/* 物品标题文字 */
.item-title { font-weight:600; font-size:15px; }
/* 来源标签基础样式（我发布的 / 我申请的） */
.section-tag { padding:2px 8px; border-radius:4px; font-size:11px; font-weight:600; }
/* "我发布的"标签：深色背景白色文字 */
.tag-mine { background:#1D1D1F; color:#fff; }
/* "我申请的"标签：浅灰色背景 */
.tag-app { background:var(--border); color:var(--text-secondary); }
/* 展开的详情区域：顶部边框分隔，浅灰背景 */
.item-detail { border-top:1px solid var(--border); background:#FAFAFB; }
/* 申请列表容器 */
.apps { padding:0; }
/* 单条申请记录：两端对齐 flex 布局 */
.app-row { display:flex; align-items:center; justify-content:space-between; padding:14px 18px; border-bottom:1px solid var(--border); }
/* 最后一条申请去掉底部边框 */
.app-row:last-child { border-bottom:none; }
/* 申请信息区域：flex 换行布局 */
.app-info { display:flex; align-items:center; gap:10px; flex-wrap:wrap; font-size:13px; }
/* 联系方式文字：蓝色加粗突出显示 */
.contact { color:var(--blue); font-weight:500; }
</style>
