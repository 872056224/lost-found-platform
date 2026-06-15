<template>
  <!-- 物品详情页：展示失物/拾物完整信息，支持认领/归还申请及管理员审核操作 -->
  <div style="max-width:1000px;margin:0 auto;padding:100px 24px 60px" v-loading="loading" element-loading-background="rgba(13,11,20,0.6)">
    <!-- 物品详情卡片：仅在数据加载完成后显示 -->
    <div class="detail-card" v-if="item">
      <!-- 左侧：物品图片区域 -->
      <div class="left">
        <!-- 有图片时显示缩略图 -->
        <div class="img-box" v-if="item.overviewImage"><img :src="item.overviewImage" :alt="item.title" /></div>
        <!-- 无图片时显示占位图标 -->
        <div class="img-box no-img" v-else>
          <svg viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.2" opacity="0.3"><rect x="5" y="8" width="38" height="32" rx="4"/><circle cx="17" cy="20" r="4"/><path d="M5 34l11-9 7 6 7-8L45 34"/></svg>
          <span>暂无图片</span>
        </div>
      </div>
      <!-- 右侧：物品详细信息及操作按钮 -->
      <div class="right">
        <!-- 物品类型标签：失物(0) / 拾物(非0) -->
        <el-tag :type="item.type===0?'warning':''" effect="dark" size="small">{{ item.type===0?'失物':'拾物' }}</el-tag>
        <!-- 物品状态标签：待审核/待认领/已完成/已驳回/已过期 -->
        <el-tag effect="dark" size="small" style="margin-left:8px" :type="statusType">{{ statusText }}</el-tag>
        <h2>{{ item.title }}</h2>
        <div class="info"><span>分类：</span>{{ item.categoryName }}</div>
        <div class="info"><span>地点：</span>{{ item.location }}</div>
        <div class="info"><span>日期：</span>{{ item.itemDate }}</div>
        <!-- 发布者名称，没有实名则显示"匿名用户" -->
        <div class="info"><span>发布者：</span>{{ item.realName||'匿名用户' }}</div>
        <div class="desc">{{ item.description }}</div>
        <!-- 操作按钮区域 -->
        <div style="margin-top:24px">
          <!-- 普通用户操作：仅在"待认领"状态时显示申请按钮，失物->申请归还，拾物->申请认领 -->
          <el-button v-if="item.status===1" type="primary" @click="handleAction" size="large">{{ item.type===0?'申请归还':'申请认领' }}</el-button>
          <!-- 管理员操作：待审核时可通过/驳回，待认领时可下架 -->
          <template v-if="isAdmin">
            <el-button v-if="item.status===0" type="success" @click="audit(true)">通过</el-button>
            <el-button v-if="item.status===0" type="danger" @click="audit(false)">驳回</el-button>
            <el-button v-if="item.status===1" type="warning" @click="offline">下架</el-button>
          </template>
        </div>
      </div>
    </div>
    <!-- 空状态提示：加载结束且物品不存在时显示 -->
    <el-empty v-if="!loading && !item" description="物品不存在" :image-size="80" />
    <!-- 认领对话框：拾物类型使用 -->
    <ClaimDialog v-model="claimVisible" :item-id="item?.id" @submitted="fetchDetail" />
    <!-- 归还对话框：失物类型使用 -->
    <ReturnDialog v-model="returnVisible" :item-id="item?.id" @submitted="fetchDetail" />
  </div>
</template>

<script setup>
/**
 * ItemDetail.vue — 物品详情页
 * 功能：
 *   1. 根据路由参数加载并展示失物/拾物的完整信息
 *   2. 普通用户可发起归还申请（失物）或认领申请（拾物）
 *   3. 管理员可审核物品（通过/驳回）或下架物品
 */
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getItemDetail, auditItem, offlineItem } from '@/api/item'
import { isAdmin } from '@/utils/auth'
import ClaimDialog from '@/components/ClaimDialog.vue'
import ReturnDialog from '@/components/ReturnDialog.vue'

