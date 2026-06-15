<template>
  <!-- 登录/注册页面：整页居中布局 -->
  <div class="page">
    <!-- 卡片容器 -->
    <div class="card">
      <!-- Logo 与系统名称 -->
      <div class="logo"><span class="mark"><svg viewBox="0 0 15 15" fill="none" stroke="#fff" stroke-width="1.8"><circle cx="5.5" cy="5.5" r="4.5"/><path d="M9 9l5.5 5.5"/></svg></span><span>校园失物招领</span></div>
      <!-- 根据 isRegister 状态切换标题 -->
      <h2>{{ isRegister?'注册账号':'登录' }}</h2>
      <!-- 表单：绑定了校验规则 rules，使用顶部标签布局 -->
      <el-form :model="form" :rules="rules" ref="formRef" label-position="top" size="large">
        <!-- 用户名输入 -->
        <el-form-item label="用户名" prop="username"><el-input v-model="form.username" placeholder="请输入用户名" /></el-form-item>
        <!-- 密码输入（带显示/隐藏切换） -->
        <el-form-item label="密码" prop="password"><el-input v-model="form.password" type="password" placeholder="请输入密码" show-password /></el-form-item>
        <!-- 注册模式下才显示的额外字段 -->
        <template v-if="isRegister">
          <!-- 确认密码 -->
          <el-form-item label="确认密码" prop="confirmPassword"><el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码" show-password /></el-form-item>
          <!-- 真实姓名 -->
          <el-form-item label="真实姓名" prop="realName"><el-input v-model="form.realName" placeholder="请输入真实姓名" /></el-form-item>
          <!-- 手机号 -->
          <el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" placeholder="请输入手机号" /></el-form-item>
        </template>
        <!-- 提交按钮，带 loading 状态 -->
        <el-form-item><el-button type="primary" @click="submit" :loading="loading" style="width:100%">{{ isRegister?'注册':'登录' }}</el-button></el-form-item>
      </el-form>
      <!-- 登录/注册模式切换链接 -->
      <p class="switch">{{ isRegister?'已有账号？':'没有账号？' }}<a href="#" @click.prevent="isRegister=!isRegister">{{ isRegister?'去登录':'去注册' }}</a></p>
    </div>
  </div>
</template>

<script setup>
// ==============================
// 登录/注册页面 —— 脚本逻辑
// ==============================
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

// ========== 响应式状态 ==========

// 是否为注册模式（false 为登录模式）
const isRegister = ref(false)
// 提交按钮的 loading 状态
const loading = ref(false)
// 表单组件引用，用于触发表单校验
const formRef = ref(null)
// 表单数据对象（含登录和注册所需的全部字段）
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  phone: ''
})

// ========== 表单校验规则 ==========

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '4-20位', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '6-20位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      // 自定义校验器：确认密码必须与密码一致
      validator: (_, v, cb) => {
        if (v !== form.password) cb(new Error('两次密码不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' }
  ],
  phone: [
    // 中国手机号正则：1 开头，后跟 10 位数字
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

// ========== 表单提交 ==========

/**
 * submit — 登录 / 注册表单提交处理
 * 1. 先执行表单校验，校验不通过则直接返回
 * 2. 根据 isRegister 状态决定调用注册接口还是登录接口
 * 3. 注册成功后清空密码相关字段并切回登录模式
 * 4. 登录成功后跳转到首页
 * 5. 无论成功或失败，finally 中重置 loading 状态
 */
const submit = async () => {
  // 触发表单整体校验，校验失败则中止
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    if (isRegister.value) {
      // 注册：展开 form 所有字段传给注册接口
      await userStore.register({ ...form })
      ElMessage.success('注册成功，请登录')
      // 注册成功后切回登录模式，并清空密码相关字段
      isRegister.value = false
      form.password = ''
      form.confirmPassword = ''
    } else {
      // 登录：仅传用户名和密码
      await userStore.login(form.username, form.password)
      ElMessage.success('登录成功')
      // 登录成功后跳转首页
      router.push('/')
    }
  } finally {
    // 无论请求成功还是失败，都要关闭 loading
    loading.value = false
  }
}
</script>

<style scoped>
/* ============================== */
/* 登录/注册页面 —— 样式           */
/* ============================== */

/* 页面容器：全屏居中，顶部留出导航栏空间 */
.page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg);
  padding-top: 60px;
}

/* 卡片：白色圆角容器，居中固定宽度 */
.card {
  background: var(--white);
  padding: 48px 44px;
  border-radius: 20px;
  width: 400px;
  border: 1px solid var(--border);
  box-shadow: var(--shadow);
}

/* Logo 区域：水平居中排列 */
.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  justify-content: center;
  margin-bottom: 16px;
  color: var(--text);
  font-weight: 600;
}

/* Logo 图标容器（深色圆角方块） */
.mark {
  width: 28px;
  height: 28px;
  background: #1D1D1F;
  border-radius: 7px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.mark svg {
  width: 14px;
  height: 14px;
}

/* 标题（登录 / 注册账号） */
h2 {
  text-align: center;
  font-size: 22px;
  margin-bottom: 28px;
  font-weight: 700;
}

/* 模式切换文字 */
.switch {
  text-align: center;
  font-size: 13px;
  color: var(--text-secondary);
  margin-top: 12px;
}

/* 切换链接 */
.switch a {
  color: var(--blue);
  font-weight: 500;
}
</style>
