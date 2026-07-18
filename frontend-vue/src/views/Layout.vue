<template>
  <el-container style="height: 100vh;">
    <el-aside width="220px" style="background:#fff;">
      <div class="logo">HR绩效系统</div>
      <el-menu :default-active="route.path" router>
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon>仪表盘</el-menu-item>
        <el-menu-item index="/employees"><el-icon><User /></el-icon>员工管理</el-menu-item>
        <el-menu-item index="/my-tasks"><el-icon><Bell /></el-icon>我的待办</el-menu-item>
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
        <el-sub-menu index="/work-reports">
          <template #title><el-icon><Document /></el-icon>工作汇报</template>
          <el-menu-item index="/work-reports">我的汇报</el-menu-item>
          <el-menu-item index="/work-reports/review" v-if="isAdminOrHr || auth.user?.role === 'MANAGER'">汇报审阅</el-menu-item>
        </el-sub-menu>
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
          <el-menu-item index="/users">用户管理</el-menu-item>
          <el-menu-item index="/data-permissions">数据权限</el-menu-item>
          <el-menu-item index="/evaluation-weights">评价权重</el-menu-item>
          <el-menu-item index="/workflow-definitions">流程定义</el-menu-item>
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
              <el-dropdown-item divided command="changePassword">修改密码</el-dropdown-item>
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

  <!-- 修改密码弹窗 -->
  <el-dialog v-model="pwdVisible" title="修改密码" width="420px" :close-on-click-modal="false">
    <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px" @submit.prevent="submitChangePassword">
      <el-form-item label="旧密码" prop="oldPassword">
        <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="至少 6 位" />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="pwdVisible = false">取消</el-button>
      <el-button type="primary" :loading="pwdLoading" @click="submitChangePassword">确认修改</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { computed, ref, reactive } from 'vue'
import { UserFilled, Setting } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
auth.fetchMe()

const isAdminOrHr = computed(() => auth.user?.role === 'ADMIN' || auth.user?.role === 'HR')

// 修改密码弹窗状态
const pwdVisible = ref(false)
const pwdLoading = ref(false)
const pwdFormRef = ref()
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码至少 6 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_: unknown, value: string, cb: (err?: Error) => void) => {
        if (value !== pwdForm.newPassword) cb(new Error('两次输入的新密码不一致'))
        else cb()
      },
      trigger: 'blur',
    },
  ],
}

function handleCommand(cmd: string) {
  if (cmd === 'logout') {
    auth.logout()
    router.push('/login')
  } else if (cmd === 'changePassword') {
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    pwdVisible.value = true
  }
}

async function submitChangePassword() {
  if (!pwdFormRef.value) return
  try {
    await pwdFormRef.value.validate()
  } catch {
    return
  }
  pwdLoading.value = true
  try {
    const res: any = await auth.changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword,
      confirmPassword: pwdForm.confirmPassword,
    })
    if (res?.success) {
      ElMessage.success(res?.message || '密码修改成功，请使用新密码重新登录')
      pwdVisible.value = false
      auth.logout()
      router.push('/login')
    } else {
      ElMessage.error(res?.error || '密码修改失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.error || e?.message || '密码修改失败')
  } finally {
    pwdLoading.value = false
  }
}
</script>

<style scoped>
.logo { height: 60px; display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: bold; color: #409eff; }
.user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
</style>
