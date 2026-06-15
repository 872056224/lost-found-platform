<template>
  <!-- 归还申请弹窗：用户填写联系方式、补充说明，选择交付方式后提交归还申请 -->
  <el-dialog v-model="visible" title="申请归还物品" width="460px" @close="resetForm">
    <!-- 表单区域：联系方式、补充说明、交付方式 -->
    <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
      <!-- 联系方式：必填项 -->
      <el-form-item label="联系方式" prop="contact">
        <el-input v-model="form.contact" placeholder="手机号或微信号，以便联系您" />
      </el-form-item>
      <!-- 补充说明：可选的文本域 -->
      <el-form-item label="补充说明（可选）">
        <el-input v-model="form.description" type="textarea" :rows="2" placeholder="选填：如捡到地点、时间等" />
      </el-form-item>
      <!-- 交付方式：必选项，二选一 -->
      <el-form-item label="交付方式" prop="resolutionType" required>
        <el-radio-group v-model="form.resolutionType">
          <el-radio :value="0">交换联系方式，自行商议</el-radio>
          <el-radio :value="1">送至仓库，由管理员转交</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    <!-- 底部操作按钮 -->
    <template #footer>
      <el-button @click="visible=false">取消</el-button>
      <el-button type="primary" @click="submit" :loading="loading">提交申请</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { applyReturn } from '@/api/claim' // 归还申请 API

// ==================== 组件 Props 与 Emits ====================

/** 父组件传入的属性：modelValue 控制弹窗显隐，itemId 为需要归还的物品 ID */
const props = defineProps({ modelValue: Boolean, itemId: Number })

/** 向父组件发射的事件：v-model 双向绑定 和 申请提交成功通知 */
const emit = defineEmits(['update:modelValue', 'submitted'])

// ==================== 响应式状态 ====================

/** 弹窗的显示/隐藏状态（内部使用，与父组件 v-model 同步） */
const visible = ref(false)

/** 提交按钮的加载状态，防止重复点击 */
const loading = ref(false)

/** 表单组件引用，用于触发表单校验 */
const formRef = ref(null)

/** 归还申请表单数据 */
const form = reactive({ contact: '', description: '', resolutionType: null })

/** 表单校验规则 */
const rules = {
  contact: [{ required: true, message: '联系方式不能为空', trigger: 'blur' }],
  resolutionType: [{ required: true, message: '请选择交付方式', trigger: 'change' }]
}

// ==================== 双向绑定同步 (父组件 modelValue <-> 内部 visible) ====================

/** 监听父组件传入的 modelValue，同步到内部 visible */
watch(() => props.modelValue, v => { visible.value = v })

/** 监听内部 visible 变化，同步回父组件的 modelValue */
watch(visible, v => { emit('update:modelValue', v) })

// ==================== 方法 ====================

/** 重置表单字段为空（弹窗关闭时触发） */
const resetForm = () => { form.contact = ''; form.description = ''; form.resolutionType = null }

/** 提交归还申请：校验表单 -> 调用 API -> 提示成功 -> 关闭弹窗 -> 通知父组件刷新 */
const submit = async () => {
  // 触发表单校验，校验不通过则直接返回
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    // 调用后端归还申请 API
    await applyReturn({ itemId: props.itemId, contact: form.contact, description: form.description, resolutionType: form.resolutionType })
    ElMessage.success('归还申请已提交，请等待管理员审核')
    visible.value = false // 关闭弹窗
    emit('submitted') // 通知父组件申请已提交，用于刷新列表等操作
  } finally { loading.value = false } // 无论成功失败，都要关闭 loading
}
</script>
