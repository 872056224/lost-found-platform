<!--
  发布拾物页面模板
  - 填写物品基本信息（标题、分类、描述、地点、日期）
  - 上传总览图（公开展示）和细节图（仅管理员可见）
  - 选择交付方式和填写隐藏信息（仅用户和管理员可见）
-->
<template>
  <div class="page-container">
    <h2 class="page-title">发布拾物</h2>
    <p class="page-desc">物品在您手中，请上传总览图（公开）和细节图（仅管理员审核可见）。</p>
    <el-card>
      <!-- 表单：绑定 form 数据，应用 rules 校验规则 -->
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" size="large">
        <!-- 物品标题 -->
        <el-form-item label="物品标题" prop="title">
          <el-input v-model="form.title" placeholder="2-50字" maxlength="50" />
        </el-form-item>
        <!-- 分类下拉选择 -->
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <!-- 公开描述（物品外表特征） -->
        <el-form-item label="公开描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="描述物品外表特征，10-500字" />
        </el-form-item>
        <!-- 拾获地点（大致位置） -->
        <el-form-item label="拾获地点" prop="location">
          <el-input v-model="form.location" placeholder="大致拾获地点" />
        </el-form-item>
        <!-- 拾获日期 -->
        <el-form-item label="拾获日期" prop="itemDate">
          <el-date-picker v-model="form.itemDate" type="date" placeholder="选择日期" />
        </el-form-item>

        <!-- 总览图：公开展示，必须上传1张 -->
        <el-form-item label="总览图" prop="overviewImage">
          <div style="display:flex;align-items:center;gap:12px">
            <el-upload :http-request="handleOverviewUpload" :show-file-list="false" :before-upload="beforeUpload"
                       :on-change="onOverviewChange">
              <el-button type="primary" :loading="uploadingOverview">上传总览图</el-button>
            </el-upload>
            <!-- 上传成功后展示总览图缩略图 -->
            <img v-if="form.overviewImage" :src="form.overviewImage" style="height:80px;border-radius:6px;border:1px solid var(--border)" />
            <span v-if="form.overviewImage" style="color:var(--pri);font-size:12px">已上传</span>
            <span v-else style="color:var(--text-lighter);font-size:12px">必须：1张，公开展示</span>
          </div>
        </el-form-item>

        <!-- 细节图：仅管理员审核可见，至少1张，最多5张 -->
        <el-form-item label="细节图" prop="detailImages">
          <div>
            <!-- multiple 属性允许一次选择多张图片 -->
            <el-upload :http-request="handleDetailUpload" :show-file-list="true" :before-upload="beforeUpload"
                       :on-change="onDetailChange" :file-list="detailFileList" list-type="picture" multiple
                       :on-remove="onDetailRemove">
              <el-button type="primary" plain :loading="uploadingDetail">上传细节图</el-button>
            </el-upload>
            <div class="el-upload__tip">至少1张，最多5张，仅管理员审核时可见（已上传 {{ detailUrls.length }} 张）</div>
          </div>
        </el-form-item>

        <el-divider>交付与隐私设置</el-divider>
        <!-- 交付方式：单选，必选 -->
        <el-form-item label="交付方式" prop="preferredResolution" required>
          <el-radio-group v-model="form.preferredResolution">
            <el-radio :value="0">交换联系方式，自行商议</el-radio>
            <el-radio :value="1">送至仓库，由管理员转交</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-divider>以下为隐藏信息（仅您和管理员可见）</el-divider>
        <!-- 精确地点：仅用户和管理员可见 -->
        <el-form-item label="精确地点" prop="secretLocation">
          <el-input v-model="form.secretLocation" placeholder="拾获的精确地点" />
        </el-form-item>
        <!-- 精确时间：仅用户和管理员可见 -->
        <el-form-item label="精确时间" prop="secretTime">
          <el-date-picker v-model="form.secretTime" type="datetime" placeholder="拾获的精确时间" />
        </el-form-item>
        <!-- 隐藏特征：非外观细节，仅用户和管理员可见 -->
        <el-form-item label="隐藏特征" prop="secretDetail">
          <el-input v-model="form.secretDetail" type="textarea" :rows="2" placeholder="内部特征/非外观细节，10-300字" />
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
/**
 * 发布拾物页面 — 逻辑部分
 *
 * 核心流程：
 * 1. 组件挂载时加载物品分类列表
 * 2. 用户填写公开信息 + 上传总览图（1张，公开）+ 细节图（1~5张，仅管理员可见）
 * 3. 选择交付方式，填写隐藏信息（精确地点/时间/特征）
 * 4. 提交前进行表单校验 + 重复检测，确认后调用 publishItem 发布（type=1 表示拾物）
 * 5. 发布成功后跳转到"我的物品"页面
 */
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { publishItem, checkDuplicate } from '@/api/item'
import { getCategories } from '@/api/category'
import { uploadFile } from '@/api/oss'

