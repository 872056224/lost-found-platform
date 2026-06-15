<template>
  <!--
    气泡菜单组件
    使用 Teleport 将菜单传送到 body 层级，避免被父容器裁剪；
    包含一个点击可关闭的半透明遮罩层，以及从右上角弹出的气泡式导航面板。
  -->
  <Teleport to="body">
    <!-- 半透明遮罩层：visible 为 true 时显示，点击遮罩关闭菜单 -->
    <div class="backdrop" v-if="visible" @click="close" />
    <!-- 气泡面板：右上角弹出，通过 open 类控制显隐动画 -->
    <div class="bubble-panel" :class="{open:visible}">
      <!-- show 控制内部气泡的渲染时机，确保退场动画完成后再移除 DOM -->
      <div class="bubbles" v-if="show">
        <!--
          每个导航项渲染为一个圆形气泡 link，
          位置/尺寸由 bubbleStyle(i) 动态计算；
          文字轻微旋转由 rot(i) 提供随机感。
        -->
        <router-link
          v-for="(item, i) in items" :key="i"
          :to="item.to"
          class="bubble"
          :style="bubbleStyle(i)"
          @click="close"
        >
          <span class="bubble-label" :style="{transform:'rotate('+rot(i)+'deg)'}">{{ item.label }}</span>
        </router-link>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, watch, computed } from 'vue'
import { useUserStore } from '@/store/user'
import gsap from 'gsap'

// 通过 v-model 控制菜单的显示/隐藏，父组件传入 Boolean 值
const props = defineProps({ modelValue: Boolean })
// 通过 update:modelValue 事件通知父组件状态变更，实现 v-model 双向绑定
const emit = defineEmits(['update:modelValue'])
// 获取用户 store 实例，用于判断当前用户是否为管理员
const userStore = useUserStore()
// visible 控制遮罩层和面板的显隐（含过渡动画）
// show 控制气泡 DOM 的实际渲染，退场动画完成后再设为 false 以移除 DOM
const visible = ref(false); const show = ref(false)

// 计算属性：根据用户角色动态生成气泡菜单项列表
// 普通用户仅显示 3 项（修改信息、我的失物、我的拾物）
// 管理员额外追加 5 项管理功能（物品审核、认领审核、归还审核、仓库、操作日志）
const items = computed(() => {
  const list = [
    { label: '修改信息', to: '/my/profile' },
    { label: '我的失物', to: '/my/items/lost' },
    { label: '我的拾物', to: '/my/items/found' },
  ]
  if (userStore.isAdmin) list.push(
    { label: '物品审核', to: '/admin/items' },
    { label: '认领审核', to: '/admin/claims' },
    { label: '归还审核', to: '/admin/returns' },
    { label: '仓库', to: '/admin/warehouse' },
    { label: '操作日志', to: '/admin/operation-logs' },
  )
  return list
})

// 预定义的旋转角度数组，用于给气泡文字添加轻微的旋转效果，营造灵动感
const rots = [-5, 4, -3, 6, -4, 5, -3, 6]
// 根据索引返回对应的旋转角度，超出数组长度时循环复用
const rot = (i) => rots[i % rots.length]

// 通过算法为每个气泡生成内联样式（大小略有变化），紧凑排列在右上角
// 使用 cols=2 作为逻辑列数，根据索引计算行(row)和列(col)，使气泡尺寸有微小差异，避免完全统一导致呆板
const bubbleStyle = (i) => {
  const cols = 2
  const row = Math.floor(i / cols) // 当前气泡所在行
  const col = i % cols              // 当前气泡所在列（0 或 1）
  return {
    position: 'relative',
    width: (115 + (i%3)*8) + 'px',  // 宽度在 115px 基础上根据索引微调
    height: (48 + (i%2)*5) + 'px',  // 高度在 48px 基础上根据索引微调
    margin: '6px',
  }
}

// 监听 v-model 绑定的值变化，控制菜单的开/关动画
watch(() => props.modelValue, (v) => {
  if (v) {
    // 打开：先设置可见性和渲染标志，再播放入场动画
    visible.value = true; show.value = true; animIn()
  } else {
    // 关闭：播放退场动画
    animOut()
  }
})

