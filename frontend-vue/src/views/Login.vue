<template>
  <div class="login-wrap">
    <el-card class="login-card">
      <h2 class="title">人力绩效管理系统</h2>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="登录" name="login">
          <el-form :model="loginForm" @submit.prevent="onLogin">
            <el-form-item>
              <el-input v-model="loginForm.email" placeholder="邮箱" prefix-icon="User" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="loginForm.password" type="password" placeholder="密码" prefix-icon="Lock" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="onLogin" :loading="loading" style="width:100%">登录</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form :model="regForm" @submit.prevent="onRegister">
            <el-form-item>
              <el-input v-model="regForm.name" placeholder="姓名" prefix-icon="User" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.email" placeholder="邮箱" prefix-icon="Message" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.password" type="password" placeholder="密码" prefix-icon="Lock" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="onRegister" :loading="loading" style="width:100%">注册</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
      <div class="hint">测试账号: admin@company.com / 123456</div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const activeTab = ref('login')
const loading = ref(false)

const loginForm = ref({ email: '', password: '' })
const regForm = ref({ email: '', password: '', name: '' })

async function onLogin() {
  loading.value = true
  try {
    await auth.login(loginForm.value.email, loginForm.value.password)
    ElMessage.success('登录成功')
    router.push('/')
  } finally { loading.value = false }
}

async function onRegister() {
  loading.value = true
  try {
    await auth.register(regForm.value)
    ElMessage.success('注册成功，请登录')
    activeTab.value = 'login'
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-wrap { height: 100vh; display: flex; align-items: center; justify-content: center; background: #f0f2f5; }
.login-card { width: 400px; }
.title { text-align: center; margin-bottom: 20px; color: #409eff; }
.hint { text-align: center; color: #999; font-size: 12px; margin-top: 10px; }
</style>
