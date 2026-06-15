<template>
  <div class="page" style="padding-top:80px">
    <div class="card" v-loading="loading">
      <!-- 修改个人信息区域 -->
      <h2>修改个人信息</h2>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px" size="large" style="max-width:440px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="修改用户名（不可重复）" />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="手机号" />
        </el-form-item>
        <el-form-item>
          <!-- 点击触发 saveProfile 方法，saving 为 true 时按钮显示加载状态 -->
          <el-button type="primary" @click="saveProfile" :loading="saving">保存信息</el-button>
        </el-form-item>
      </el-form>

      <el-divider />

      <!-- 修改密码区域 -->
      <h3 style="font-size:16px;font-weight:600;margin-bottom:20px">修改密码</h3>
      <el-form :model="pwdForm" :rules="pwdRules" ref="pwdRef" label-width="100px" size="large" style="max-width:440px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入原密码" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" placeholder="至少6位" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="再次输入新密码" show-password />
        </el-form-item>
        <el-form-item>
          <!-- 点击触发 savePassword 方法，savingPwd 为 true 时按钮显示加载状态 -->
          <el-button type="primary" @click="savePassword" :loading="savingPwd">修改密码</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
// ==================== 依赖导入 ====================
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMe, updateProfile } from '@/api/auth'   // 获取当前用户信息 / 更新个人信息接口
import request from '@/api/request'                    // 通用请求实例，用于调用修改密码接口

// ==================== 表单引用 ====================
const formRef = ref(null); const pwdRef = ref(null)   // 个人信息表单 / 密码表单的模板引用

// ==================== 加载状态 ====================
const loading = ref(false)   // 页面初始化加载中
const saving = ref(false)    // 保存个人信息按钮加载中
const savingPwd = ref(false) // 修改密码按钮加载中

// ==================== 个人信息表单数据与校验规则 ====================
const form = reactive({ username:'', realName:'', phone:'' })
const rules = {
  username: [{required:true,message:'不能为空'},{min:4,max:20,message:'4-20位'}],
  realName: [{required:true,message:'不能为空'}],
  phone: [{pattern:/^1\d{10}$/,message:'手机号格式不正确'}]  // 以1开头的11位手机号
}

// ==================== 密码修改表单数据与校验规则 ====================
const pwdForm = reactive({ oldPassword:'', newPassword:'', confirmPassword:'' })

/**
 * 自定义校验函数：确认密码必须与新密码一致
 * @param {Object} rule   - 校验规则
 * @param {string} value  - 当前输入值
 * @param {Function} callback - 校验完成后的回调，无错误时调用 callback()，有错误时调用 callback(new Error('xxx'))
 */
const validateConfirm = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) callback(new Error('两次密码不一致'))
  else callback()
}
const pwdRules = {
  oldPassword: [{required:true,message:'请输入原密码'}],
  newPassword: [{required:true,min:6,max:20,message:'6-20位'}],
  confirmPassword: [{required:true,message:'请确认新密码'},{validator:validateConfirm,trigger:'blur'}]  // blur 时触发自定义校验
}

// ==================== 生命周期：页面挂载时加载当前用户信息 ====================
/**
 * 组件挂载后自动获取当前登录用户的信息，回填到个人信息表单
 */
onMounted(async () => {
  loading.value = true
  try { const u = await getMe(); form.username = u.username||''; form.realName = u.realName||''; form.phone = u.phone||'' }
  finally { loading.value = false }  // 无论成功或失败，都要结束 loading 状态
})

// ==================== 方法：保存个人信息 ====================
/**
 * 提交并保存修改后的个人信息
 * 先进行表单校验，校验通过后调用 updateProfile 接口提交数据
 */
const saveProfile = async () => {
  // 表单校验：校验失败时 catch 返回 false，阻止后续提交
  const v = await formRef.value.validate().catch(()=>false); if(!v) return
  saving.value = true
  try { await updateProfile({...form}); ElMessage.success('信息保存成功') }  // 展开 form 对象传递参数
  finally { saving.value = false }
}

// ==================== 方法：修改密码 ====================
/**
 * 校验并提交密码修改
 * 先进行表单校验（含确认密码一致性检查），校验通过后调用后端接口修改密码
 */
const savePassword = async () => {
  // 表单校验：校验失败时 catch 返回 false，阻止后续提交
  const v = await pwdRef.value.validate().catch(()=>false); if(!v) return
  savingPwd.value = true
  try {
    // 调用后端 /auth/password 接口，传递原密码和新密码
    await request.put('/auth/password', { oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    // 清空密码表单，避免残留敏感数据
    pwdForm.oldPassword = ''; pwdForm.newPassword = ''; pwdForm.confirmPassword = ''
  } finally { savingPwd.value = false }
}
</script>

<style scoped>
.page { max-width:600px; margin:0 auto; padding:24px; }
.card { background:#fff; border-radius:16px; padding:36px; border:1px solid var(--border); }
h2 { font-size:22px; font-weight:700; margin-bottom:28px; }
</style>
