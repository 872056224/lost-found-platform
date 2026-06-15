<template>
  <div class="page-container">
    <h2 class="page-title">归还审核</h2>
    <el-table :data="returns" v-loading="loading" stripe>
      <el-table-column prop="itemTitle" label="失物" min-width="140" />
      <el-table-column prop="applicantName" label="归还人" width="100" />
      <el-table-column prop="contact" label="联系方式" width="120" />
      <el-table-column label="交付方式" width="140">
        <template #default="{row}">{{ row.resolutionType===0?'交换联系方式':'仓库转交' }}</template>
      </el-table-column>
      <el-table-column label="申请时间" width="160"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button size="small" type="success" @click="doAudit(row, true)">通过</el-button>
          <el-button size="small" type="danger" @click="doAudit(row, false)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && returns.length===0" description="暂无待审核归还" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAuditList, auditApplication } from '@/api/claim'

const returns = ref([]); const loading = ref(false)
const fmt = (d) => d ? d.replace('T',' ').substring(0,16) : ''

const fetchList = async () => {
  loading.value = true
  try { returns.value = (await getAuditList({type:1, status:0, pageSize:50})).list }
  finally { loading.value = false }
}

const doAudit = async (row, approved) => {
  try {
    let remark = ''
    if (approved) {
      const { value } = await ElMessageBox.prompt('审核备注（可选）', '通过审核', { confirmButtonText:'确定' })
      remark = value || ''
    } else {
      const { value } = await ElMessageBox.prompt('驳回原因（必填）', '驳回', { confirmButtonText:'确定', inputType:'textarea' })
      if (!value) { ElMessage.warning('请填写驳回原因'); return }
      remark = value
    }
    await auditApplication(row.id, { approved, remark })
    ElMessage.success(approved ? '审核通过' : '已驳回')
    fetchList()
  } catch {}
}

onMounted(fetchList)
</script>
<style scoped>
.page-container { max-width: 1100px; margin: 0 auto; padding: 24px; }
.page-title { font-size: 20px; margin-bottom: 16px; }
</style>
