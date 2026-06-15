<template>
  <div class="page-container">
    <h2 class="page-title">物品审核</h2>
    <el-table :data="items" v-loading="loading" stripe @row-click="selectItem">
      <el-table-column prop="title" label="标题" min-width="160" />
      <el-table-column label="类型" width="80"><template #default="{row}">{{ row.type===0?'失物':'拾物' }}</template></el-table-column>
      <el-table-column prop="categoryName" label="分类" width="100" />
      <el-table-column prop="realName" label="发布者" width="100" />
      <el-table-column label="发布时间" width="160"><template #default="{row}">{{ formatDate(row.createTime) }}</template></el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button size="small" type="success" @click.stop="auditItem(row.id, true)">通过</el-button>
          <el-button size="small" type="danger" @click.stop="auditItem(row.id, false)">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && items.length===0" description="暂无待审核物品" />

    <el-dialog v-model="detailVisible" title="物品详情" width="700px">
      <div v-if="currentItem">
        <p><strong>标题：</strong>{{ currentItem.title }}</p>
        <p><strong>分类：</strong>{{ currentItem.categoryName }}</p>
        <p><strong>描述：</strong>{{ currentItem.description }}</p>
        <p><strong>地点：</strong>{{ currentItem.location }}</p>
        <p><strong>隐藏地点：</strong>{{ currentItem.secretLocation || '-' }}</p>
        <p><strong>隐藏时间：</strong>{{ currentItem.secretTime || '-' }}</p>
        <p><strong>隐藏特征：</strong>{{ currentItem.secretDetail || '-' }}</p>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getItems, auditItem as apiAudit } from '@/api/item'

const items = ref([]); const loading = ref(false)
const detailVisible = ref(false); const currentItem = ref(null)
const formatDate = (d) => d ? d.replace('T',' ').substring(0,16) : ''

const fetchItems = async () => { loading.value=true; try { items.value = (await getItems({status:0,pageSize:50})).list } finally { loading.value=false } }
const selectItem = (row) => { currentItem.value = row; detailVisible.value = true }

const auditItem = async (id, approved) => {
  try {
    const { value: remark } = await ElMessageBox.prompt(approved?'审核备注':'驳回原因', '审核', { confirmButtonText:'确定', inputType:'textarea' })
    await apiAudit(id, approved, remark || '')
    ElMessage.success(approved?'审核通过':'已驳回')
    fetchItems()
  } catch {}
}

onMounted(fetchItems)
</script>
<style scoped>
.page-container { max-width: 1100px; margin: 0 auto; padding: 24px; }
.page-title { font-size: 20px; margin-bottom: 16px; }
</style>
