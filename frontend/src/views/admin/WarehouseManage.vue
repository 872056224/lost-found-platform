<template>
  <!-- 仓库管理页面：管理员统一管理失物/拾物，支持筛选、批量操作、下架、删除等 -->
  <div class="page-container" style="padding-top:80px">
    <h2 style="font-size:22px;font-weight:700;margin-bottom:20px">仓库管理</h2>
    <!-- 筛选区域：按类型、分类、状态、关键词过滤物品列表 -->
    <div style="display:flex;gap:10px;margin-bottom:16px;flex-wrap:wrap;align-items:center">
      <!-- 物品类型筛选：失物(0) / 拾物(1) -->
      <el-select v-model="filters.type" placeholder="类型" clearable style="width:110px" @change="fetch">
        <el-option label="失物" :value="0" /><el-option label="拾物" :value="1" />
      </el-select>
      <!-- 分类筛选，选项从 categories 接口加载 -->
      <el-select v-model="filters.categoryId" placeholder="分类" clearable style="width:120px" @change="fetch">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <!-- 状态筛选：待审核/待认领/已完成/已驳回/已过期 -->
      <el-select v-model="filters.status" placeholder="状态" clearable style="width:120px" @change="fetch">
        <el-option label="待审核" :value="0" /><el-option label="待认领" :value="1" />
        <el-option label="已完成" :value="2" /><el-option label="已驳回" :value="3" /><el-option label="已过期" :value="4" />
      </el-select>
      <!-- 关键词搜索，按标题模糊匹配 -->
      <el-input v-model="filters.keyword" placeholder="搜索标题" clearable style="width:160px" @change="fetch" />
      <!-- 批量删除选中项，有选中时才可用 -->
      <el-button type="danger" plain size="small" @click="batchDelete" :disabled="selected.length===0">批量删除({{selected.length}})</el-button>
      <!-- 一键删除所有过期（状态为4）的物品 -->
      <el-button type="danger" size="small" @click="deleteAllExpired">一键删除全部过期</el-button>
    </div>
    <!-- 物品数据表格：展示标题、类型、分类、状态、时间、操作 -->
    <el-table :data="items" v-loading="loading" stripe @selection-change="onSelect" ref="tableRef">
      <el-table-column type="selection" width="40" />
      <el-table-column prop="title" label="标题" min-width="140" />
      <!-- 类型列：0=失物, 1=拾物 -->
      <el-table-column label="类型" width="70"><template #default="{row}">{{ row.type===0?'失物':'拾物' }}</template></el-table-column>
      <el-table-column prop="categoryName" label="分类" width="90" />
      <!-- 状态列：使用 el-tag 展示，颜色由 stag() 映射 -->
      <el-table-column label="状态" width="80">
        <template #default="{row}"><el-tag :type="stag(row.status)" size="small">{{ smap[row.status] }}</el-tag></template>
      </el-table-column>
      <!-- 时间列：使用 fmt() 将 ISO 时间格式化为可读字符串 -->
      <el-table-column prop="createTime" label="时间" width="150"><template #default="{row}">{{ fmt(row.createTime) }}</template></el-table-column>
      <!-- 操作列：
           状态为 待认领(1) 或 已完成(2) 可下架；
           状态为 已驳回(3) 或 已过期(4) 可删除 -->
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button v-if="row.status===1||row.status===2" size="small" type="warning" @click="offlineItem(row.id)">下架</el-button>
          <el-button v-if="row.status===3||row.status===4" size="small" type="danger" @click="deleteItem(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <!-- 分页组件：每页15条，切换页码时重新拉取数据 -->
    <div style="text-align:center;margin-top:16px">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="15" v-model:current-page="page" @change="fetch" />
    </div>
  </div>
</template>

<script setup>
// ============================================================
// WarehouseManage.vue — 仓库管理页面（管理员）
// 功能：筛选/查看所有失物拾物，支持下架、删除、批量删除、一键清除过期物品
// ============================================================

import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getItems, offlineItem as apiOffline } from '@/api/item'
import { getCategories } from '@/api/category'
import request from '@/api/request'

