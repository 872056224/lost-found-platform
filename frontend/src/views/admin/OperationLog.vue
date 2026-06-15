<template>
  <div class="page-container" style="padding-top:80px">
    <h2 style="font-size:22px;font-weight:700;margin-bottom:20px">操作日志</h2>
    <div style="display:flex;gap:10px;margin-bottom:16px;flex-wrap:wrap;align-items:center">
      <el-select v-model="operationType" placeholder="操作类型" clearable style="width:140px" @change="fetch">
        <el-option label="物品审核" value="物品审核" />
        <el-option label="认领审核" value="认领审核" />
        <el-option label="归还审核" value="归还审核" />
      </el-select>
      <el-date-picker v-model="startDate" type="date" placeholder="开始日期" style="width:150px" @change="fetch" />
      <span style="color:var(--text-tertiary)">至</span>
      <el-date-picker v-model="endDate" type="date" placeholder="结束日期" style="width:150px" @change="fetch" />
    </div>
    <el-table :data="logs" v-loading="loading" stripe>
      <el-table-column prop="operatorName" label="操作人" width="100" />
      <el-table-column prop="operationType" label="操作类型" width="100" />
      <el-table-column prop="targetType" label="物品类型" width="80" />
      <el-table-column prop="itemTitle" label="物品标题" min-width="140" />
      <el-table-column label="操作结果" width="80">
        <template #default="{row}">
          <el-tag :type="row.action==='通过'?'success':'danger'" size="small">{{ row.action }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="resolutionType" label="交付方式" width="120" />
      <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
      <el-table-column label="时间" width="160"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column>
    </el-table>
    <div style="text-align:center;margin-top:16px">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="15" v-model:current-page="page" @change="fetch" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/api/request'
const logs = ref([]); const total = ref(0); const page = ref(1); const loading = ref(false)
const operationType = ref(''); const startDate = ref(null); const endDate = ref(null)
const fmt = (d) => d ? d.replace('T',' ').substring(0,16) : ''
const fetch = async () => {
  loading.value = true
  try {
    const res = await request.get('/operation-logs', { params: {
      operationType: operationType.value||undefined,
      startDate: startDate.value ? new Date(startDate.value).toISOString().split('T')[0] : undefined,
      endDate: endDate.value ? new Date(endDate.value).toISOString().split('T')[0] : undefined,
      page: page.value, pageSize: 15
    }})
    logs.value = res.list; total.value = res.total
  } finally { loading.value = false }
}
onMounted(fetch)
</script>
