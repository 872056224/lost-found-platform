<template>
  <!-- 发布失物页面：用于发布丢失物品信息，包含公开信息和隐藏核验信息 -->
  <div class="page-container">
    <h2 class="page-title">发布失物</h2>
    <p class="page-desc">物品已丢失，可无图片。请尽可能详细地描述物品特征以便他人识别归还。</p>
    <el-card>
      <!-- 表单：包含公开信息、图片上传、隐藏核验信息三部分 -->
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" size="large">
        <!-- 物品标题 -->
        <el-form-item label="物品标题" prop="title">
          <el-input v-model="form.title" placeholder="2-50字" maxlength="50" />
        </el-form-item>

        <!-- 分类下拉 -->
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>

        <!-- 公开描述 -->
        <el-form-item label="公开描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="描述物品外表特征（颜色、品牌、外观、型号等），10-500字" />
        </el-form-item>

        <!-- 遗失地点 -->
        <el-form-item label="遗失地点" prop="location">
          <el-input v-model="form.location" placeholder="大致遗失地点，如'图书馆二楼'" />
        </el-form-item>

        <!-- 遗失日期 -->
        <el-form-item label="遗失日期" prop="itemDate">
          <el-date-picker v-model="form.itemDate" type="date" placeholder="选择日期" />
        </el-form-item>

        <!-- 物品图片上传区域（可选） -->
        <el-form-item label="物品图片">
          <div style="display:flex;align-items:center;gap:12px">
            <!-- 上传按钮，触发自定义上传逻辑 -->
            <el-upload :http-request="handleUpload" :show-file-list="false" :before-upload="beforeUpload">
              <el-button type="primary" plain :loading="uploading">上传图片（可选）</el-button>
            </el-upload>
            <!-- 上传成功后显示预览图 -->
            <img v-if="form.overviewImage" :src="form.overviewImage" style="height:80px;border-radius:6px;border:1px solid var(--border)" />
            <!-- 图片状态提示 -->
            <span v-if="form.overviewImage" style="color:var(--pri);font-size:12px">已上传</span>
            <span v-else style="color:var(--text-lighter);font-size:12px">无图片时系统将展示占位图</span>
            <!-- 移除已上传图片 -->
            <el-button v-if="form.overviewImage" size="small" type="danger" plain @click="removeImage">移除</el-button>
          </div>
        </el-form-item>

        <!-- 分隔线：以下为隐藏信息，仅失主和管理员可见，用于归还时核验身份 -->
        <el-divider>以下为隐藏信息（仅您和管理员可见，作为归还核验凭据）</el-divider>

        <!-- 隐藏信息：精确地点 -->
        <el-form-item label="精确地点" prop="secretLocation">
          <el-input v-model="form.secretLocation" placeholder="遗失的精确地点" />
        </el-form-item>

        <!-- 隐藏信息：精确时间 -->
        <el-form-item label="精确时间" prop="secretTime">
          <el-date-picker v-model="form.secretTime" type="datetime" placeholder="遗失的精确时间" />
        </el-form-item>

        <!-- 隐藏信息：内部特征 -->
        <el-form-item label="隐藏特征" prop="secretDetail">
          <el-input v-model="form.secretDetail" type="textarea" :rows="2" placeholder="内部特征，如'钱包内有3张银行卡+学生证姓名张三+现金235元'，10-300字" />
        </el-form-item>

        <!-- 操作按钮 -->
        <el-form-item>
          <el-button type="primary" @click="submit" :loading="submitting" size="large">提交发布</el-button>
          <el-button @click="$router.back()" size="large">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
// ============================================================
// 发布失物页面 — 脚本逻辑
// 功能：收集失物公开信息 + 隐藏核验信息 → 提交发布
// ============================================================

import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { publishItem, checkDuplicate } from '@/api/item'
import { getCategories } from '@/api/category'
import { uploadFile } from '@/api/oss'

const router = useRouter()

// -------------------- 响应式状态 --------------------

/** 分类列表（从服务端获取） */
const categories = ref([])

/** 提交按钮 loading 状态 */
const submitting = ref(false)

/** 图片上传按钮 loading 状态 */
const uploading = ref(false)

/** 表单组件引用，用于触发表单校验 */
const formRef = ref(null)