// ---------- 响应式状态 ----------

/** 分类列表，用于分类筛选下拉框 */
const categories = ref([])
/** 物品列表，当前页数据 */
const items = ref([])
/** 物品总数，用于分页组件 */
const total = ref(0)
/** 当前页码 */
const page = ref(1)
/** 表格加载状态 */
const loading = ref(false)
/** 当前勾选的物品 ID 列表 */
const selected = ref([])
/** 表格组件引用（备用） */
const tableRef = ref(null)

// ---------- 常量映射 ----------

/** 状态码 —> 中文标签 */
const smap = {0:'待审核',1:'待认领',2:'已完成',3:'已驳回',4:'已过期'}
/**
 * 状态码 —> el-tag 的 type 属性值（控制颜色）
 * @param {number} s 物品状态码
 * @returns {string} el-tag type 值
 */
const stag = (s) => ({0:'warning',1:'',2:'success',3:'danger',4:'info'}[s])
/**
 * 将 ISO 时间字符串格式化为 yyyy-MM-dd HH:mm
 * @param {string} d ISO 时间字符串，如 "2026-01-01T12:00:00"
 * @returns {string} 格式化后的时间字符串
 */
const fmt = (d) => d ? d.replace('T',' ').substring(0,16) : ''

// ---------- 筛选条件（响应式对象，修改后无需手动刷新视图） ----------

const filters = reactive({ type: null, categoryId: null, status: null, keyword: '' })

// ---------- 方法 ----------

/**
 * 拉取物品列表（根据当前筛选条件和页码）
 * includeAll: true 表示获取全部状态（管理员视角）
 */
const fetch = async () => {
  loading.value = true
  try {
    const res = await getItems({ ...filters, page: page.value, pageSize: 15, includeAll: true })
    items.value = res.list; total.value = res.total
  } finally { loading.value = false } // 无论成功失败都关闭加载动画
}

/**
 * 表格多选变化回调，更新 selected 为已勾选行的 ID 列表
 * @param {Array} rows 当前已勾选的行数据
 */
const onSelect = (rows) => { selected.value = rows.map(r => r.id) }

/**
 * 下架物品（状态为待认领或已完成时可用）
 * 调用确认框后调用下架 API，成功后刷新列表
 * @param {number} id 物品 ID
 */
const offlineItem = async (id) => {
  try { await ElMessageBox.confirm('确认下架？', '提示', { type: 'warning' }); await apiOffline(id); ElMessage.success('已下架'); fetch() } catch {} // 取消则不执行
}

/**
 * 删除单个物品（状态为已驳回或已过期时可用）
 * 调用确认框后调用删除 API，成功后刷新列表
 * @param {number} id 物品 ID
 */
const deleteItem = async (id) => {
  try { await ElMessageBox.confirm('确认删除？不可恢复！', '警告', { type: 'error' }); await request.delete(`/items/${id}`); ElMessage.success('已删除'); fetch() } catch {}
}

/**
 * 批量删除当前选中的所有物品
 * 调用确认框后调用批量删除 API，清空勾选并刷新列表
 */
const batchDelete = async () => {
  try { await ElMessageBox.confirm(`确认删除选中的 ${selected.value.length} 个物品？`, '警告', { type: 'error' })
    await request.post('/items/batch-delete', selected.value); ElMessage.success('批量删除完成'); selected.value=[]; fetch()
  } catch {}
}

/**
 * 一键删除所有过期物品（状态码为4）
 * 调用确认框后调用清除过期 API，刷新列表
 */
const deleteAllExpired = async () => {
  try { await ElMessageBox.confirm('确认删除所有过期物品？不可恢复！', '警告', { type: 'error' })
    await request.delete('/items/expired'); ElMessage.success('过期物品已清除'); fetch()
  } catch {}
}

// ---------- 生命周期 ----------

/** 组件挂载时加载分类列表和物品数据 */
onMounted(async () => { categories.value = await getCategories().catch(() => []); fetch() })
</script>