// ---------- 基础状态 ----------

const router = useRouter()
const categories = ref([])          // 物品分类列表（下拉选项数据源）
const submitting = ref(false)       // 是否正在提交中，控制按钮 loading 状态
const formRef = ref(null)           // 表单组件引用，用于手动触发表单校验

// ---------- 图片上传相关状态 ----------

const uploadingOverview = ref(false)  // 总览图是否正在上传中
const uploadingDetail = ref(false)    // 细节图是否正在上传中
const detailUrls = ref([])           // 已上传细节图的 URL 数组（用于序列化后提交）
const detailFileList = ref([])       // el-upload 的文件列表（用于渲染和移除操作）

// ---------- 表单数据（使用 reactive 便于双向绑定） ----------

const form = reactive({
  title: '', categoryId: null, description: '', location: '', itemDate: '',
  overviewImage: '', detailImages: '',
  preferredResolution: null,
  secretLocation: '', secretTime: '', secretDetail: ''
})

// ---------- 表单校验规则 ----------

const rules = {
  title: [{ required: true, min: 2, max: 50, message: '2-50字', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  description: [{ required: true, min: 10, max: 500, message: '10-500字', trigger: 'blur' }],
  location: [{ required: true, message: '请输入地点', trigger: 'blur' }],
  itemDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  overviewImage: [{ required: true, message: '请上传总览图', trigger: 'change' }],
  detailImages: [{ required: true, message: '请上传至少1张细节图', trigger: 'change' }],
  secretLocation: [{ required: true, message: '请输入精确地点', trigger: 'blur' }],
  secretTime: [{ required: true, message: '请选择精确时间', trigger: 'change' }],
  secretDetail: [{ required: true, min: 10, max: 300, message: '10-300字', trigger: 'blur' }]
}

/**
 * 上传前校验：仅允许图片格式且大小不超过 5MB
 * @param {File} file - 用户选择的文件对象
 * @returns {boolean} 是否允许上传
 */
const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  if (!isImage) { ElMessage.error('只能上传图片文件'); return false }
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) { ElMessage.error('图片不能超过5MB'); return false }
  return true
}

/**
 * 处理总览图上传
 * 将文件上传到 OSS，成功后写入 form.overviewImage 并触发对应字段校验
 * @param {Object} options - el-upload 的 http-request 参数，包含 file 属性
 */
const handleOverviewUpload = async (options) => {
  uploadingOverview.value = true
  try {
    const url = await uploadFile(options.file, 'overview')
    form.overviewImage = url                    // 将上传后的 URL 写入表单数据
    formRef.value?.validateField('overviewImage') // 手动触发总览图字段校验，消除校验提示
    ElMessage.success('总览图上传成功')
  } catch (e) {
    ElMessage.error('总览图上传失败：' + (e.message || '未知错误'))
  } finally { uploadingOverview.value = false }
}

/**
 * 处理细节图上传
 * 将文件上传到 OSS，成功后追加到 detailUrls 数组，再序列化写入 form.detailImages
 * @param {Object} options - el-upload 的 http-request 参数，包含 file 属性
 */