const route = useRoute(); const router = useRouter()
// 物品详情数据
const item = ref(null)
// 加载状态，用于 v-loading 指令
const loading = ref(false)
// 控制认领对话框显隐（拾物类型使用）
const claimVisible = ref(false)
// 控制归还对话框显隐（失物类型使用）
const returnVisible = ref(false)
// 物品状态码 -> 中文文案映射
const statusMap = {0:'待审核',1:'待认领',2:'已完成',3:'已驳回',4:'已过期'}
// 物品状态码 -> Element UI tag type 映射
const statusTypes = {0:'warning',1:'',2:'success',3:'danger',4:'info'}

/**
 * 计算属性：根据物品 status 返回对应的中文状态文案
 * @returns {string} 状态中文描述，若 item 未加载则返回空字符串
 */
const statusText = computed(() => statusMap[item.value?.status]||'')

/**
 * 计算属性：根据物品 status 返回对应的标签样式类型
 * @returns {string} Element UI tag 的 type 值
 */
const statusType = computed(() => statusTypes[item.value?.status]||'')

/**
 * 获取物品详情数据
 * 根据路由参数中的 id 调用接口，加载成功则更新 item，失败则置为 null
 */
const fetchDetail = async () => { loading.value=true; try{ item.value=await getItemDetail(route.params.id) }catch{item.value=null} finally{ loading.value=false } }

/**
 * 处理用户操作按钮点击
 * 未登录用户跳转登录页；已登录用户根据物品类型打开对应对话框（失物->归还 / 拾物->认领）
 */
const handleAction = () => { if(!localStorage.getItem('lost_found_token')){router.push('/login');return}; if(item.value.type===0)returnVisible.value=true; else claimVisible.value=true }

/**
 * 管理员审核操作：通过或驳回
 * @param {boolean} approved - true 表示通过，false 表示驳回
 * 弹出输入框让管理员填写审核备注/驳回原因，然后调用审核接口
 */
const audit = async (approved) => { try{ await ElMessageBox.prompt(approved?'审核备注':'驳回原因','审核',{confirmButtonText:'确定',inputType:'textarea'}); await auditItem(item.value.id,approved,''); ElMessage.success(approved?'通过':'已驳回'); fetchDetail() }catch{} }

/**
 * 管理员下架操作
 * 先弹出确认框，确认后调用下架接口
 */
const offline = async () => { try{ await ElMessageBox.confirm('确认下架？','提示',{type:'warning'}); await offlineItem(item.value.id); ElMessage.success('已下架'); fetchDetail() }catch{} }

// 组件挂载时自动加载物品详情
onMounted(fetchDetail)
</script>

<style scoped>
/* ===== 详情卡片容器：flex 布局，左侧固定宽度放图片，右侧自适应放信息 ===== */
.detail-card { background:var(--white); border-radius:20px; padding:36px; display:flex; gap:36px; border:1px solid var(--border); }
/* 左侧图片容器：固定宽度380px */
.left { flex:0 0 380px; }
/* 图片盒子：固定高度320px，圆角裁剪 */
.img-box { width:100%; height:320px; background:#F5F5F7; border-radius:12px; overflow:hidden; }
/* 图片填满容器，保持比例裁剪 */
.img-box img { width:100%; height:100%; object-fit:cover; }
/* 无图片占位样式：深色背景，居中显示图标和文字 */
.no-img { display:flex; flex-direction:column; align-items:center; justify-content:center; gap:8px; color:var(--text-tertiary); font-size:13px; background:#1D1D1F; }
.no-img svg { opacity:0.4; }
.no-img span { color:rgba(255,255,255,0.5); }
/* 右侧信息区域：flex:1 占满剩余宽度 */
.right { flex:1; }
.right h2 { font-size:22px; margin:14px 0; font-weight:700; }
/* 信息行样式 */
.info { font-size:14px; color:var(--text-secondary); margin-bottom:6px; }
/* 信息行的标签文字加粗 */
.info span { color:var(--text); font-weight:500; }
/* 物品描述区域：带背景的圆角卡片 */
.desc { margin-top:18px; padding:18px; background:#F5F5F7; border-radius:12px; font-size:14px; line-height:1.8; }
/* 移动端适配：屏幕宽度<=768px 时卡片改为纵向布局 */
@media (max-width:768px) { .detail-card { flex-direction:column; } .left { flex:0 0 auto; } }
</style>