/** 表单数据，使用 reactive 实现双向绑定 */
const form = reactive({
  title: '',          // 物品标题（2-50字）
  categoryId: null,   // 分类ID
  description: '',    // 公开描述（10-500字）
  location: '',       // 遗失地点
  itemDate: '',       // 遗失日期
  overviewImage: '',  // 物品图片URL（可选）
  secretLocation: '', // 隐藏信息：精确遗失地点
  secretTime: '',     // 隐藏信息：精确遗失时间
  secretDetail: ''    // 隐藏信息：内部特征（10-300字）
})

// -------------------- 表单校验规则 --------------------

/** 各字段的校验规则，对应 el-form 的 :rules 绑定 */
const rules = {
  title: [{ required: true, min: 2, max: 50, message: '2-50字', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  description: [{ required: true, min: 10, max: 500, message: '10-500字', trigger: 'blur' }],
  location: [{ required: true, message: '请输入地点', trigger: 'blur' }],
  itemDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  secretLocation: [{ required: true, message: '请输入精确地点', trigger: 'blur' }],
  secretTime: [{ required: true, message: '请选择精确时间', trigger: 'change' }],
  secretDetail: [{ required: true, min: 10, max: 300, message: '10-300字', trigger: 'blur' }]
}

// -------------------- 图片上传相关方法 --------------------

/**
 * 上传前校验：仅允许图片文件，且不超过5MB
 * @param {File} file - 用户选择的文件对象
 * @returns {boolean} 通过校验返回 true，否则返回 false（阻止上传）
 */
const beforeUpload = (file) => {
  // 校验文件类型必须为 image/*
  if (!file.type.startsWith('image/')) { ElMessage.error('只能上传图片文件'); return false }
  // 校验文件大小不超过5MB
  if (file.size / 1024 / 1024 > 5) { ElMessage.error('图片不能超过5MB'); return false }
  return true
}

/**
 * 自定义上传逻辑：调用 OSS 上传接口，将返回的URL存入表单
 * @param {Object} options - el-upload 传入的上传选项，包含 file 对象
 */
const handleUpload = async (options) => {
  uploading.value = true
  try {
    // 调用 OSS 上传接口，'overview' 表示概览图（区别于详情图）
    const url = await uploadFile(options.file, 'overview')
    form.overviewImage = url
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error('图片上传失败：' + (e.message || '未知错误'))
  } finally { uploading.value = false }
}

/**
 * 移除已上传的图片，清空表单中的图片URL
 */
const removeImage = () => { form.overviewImage = '' }

// -------------------- 表单提交 --------------------

/**
 * 提交发布失物信息
 * 流程：表单校验 → 重复检测 → 发布 → 跳转到"我的物品"
 */
const submit = async () => {
  // 第一步：触发表单校验，不通过则终止
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  // 第二步：检查是否存在重复发布（同分类+同标题）
  const duplicates = await checkDuplicate({ categoryId: form.categoryId, title: form.title })
  if (duplicates.length > 0) {
    // 存在疑似重复，弹窗确认是否继续
    try { await ElMessageBox.confirm('系统检测到可能存在重复信息，是否继续发布？', '重复提示', { type: 'warning' }) }
    catch { return } // 用户点击取消，终止提交
  }

  // 第三步：执行发布请求
  submitting.value = true
  try {
    await publishItem({
      type: 0,                                                      // type=0 表示失物（区别于招领 type=1）
      categoryId: form.categoryId, title: form.title,
      description: form.description, location: form.location, itemDate: form.itemDate,
      overviewImage: form.overviewImage || null,                    // 无图片时传 null
      detailImages: null,                                           // 失物发布无详情图
      secretLocation: form.secretLocation,
      // 将 Date 对象转为 ISO 字符串，移除末尾 'Z' 以与服务端格式对齐
      secretTime: form.secretTime ? new Date(form.secretTime).toISOString().replace('Z', '') : '',
      secretDetail: form.secretDetail
    })
    ElMessage.success('发布成功，等待管理员审核')
    router.push('/my/items') // 发布成功后跳转到"我的物品"页面
  } finally { submitting.value = false } // 无论成功或失败，恢复按钮状态
}

// -------------------- 生命周期 --------------------

/**
 * 页面挂载时获取分类列表，失败时返回空数组避免页面崩溃
 */
onMounted(async () => { categories.value = await getCategories().catch(() => []) })
</script>

<style scoped>
.page-container { max-width: 800px; margin: 24px auto; padding: 0 24px; }
.page-title { font-size: 20px; margin-bottom: 4px; }
.page-desc { font-size: 13px; color: var(--text-light); margin-bottom: 20px; }
</style>
