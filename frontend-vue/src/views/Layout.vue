<template>
  <el-container style="height: 100vh;">
    <el-aside width="220px" style="background:#fff;">
      <div class="logo">HR绩效系统</div>
      <el-menu :default-active="route.path" router>
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon>仪表盘</el-menu-item>
        <el-menu-item index="/employees"><el-icon><User /></el-icon>员工管理</el-menu-item>
        <el-menu-item index="/performance"><el-icon><Trophy /></el-icon>绩效考核</el-menu-item>
        <el-menu-item index="/evaluation"><el-icon><EditPen /></el-icon>绩效评价</el-menu-item>
        <el-menu-item index="/reports"><el-icon><TrendCharts /></el-icon>报表统计</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="background:#fff;display:flex;align-items:center;justify-content:flex-end;">
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="28" :icon="UserFilled" />
            {{ auth.user?.name }}
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item disabled>{{ auth.user?.role }}</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main style="background:#f0f2f5;">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { UserFilled } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
auth.fetchMe()

function handleCommand(cmd: string) {
  if (cmd === 'logout') {
    auth.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.logo { height: 60px; display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: bold; color: #409eff; }
.user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
</style>
