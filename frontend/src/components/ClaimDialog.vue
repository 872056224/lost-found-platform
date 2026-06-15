<template>
  <!-- 认领申请对话框 -->
  <el-dialog v-model="visible" title="申请认领物品" width="480px" @close="resetForm">
    <!-- 认领表单 -->
    <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
      <!-- 非外观描述：用于管理员核验失主身份 -->
      <el-form-item label="非外观描述" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="4"
          placeholder="请描述该物品内部或外观无法看到的特征（例如：包内有哪些物品、物品上的特殊记号/刻字/磨损痕迹等），这将用于管理员核验您的失主身份" />
      </el-form-item>
      <!-- 联系方式 -->
      <el-form-item label="联系方式" prop="contact">
        <el-input v-model="form.contact" placeholder="手机号或微信号" />
      </el-form-item>
    </el-form>
    <!-- 对话框底部操作按钮 -->
    <template #footer>
      <el-button @click="visible=false">取消</el-button>
      <el-button type="primary" @click="submit" :loading="loading">提交申请</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { applyClaim } from '@/api/claim'

// ---------- Props / Emits ----------

// 父组件通过 v-model 控制对话框显示/隐藏，并传入当前物品 ID
const props = defineProps({ modelValue: Boolean, itemId: Number })
const emit = defineEmits(['update:modelValue', 'submitted'])

// ---------- 响应式状态 ----------

// 对话框显示状态（本地副本，与父组件双向同步）
const visible = ref(false)
// 提交按钮 loading 状态
const loading = ref(false)
// 表单组件引用，用于触发表单校验
const formRef = ref(null)
// 认领表单数据
const form = reactive({ description: '', contact: '' })
// 表单校验规则
const rules = {
  description: [{ required: true, message: '非外观描述10-300字', min: 10, max: 300, trigger: 'blur' }],
  contact: [{ required: true, message: '联系方式不能为空', trigger: 'blur' }]
}

// ---------- Watch ----------

// 监听父组件传入的 modelValue，同步到本地 visible
watch(() => props.modelValue, v => { visible.value = v })
// 监听本地 visible 变化，同步回父组件的 v-model
watch(visible, v => { emit('update:modelValue', v) })

// ---------- 方法 ----------

// 关闭对话框时重置表单字段
const resetForm = () => { form.description = ''; form.contact = '' }

// 提交认领申请
const submit = async () => {
  // 先进行表单校验，校验失败则终止提交
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    // 调用认领 API，携带物品 ID、非外观描述和联系方式
    await applyClaim({ itemId: props.itemId, description: form.description, contact: form.contact })
    ElMessage.success('认领申请已提交，请等待管理员审核')
    // 关闭对话框
    visible.value = false
    // 通知父组件已成功提交，便于刷新列表等操作
    emit('submitted')
  } finally { loading.value = false }
}
</script>