// 入场动画：使用 GSAP 将气泡从 scale(0) 弹入到 scale(1)
// 30ms 延时确保 DOM 已渲染，stagger 使每个气泡错开 30ms 逐个出现
const animIn = () => {
  setTimeout(() => {
    const els = document.querySelectorAll('.bubble-panel .bubble')
    gsap.set(els, { scale: 0, opacity: 0 }) // 初始状态：缩小且透明
    gsap.to(els, {
      scale: 1, opacity: 1, duration: 0.25, ease: 'back.out(2.5)', // 回弹缓动，超出目标再回弹
      stagger: { each: 0.03, from: 'random' } // 随机顺序依次出现
    })
  }, 30)
}

// 退场动画：将气泡缩小并淡出，动画结束后关闭 visible 和 show 并通知父组件
const animOut = () => {
  const els = document.querySelectorAll('.bubble-panel .bubble')
  gsap.to(els, { scale: 0, opacity: 0, duration: 0.1, ease: 'power2.in' }) // 快速缩小的退出动画
  // 等待动画完成（120ms）后重置状态并通知父组件
  setTimeout(() => { visible.value = false; show.value = false; emit('update:modelValue', false) }, 120)
}

// 点击遮罩层或气泡项时关闭菜单，通知父组件更新 v-model 值
const close = () => { emit('update:modelValue', false) }
</script>

<style scoped>
/* ===== 遮罩层 ===== */
/* 全屏半透明遮罩，点击可关闭菜单，z-index 略低于面板 */
.backdrop {
  position: fixed; inset: 0; z-index: 998;
}

/* ===== 气泡面板容器 ===== */
/* 固定在右上角，毛玻璃效果背景，默认透明且不可交互，通过 .open 类切换显隐 */
.bubble-panel {
  position: fixed; top: 72px; right: 24px; z-index: 999;
  max-width: 320px; width: 28vw;
  background: rgba(255,255,255,0.95);
  backdrop-filter: blur(16px); /* 毛玻璃模糊效果 */
  border: 1px solid var(--border);
  border-radius: 20px; padding: 16px;
  box-shadow: 0 12px 40px rgba(0,0,0,0.12);
  opacity: 0; pointer-events: none; transition: opacity 0.15s;
}
/* 面板打开状态：完全可见且可交互 */
.bubble-panel.open { opacity: 1; pointer-events: auto; }

/* ===== 气泡网格布局 ===== */
/* flex 换行布局，气泡居中排列，间距紧凑 */
.bubbles {
  display: flex; flex-wrap: wrap; justify-content: center;
  gap: 2px;
}

/* ===== 单个气泡 ===== */
/* 圆形按钮样式，浅灰色背景，hover 时反色为深色背景白色文字 */
.bubble {
  display: flex; align-items: center; justify-content: center;
  border-radius: 50%; /* 圆形 */
  background: #F5F5F7; color: #1D1D1F;
  border: 1px solid #E5E5EA;
  text-decoration: none; transition: all 0.15s ease;
  will-change: transform; /* 提示浏览器优化 transform 动画性能 */
}
/* 悬停状态：深色背景 + 白色文字 + 轻微放大 */
.bubble:hover {
  background: #1D1D1F; color: #fff; border-color: #1D1D1F;
  transform: scale(1.08) !important; /* !important 用于覆盖行内 GSAP 设置的 transform */
}

/* ===== 气泡内文字 ===== */
/* 加粗、不换行，在圆形气泡内居中显示 */
.bubble-label { font-size: 13px; font-weight: 600; white-space: nowrap; }

/* ===== 移动端适配 ===== */
/* 屏幕宽度 <= 600px 时，面板靠右更近、更宽，文字稍小 */
@media (max-width:600px) {
  .bubble-panel { right: 8px; top: 60px; width: 50vw; max-width: 280px; }
  .bubble-label { font-size: 12px; }
}
</style>
