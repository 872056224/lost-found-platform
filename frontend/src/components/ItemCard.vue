<template>
  <!-- 物品卡片，点击跳转详情页 -->
  <div class="card" @click="goDetail">
    <!-- 卡片图片区域：无图片时添加 no-img 样式占位 -->
    <div class="card-img" :class="{ 'no-img': !item.overviewImage }">
      <!-- 有概览图时才渲染图片，否则显示纯色背景占位 -->
      <img v-if="item.overviewImage" :src="item.overviewImage" :alt="item.title" />
      <!-- Lost/Found badge：左上角类型标签，type=0 为失物（绿），其他为拾物（蓝） -->
      <span class="type-badge" :class="item.type===0?'lost':'found'">{{ item.type===0?'失物':'拾物' }}</span>
    </div>
    <!-- 卡片正文区域 -->
    <div class="card-body">
      <!-- 顶部：标题 + 状态标签 -->
      <div class="body-top">
        <h3>{{ item.title }}</h3>
        <!-- 状态标签，动态类名 st0~st4 对应不同状态颜色 -->
        <span class="status-tag" :class="'st'+item.status">{{ statusLabel }}</span>
      </div>
      <!-- 物品位置 -->
      <p class="meta">{{ item.location }}</p>
      <!-- 物品日期 -->
      <p class="meta">{{ item.itemDate }}</p>
      <!-- 底部：发布时间 + 操作按钮 -->
      <div class="footer">
        <!-- 相对时间（如"3小时前"） -->
        <span class="time">{{ timeAgo }}</span>
        <!-- 仅 status=1（待认领）时显示操作按钮，阻止冒泡防止触发卡片点击 -->
        <button v-if="item.status===1" class="act" @click.stop="$emit('action', item)">
          {{ item.type===0?'归还':'认领' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
// ============================================================
// ItemCard 组件 —— 单个失物/拾物卡片展示
// 接收 item 对象，展示概览图、标题、位置、日期等信息
// 支持卡片点击跳转详情、操作按钮触发 action 事件
// ============================================================
import { computed } from 'vue'
import { useRouter } from 'vue-router'

// -------- Props --------
// 接收父组件传入的物品数据对象
const props = defineProps({ item: Object })

// -------- 常量 --------
// 物品状态码到中文名称的映射表
const statusMap = {0:'待审核',1:'待认领',2:'已完成',3:'已驳回',4:'已过期'}

// -------- Emits --------
// 向父组件暴露 action 事件，用于处理"归还/认领"操作
defineEmits(['action'])

// -------- Router --------
const router = useRouter()

// -------- 方法 --------
// 跳转到物品详情页
const goDetail = () => router.push(`/items/${props.item.id}`)

// -------- Computed --------
// 计算当前物品的状态文案
// 特殊处理：失物(type=0)且状态为"待认领"(status=1)时显示"待归还"
const statusLabel = computed(() => {
  if (props.item.status === 1 && props.item.type === 0) return '待归还'
  return statusMap[props.item.status] || ''
})

// 计算发布时间距离现在的相对时间描述
// 小于1小时显示"刚刚"，小于24小时显示"X小时前"，否则显示"X天前"
const timeAgo = computed(() => {
  // 计算时间差（毫秒）
  const diff = Date.now() - new Date(props.item.createTime).getTime()
  // 转换为小时数
  const h = Math.floor(diff/3600000)
  if (h<1) return '刚刚'; if (h<24) return h+'小时前'; return Math.floor(h/24)+'天前'
})
</script>

<style scoped>
/* ========== 卡片容器 ========== */
.card {
  background: var(--card); border-radius: var(--radius); overflow: hidden;
  border: 1px solid var(--border); cursor: pointer;
  transition: all 0.2s ease;
}
/* 悬停时上移 3px，增加阴影和边框加深，提供微交互反馈 */
.card:hover { transform: translateY(-3px); box-shadow: var(--shadow-hover); border-color: var(--border-dark); }

/* ========== 图片区域 ========== */
.card-img {
  height: 200px; position: relative; display: flex; align-items: center; justify-content: center;
  background: #E8E8ED; overflow: hidden; /* 默认浅灰背景占位 */
}
/* 图片填满容器，cover 裁切保持比例 */
.card-img img { width: 100%; height: 100%; object-fit: cover; }
/* 无图片时使用更深的灰色背景 */
.card-img.no-img { background: #D1D1D6; }

/* ========== 类型徽章（失物/拾物） ========== */
.type-badge {
  position: absolute; top: 10px; left: 10px;
  padding: 3px 10px; border-radius: 6px; font-size: 11px; font-weight: 600;
  background: rgba(255,255,255,0.85); backdrop-filter: blur(8px); /* 半透明毛玻璃效果 */
  color: #1D1D1F; border: 1px solid rgba(0,0,0,0.08); z-index: 2;
}

/* ========== 卡片正文 ========== */
.card-body { padding: 14px 16px 16px; }
/* 顶部区域：标题 + 状态标签，flex 布局两端对齐 */
.body-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; margin-bottom: 4px; }
/* 标题单行溢出省略 */
.body-top h3 { font-size: 15px; font-weight: 600; color: var(--text); flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

/* ========== 状态标签（Apple 风格） ========== */
.status-tag {
  padding: 2px 8px; border-radius: 5px; font-size: 11px; font-weight: 600;
  color: #FFFFFF; flex-shrink: 0; white-space: nowrap;
}
/* 各状态对应颜色 */
.st0 { background: #B08800; }  /* 待审核 - amber 琥珀色 */
.st1 { background: #0071E3; }  /* 待认领 - blue 蓝色 */
.st2 { background: #248A3D; }  /* 已完成 - green 绿色 */
.st3 { background: #D42A21; }  /* 已驳回 - red 红色 */
.st4 { background: #6E6E73; }  /* 已过期 - gray 灰色 */

/* ========== 元信息和底部 ========== */
.meta { font-size: 12px; color: var(--text-secondary); margin-bottom: 1px; } /* 位置、日期等次要信息 */
.footer { display: flex; justify-content: space-between; align-items: center; margin-top: 10px; }
.time { font-size: 11px; color: var(--text-tertiary); } /* 相对时间文案 */
/* 操作按钮（归还/认领） */
.act {
  padding: 5px 14px; border-radius: 16px; font-size: 12px; font-weight: 500;
  border: 1px solid #1D1D1F; background: transparent; color: #1D1D1F;
  cursor: pointer; transition: all 0.15s;
}
/* 悬停时反色：深色背景 + 白色文字 */
.act:hover { background: #1D1D1F; color: #fff; }
</style>
