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
              <el-checkbox v-model="remember">记住账号</el-checkbox>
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
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const activeTab = ref('login')
const loading = ref(false)

const loginForm = ref({ email: '', password: '' })
const regForm = ref({ email: '', password: '', name: '' })
const remember = ref(false)

const REMEMBER_KEY = 'remember_login'
const SAVED_EMAIL_KEY = 'saved_email'

watch(remember, (val) => {
  if (!val) {
    localStorage.removeItem(REMEMBER_KEY)
    localStorage.removeItem(SAVED_EMAIL_KEY)
  }
})

onMounted(() => {
  if (localStorage.getItem(REMEMBER_KEY) === 'true') {
    remember.value = true
    // 去掉读出时可能夹带的前后空格，避免 '@Email' 把合法邮箱当成非法
    const saved = (localStorage.getItem(SAVED_EMAIL_KEY) || '').trim()
    if (saved) localStorage.setItem(SAVED_EMAIL_KEY, saved)
    loginForm.value.email = saved
  }
})

function saveCredentials() {
  if (remember.value) {
    localStorage.setItem(REMEMBER_KEY, 'true')
    // 落盘前先 trim，保证下次回填的也是干净值，不再污染 @Email 校验
    const email = loginForm.value.email.trim()
    loginForm.value.email = email
    localStorage.setItem(SAVED_EMAIL_KEY, email)
  } else {
    localStorage.removeItem(REMEMBER_KEY)
    localStorage.removeItem(SAVED_EMAIL_KEY)
  }
}

async function onLogin() {
  loading.value = true
  try {
    // 提交时同步 trim 一次，覆盖浏览器自动填充/粘贴带空格的边界场景
    await auth.login(loginForm.value.email.trim(), loginForm.value.password.trim())
    saveCredentials()
    ElMessage.success('登录成功')
    router.push('/')
  } catch (error: unknown) {
    // 错误已由 request.ts 统一提示，此处仅做兜底
  } finally { loading.value = false }
}

async function onRegister() {
  loading.value = true
  try {
    await auth.register(regForm.value)
    ElMessage.success('注册成功，请登录')
    activeTab.value = 'login'
  } catch (error: unknown) {
    // 错误已由 request.ts 统一提示，此处仅做兜底
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-wrap { height: 100vh; display: flex; align-items: center; justify-content: center; background: #f0f2f5; }
.login-card { width: 400px; }
.title { text-align: center; margin-bottom: 20px; color: #409eff; }
.hint { text-align: center; color: #999; font-size: 12px; margin-top: 10px; }
</style>