const handleDetailUpload = async (options) => {
  uploadingDetail.value = true
  try {
    const url = await uploadFile(options.file, 'detail')
    detailUrls.value.push(url)                    // 累积细节图 URL
    form.detailImages = JSON.stringify(detailUrls.value) // 序列化为 JSON 字符串存入表单
    formRef.value?.validateField('detailImages')  // 手动触发细节图字段校验
    ElMessage.success('细节图上传成功')
  } catch (e) {
    ElMessage.error('细节图上传失败：' + (e.message || '未知错误'))
  } finally { uploadingDetail.value = false }
}

// 总览图文件变更的回调（el-upload on-change 事件，当前无额外处理）
const onOverviewChange = () => {}
// 细节图文件变更的回调（el-upload on-change 事件，当前无额外处理）
const onDetailChange = () => {}

/**
 * 移除细节图
 * 同步移除 detailFileList（UI 文件列表）和 detailUrls（URL 数组）中的对应项，
 * 并更新 form.detailImages 的序列化值
 * @param {Object} file - el-upload 中要移除的文件对象
 */
const onDetailRemove = (file) => {
  const idx = detailFileList.value.indexOf(file)  // 找到被移除文件在列表中的索引
  if (idx > -1) {
    detailUrls.value.splice(idx, 1)               // 同步移除对应的 URL
    detailFileList.value.splice(idx, 1)           // 同步移除文件列表项
    // 更新表单字段：有剩余图片则序列化，否则置空
    form.detailImages = detailUrls.value.length > 0 ? JSON.stringify(detailUrls.value) : ''
    formRef.value?.validateField('detailImages')  // 重新校验字段
  }
}

/**
 * 提交发布拾物信息
 *
 * 流程：
 * 1. 前端二次校验关键字段（总览图、细节图、交付方式）
 * 2. 执行表单整体校验
 * 3. 调用 checkDuplicate 检测重复物品，若存在则弹窗确认
 * 4. 调用 publishItem 提交（type=1 表示拾物类型）
 * 5. 成功后跳转到"我的物品"列表页
 */
const submit = async () => {
  // --- 前端二次校验：确保关键字段已填写 ---
  if (!form.overviewImage) { ElMessage.error('请上传总览图'); return }
  if (detailUrls.value.length === 0) { ElMessage.error('请上传至少1张细节图'); return }
  if (form.preferredResolution === null || form.preferredResolution === undefined) { ElMessage.error('请选择交付方式'); return }

  // 执行 Element Plus 表单的整体校验
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  // 重复检测：根据分类和标题查询是否存在相似记录
  const duplicates = await checkDuplicate({ categoryId: form.categoryId, title: form.title })
  if (duplicates.length > 0) {
    try { await ElMessageBox.confirm('系统检测到可能存在重复信息，是否继续？', '重复提示', { type: 'warning' }) }
    catch { return } // 用户取消，中止提交
  }

  submitting.value = true
  try {
    await publishItem({
      type: 1,                    // type=1 表示拾物（与寻物 type=0 区分）
      categoryId: form.categoryId,
      title: form.title,
      description: form.description,
      location: form.location,
      itemDate: form.itemDate,
      overviewImage: form.overviewImage,
      detailImages: JSON.stringify(detailUrls.value), // 细节图 URL 数组序列化为 JSON 字符串
      preferredResolution: form.preferredResolution,
      secretLocation: form.secretLocation,
      // 将精确时间转为 ISO 格式字符串（去掉末尾 Z 以适配后端格式）
      secretTime: form.secretTime ? new Date(form.secretTime).toISOString().replace('Z', '') : '',
      secretDetail: form.secretDetail
    })
    ElMessage.success('发布成功，等待管理员审核')
    router.push('/my/items')  // 跳转到"我的物品"页面
  } finally { submitting.value = false }
}

/**
 * 组件挂载后加载物品分类列表
 * 用于填充分类下拉选择器的选项
 */
onMounted(async () => { categories.value = await getCategories().catch(() => []) })
</script>

<style scoped>
.page-container { max-width: 800px; margin: 24px auto; padding: 0 24px; }
.page-title { font-size: 20px; margin-bottom: 4px; }
.page-desc { font-size: 13px; color: var(--text-light); margin-bottom: 20px; }
</style>
