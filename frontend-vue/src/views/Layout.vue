<template>
  <el-container style="height: 100vh;">
    <el-aside width="220px" style="background:#fff;">
      <div class="logo">HR绩效系统</div>
      <el-menu :default-active="route.path" router>
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon>仪表盘</el-menu-item>
        <el-menu-item index="/employees"><el-icon><User /></el-icon>员工管理</el-menu-item>
        <el-sub-menu index="/evaluation">
          <template #title><el-icon><EditPen /></el-icon>绩效评价</template>
          <el-menu-item index="/evaluation">评价记录</el-menu-item>
          <el-menu-item index="/evaluation-matrices">评价关系</el-menu-item>
          <el-menu-item index="/evaluation-progress">评价进度</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="/performance">
          <template #title><el-icon><Trophy /></el-icon>绩效考核</template>
          <el-menu-item index="/performance">周期与目标</el-menu-item>
          <el-menu-item index="/assessment-templates">考核模板</el-menu-item>
          <el-menu-item index="/kpi-templates">指标库</el-menu-item>
          <el-menu-item index="/goal-changes">目标变更</el-menu-item>
          <el-menu-item index="/distribution-rules">分布规则</el-menu-item>
          <el-menu-item index="/distribution-check">结果校准</el-menu-item>
          <el-menu-item index="/interviews">绩效面谈</el-menu-item>
          <el-menu-item index="/improvement-plans">PIP计划</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/appeals"><el-icon><Warning /></el-icon>绩效申诉</el-menu-item>
        <el-sub-menu index="/reports">
          <template #title><el-icon><TrendCharts /></el-icon>报表统计</template>
          <el-menu-item index="/reports">综合报表</el-menu-item>
          <el-menu-item index="/performance-archive">绩效档案</el-menu-item>
          <el-menu-item index="/talent-grid">人才九宫格</el-menu-item>
          <el-menu-item index="/trend-analysis">个人趋势分析</el-menu-item>
          <el-menu-item index="/turnover-risks">离职风险预警</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/notifications"><el-icon><Bell /></el-icon>消息通知</el-menu-item>
        <el-menu-item index="/audit-logs"><el-icon><Document /></el-icon>审计日志</el-menu-item>
        <el-sub-menu index="/system" v-if="isAdminOrHr">
          <template #title><el-icon><Setting /></el-icon>系统管理</template>
          <el-menu-item index="/data-permissions">数据权限</el-menu-item>
          <el-menu-item index="/evaluation-weights">评价权重</el-menu-item>
          <el-menu-item index="/bonus-configs">奖金/调薪</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/calibration-meetings"><el-icon><DataAnalysis /></el-icon>校准会议</el-menu-item>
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
import { computed } from 'vue'
import { UserFilled, Setting } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
auth.fetchMe()

const isAdminOrHr = computed(() => auth.user?.role === 'ADMIN' || auth.user?.role === 'HR')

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
