<template>
  <div class="page-container">
    <h2 class="page-title">分类管理</h2>
    <el-button type="primary" @click="addCategory" style="margin-bottom:16px">新增分类</el-button>
    <el-table :data="categories" stripe>
      <el-table-column prop="name" label="名称" /><el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="editCategory(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="removeCategory(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dialogVisible" :title="editing?'编辑分类':'新增分类'" width="400px">
      <el-form :model="form" ref="formRef">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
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
import { getCategories, addCategory as apiAdd, updateCategory as apiUpdate, deleteCategory } from '@/api/category'

const categories = ref([]); const dialogVisible = ref(false); const editing = ref(false)
const form = ref({ name: '', sortOrder: 0 }); const currentId = ref(null)

const fetch = async () => { categories.value = await getCategories() }
const addCategory = () => { editing.value=false; form.value={name:'',sortOrder:0}; dialogVisible.value=true }
const editCategory = (row) => { editing.value=true; currentId.value=row.id; form.value={...row}; dialogVisible.value=true }
const save = async () => {
  if (editing.value) { await apiUpdate(currentId.value, form.value) } else { await apiAdd(form.value) }
  ElMessage.success('保存成功'); dialogVisible.value=false; fetch()
}
const removeCategory = async (id) => { await deleteCategory(id); ElMessage.success('已删除'); fetch() }
onMounted(fetch)
</script>
<style scoped>
.page-container { max-width: 800px; margin: 0 auto; padding: 24px; }
.page-title { font-size: 20px; margin-bottom: 16px; }
</style>
