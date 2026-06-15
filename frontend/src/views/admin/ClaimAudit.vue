<template>
  <div class="page-container">
    <h2 class="page-title">认领审核</h2>

    <!-- 认领申请列表表格 -->
    <el-table :data="claims" v-loading="loading" stripe>
      <el-table-column prop="itemTitle" label="物品" min-width="140" />
      <el-table-column prop="applicantName" label="申请人" width="100" />
      <el-table-column label="联系方式" width="120"><template #default="{row}">{{ row.contact }}</template></el-table-column>
      <el-table-column label="申请时间" width="160"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="showDetail(row)">审核</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 无数据时显示空状态提示 -->
    <el-empty v-if="!loading && claims.length===0" description="暂无待审核认领" />

    <!-- 审核弹窗：左右两栏对比物品信息与认领人描述 -->
    <el-dialog v-model="visible" title="认领审核（非公开信息比对）" width="960px" v-if="detail" @close="detail=null">
      <el-row :gutter="20">
        <!-- 左侧：发布人提供的物品非公开信息 -->
        <el-col :span="12">
          <el-card shadow="never">
            <template #header><strong>物品信息（发布人提供）</strong></template>
            <p><strong>公开描述：</strong>{{ detail.itemDescription }}</p>
            <p><strong>隐藏地点：</strong>{{ detail.itemSecretLocation }}</p>
            <p><strong>隐藏时间：</strong>{{ fmt(detail.itemSecretTime) }}</p>
            <p><strong>隐藏特征：</strong>{{ detail.itemSecretDetail }}</p>
            <!-- 物品总览图 -->
            <div v-if="detail.itemOverviewImage" style="margin-top:8px">
              <strong>总览图：</strong>
              <el-image :src="detail.itemOverviewImage" style="width:100%;max-height:200px;border-radius:6px;margin-top:4px" fit="contain" :preview-src-list="[detail.itemOverviewImage]" />
            </div>
            <!-- 物品细节图轮播 -->
            <div v-if="detailImages.length > 0" style="margin-top:12px">
              <strong>细节图（{{ detailImages.length }}张）：</strong>
              <div style="display:flex;align-items:center;gap:8px;margin-top:4px">
                <el-button size="small" :disabled="detailImgIdx===0" @click="detailImgIdx--">‹ 上一张</el-button>
                <el-image :src="detailImages[detailImgIdx]" style="width:100%;max-height:240px;border-radius:6px" fit="contain" :preview-src-list="detailImages" />
                <el-button size="small" :disabled="detailImgIdx>=detailImages.length-1" @click="detailImgIdx++">下一张 ›</el-button>
              </div>
              <!-- 当前图片序号指示 -->
              <span style="font-size:12px;color:var(--text-lighter)">{{ detailImgIdx+1 }} / {{ detailImages.length }}</span>
            </div>
          </el-card>
        </el-col>

        <!-- 右侧：认领人提供的描述信息 -->
        <el-col :span="12">
          <el-card shadow="never">
            <template #header><strong>认领人描述</strong></template>
            <p><strong>非外观描述：</strong>{{ detail.description }}</p>
            <p><strong>联系方式：</strong>{{ detail.contact }}</p>
            <p><strong>申请人：</strong>{{ detail.applicantName }}</p>
          </el-card>
        </el-col>
      </el-row>

      <!-- 弹窗底部操作按钮 -->
      <template #footer>
        <el-button @click="visible=false">关闭</el-button>
        <el-button type="danger" @click="doAudit(false)">驳回</el-button>
        <el-button type="success" @click="doAudit(true)">通过审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAuditList, getAuditDetail, auditApplication } from '@/api/claim'
import { getDetailImages } from '@/api/item'

// ==================== 响应式状态 ====================

/** 认领申请列表数据 */
const claims = ref([])
/** 列表加载状态 */
const loading = ref(false)
/** 审核弹窗是否可见 */
const visible = ref(false)
/** 当前审核详情对象 */
const detail = ref(null)
/** 当前物品的细节图列表 */
const detailImages = ref([])
/** 细节图轮播当前索引 */
const detailImgIdx = ref(0)

/**
 * 格式化日期字符串，将 ISO 格式转为 "YYYY-MM-DD HH:mm" 显示
 * @param {string} d - ISO 日期字符串
 * @returns {string} 格式化后的日期字符串
 */
const fmt = (d) => d ? d.replace('T',' ').substring(0,16) : ''

// ==================== 方法 ====================

/**
 * 获取待审核的认领申请列表
 * type=0 表示认领类型，status=0 表示待审核状态
 */
const fetchList = async () => {
  loading.value = true
  try { claims.value = (await getAuditList({type:0, status:0, pageSize:50})).list }
  finally { loading.value = false }
}

/**
 * 打开审核详情弹窗，同时加载物品细节图
 * @param {Object} row - 当前行的认领申请数据
 */
const showDetail = async (row) => {
  // 重置弹窗状态
  detail.value = null; detailImages.value = []; detailImgIdx.value = 0
  // 获取审核详情（含物品非公开信息与认领人描述）
  const d = await getAuditDetail(row.id)
  detail.value = d

  // 加载物品细节图，加载失败时设为空数组避免页面异常
  try {
    const imgs = await getDetailImages(d.itemId)
    detailImages.value = Array.isArray(imgs) ? imgs : []
  } catch { detailImages.value = [] }

  visible.value = true
}

/**
 * 执行审核操作（通过或驳回）
 * 审核通过时备注可选，驳回时原因必填
 * @param {boolean} approved - true 表示通过，false 表示驳回
 */
const doAudit = async (approved) => {
  try {
    let remark = ''
    if (approved) {
      // 通过审核：弹出输入框，备注为可选内容
      const { value } = await ElMessageBox.prompt('审核备注（可选）', '通过审核', { confirmButtonText:'确定' })
      remark = value || ''
    } else {
      // 驳回：弹出文本域输入框，原因必填，未填写时提示并中止
      const { value } = await ElMessageBox.prompt('驳回原因（必填）', '驳回', { confirmButtonText:'确定', inputType:'textarea' })
      if (!value) { ElMessage.warning('请填写驳回原因'); return }
      remark = value
    }
    // 提交审核结果到后端
    await auditApplication(detail.value.id, { approved, remark })
    ElMessage.success(approved ? '审核通过' : '已驳回')
    visible.value = false
    // 刷新列表以反映最新审核状态
    fetchList()
  } catch {} // 用户取消弹窗时不报错，静默处理
}

// ==================== 生命周期 ====================

/** 组件挂载后自动加载待审核列表 */
onMounted(fetchList)
</script>
<style scoped>
.page-container { max-width: 1100px; margin: 0 auto; padding: 24px; }
.page-title { font-size: 20px; margin-bottom: 16px; }
/* 卡片头部背景与内边距 */
:deep(.el-card__header) { background: #FAFBFC; font-size: 14px; padding: 10px 16px; }
p { margin-bottom: 6px; font-size: 13px; line-height: 1.7; }
</style>
