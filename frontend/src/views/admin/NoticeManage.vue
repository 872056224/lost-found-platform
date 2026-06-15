<template>
  <div class="page-container">
    <h2 class="page-title">公告管理</h2>
    <el-button type="primary" @click="addNotice" style="margin-bottom:16px">新增公告</el-button>
    <el-table :data="notices" stripe>
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column label="状态" width="80"><template #default="{row}">{{ row.status?'已发布':'草稿' }}</template></el-table-column>
      <el-table-column label="置顶" width="60"><template #default="{row}">{{ row.isTop?'是':'' }}</template></el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button size="small" @click="editNotice(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="delNotice(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dialogVisible" :title="editing?'编辑公告':'新增公告'" width="600px">
      <el-form :model="form">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="form.content" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="发布" inactive-text="草稿" /></el-form-item>
        <el-form-item label="置顶"><el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getNotices, addNotice as apiAdd, updateNotice as apiUpdate, deleteNotice } from '@/api/notice'

const notices = ref([]); const dialogVisible = ref(false); const editing = ref(false)
const form = ref({ title:'', content:'', status:1, isTop:0 }); const currentId = ref(null)

const fetch = async () => { notices.value = await getNotices() }
const addNotice = () => { editing.value=false; form.value={title:'',content:'',status:1,isTop:0}; dialogVisible.value=true }
const editNotice = (row) => { editing.value=true; currentId.value=row.id; form.value={...row}; dialogVisible.value=true }
const save = async () => {
  if (editing.value) { await apiUpdate(currentId.value, form.value) } else { await apiAdd(form.value) }
  ElMessage.success('保存成功'); dialogVisible.value=false; fetch()
}
// Fix: define deleteNotice function correctly
const delNotice = async (id) => { await deleteNotice(id); ElMessage.success('已删除'); fetch() }
const deleteRow = (id) => { delNotice(id) }
onMounted(fetch)
</script>
<style scoped>
.page-container { max-width: 900px; margin: 0 auto; padding: 24px; }
.page-title { font-size: 20px; margin-bottom: 16px; }
</style>
