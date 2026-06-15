<template>
  <div class="forbidden"><h1>403</h1><p>抱歉，您没有权限访问该页面</p><el-button type="primary" @click="$router.push('/')">返回首页</el-button></div>
</template>
<style scoped>
.forbidden { text-align:center; padding:100px 24px; }
.forbidden h1 { font-size:64px; color:var(--text-lighter); margin-bottom:8px; }
.forbidden p { font-size:16px; color:var(--text-light); margin-bottom:24px; }
</style>
