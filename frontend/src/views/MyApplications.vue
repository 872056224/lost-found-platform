<template>
  <div class="page-container">
    <h2 class="page-title">我的申请</h2>
    <el-tabs v-model="activeTab" @tab-change="fetch">
      <el-tab-pane label="全部" name="" />
      <el-tab-pane label="认领申请" name="0" />
      <el-tab-pane label="归还申请" name="1" />
    </el-tabs>
    <el-table :data="apps" v-loading="loading" stripe>
      <el-table-column prop="itemTitle" label="物品" min-width="160" />
      <el-table-column label="类型" width="80"><template #default="{row}">{{ row.type===0?'认领':'归还' }}</template></el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{row}">
          <el-tag :type="row.status===1?'success':row.status===2?'danger':''" size="small">{{ row.status===0?'待审核':row.status===1?'已通过':'已驳回' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="auditRemark" label="审核备注" min-width="120" />
      <el-table-column label="交付方式" width="110">
        <template #default="{row}">{{ row.status===1 ? (row.resolutionType===0?'交换联系方式':'仓库转交') : '-' }}</template>
      </el-table-column>
      <el-table-column label="对方联系方式" width="130">
        <template #default="{row}">
          <span v-if="row.status===1 && row.type===0" style="color:var(--blue);font-size:13px">{{ row.publisherPhone || row.publisherName || '请在发布详情查看' }}</span>
          <span v-else style="color:var(--text-tertiary);font-size:12px">{{ row.status===2?'--':'审核后可见' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="申请时间" width="160"><template #default="{row}">{{ formatDate(row.createTime) }}</template></el-table-column>
    </el-table>
    <el-empty v-if="!loading && apps.length===0" description="暂无申请" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getMyApplications } from '@/api/claim'
const apps = ref([]); const loading = ref(false); const activeTab = ref('')
const formatDate = (d) => d ? d.replace('T',' ').substring(0,16) : ''
const fetch = async () => { loading.value=true; try { const r = await getMyApplications({type:activeTab.value||undefined,page:1,pageSize:50}); apps.value=r.list } finally { loading.value=false } }
onMounted(fetch)
</script>
<style scoped>
.page-container { max-width: 1000px; margin: 0 auto; padding: 24px; }
.page-title { font-size: 20px; margin-bottom: 16px; }
</style>
