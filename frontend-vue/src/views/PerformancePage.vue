<template>
  <div>
    <h2 style="margin-bottom:16px">绩效考核</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="考核周期" name="cycles">
        <el-button type="primary" @click="cycleDialog = true" style="margin-bottom:16px">新建周期</el-button>
        <el-table :data="cycles" stripe>
          <el-table-column prop="name" label="名称" width="200" />
          <el-table-column label="开始日期" width="120"><template #default="{row}">{{ row.startDate?.slice(0,10) }}</template></el-table-column>
          <el-table-column label="结束日期" width="120"><template #default="{row}">{{ row.endDate?.slice(0,10) }}</template></el-table-column>
          <el-table-column label="状态" width="100"><template #default="{row}"><el-tag>{{ row.status }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="200">
            <template #default="{row}">
              <el-button v-if="row.status === 'DRAFT'" link type="primary" @click="updateStatus(row.id, 'ACTIVE')">启动</el-button>
              <el-button v-if="row.status === 'ACTIVE'" link type="warning" @click="updateStatus(row.id, 'REVIEWING')">开始评审</el-button>
              <el-button v-if="row.status === 'REVIEWING'" link type="success" @click="updateStatus(row.id, 'COMPLETED')">结束考核</el-button>
              <el-button v-if="row.status === 'COMPLETED'" link type="info" @click="updateStatus(row.id, 'CLOSED')">关闭</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="绩效目标" name="goals">
        <div style="margin-bottom:16px">
          <el-select v-model="selectedCycle" placeholder="筛选周期" clearable style="width:200px;margin-right:8px">
            <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-button type="primary" @click="goalDialog = true">添加目标</el-button>
          <el-button @click="fetchRiskGoals">查看风险预警</el-button>
        </div>
        <el-table :data="goals" stripe>
          <el-table-column prop="title" label="目标" width="180" />
          <el-table-column label="员工" width="100"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
          <el-table-column prop="weight" label="权重" width="80" />
          <el-table-column label="进展" width="120"
            ><template #default="{row}">
              <el-progress :percentage="row.progress || 0" :status="row.progress >= 80 ? 'success' : row.progress >= 50 ? '' : 'exception'" />
            </template></el-table-column
          >
          <el-table-column prop="selfScore" label="自评分" width="80" />
          <el-table-column prop="managerScore" label="上级评分" width="80" />
          <el-table-column label="操作" width="120"
            ><template #default="{row}">
              <el-button link type="primary" @click="openProgressDialog(row)">更新进展</el-button>
            </template></el-table-column
          >
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="风险预警" name="risks">
        <el-table :data="riskGoals" stripe>
          <el-table-column prop="goal.title" label="目标" width="180" />
          <el-table-column label="员工" width="100"><template #default="{row}">{{ row.goal?.employee?.user?.name }}</template></el-table-column>
          <el-table-column prop="expectedProgress" label="预期进度" width="100" />
          <el-table-column prop="actualProgress" label="实际进度" width="100" />
          <el-table-column prop="gap" label="差距" width="100"
            ><template #default="{row}"><el-tag type="danger">{{ row.gap }}%</el-tag></template></el-table-column
          >
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog title="更新目标进展" v-model="progressDialog" width="400">
      <el-form :model="progressForm">
        <el-form-item label="完成进度(%)"><el-slider v-model="progressForm.progress" :max="100" show-stops /></el-form-item>
        <el-form-item label="实际值"><el-input v-model="progressForm.actualValue" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="progressDialog = false">取消</el-button><el-button type="primary" @click="submitProgress">确定</el-button></template>
    </el-dialog>

    <el-dialog title="新建考核周期" v-model="cycleDialog" width="600">
      <el-form :model="cycleForm">
        <el-form-item label="名称"><el-input v-model="cycleForm.name" /></el-form-item>
        <el-form-item label="考核开始"><el-date-picker v-model="cycleForm.startDate" style="width:100%" /></el-form-item>
        <el-form-item label="考核结束"><el-date-picker v-model="cycleForm.endDate" style="width:100%" /></el-form-item>
        <el-form-item label="评审开始"><el-date-picker v-model="cycleForm.reviewStart" style="width:100%" /></el-form-item>
        <el-form-item label="评审结束"><el-date-picker v-model="cycleForm.reviewEnd" style="width:100%" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="cycleForm.description" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="cycleDialog = false">取消</el-button><el-button type="primary" @click="submitCycle">确定</el-button></template>
    </el-dialog>

    <el-dialog title="添加绩效目标" v-model="goalDialog" width="600">
      <el-form :model="goalForm">
        <el-form-item label="考核周期"><el-select v-model="goalForm.cycleId"><el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="员工ID"><el-input-number v-model="goalForm.employeeId" style="width:100%" /></el-form-item>
        <el-form-item label="标题"><el-input v-model="goalForm.title" /></el-form-item>
        <el-form-item label="权重"><el-input-number v-model="goalForm.weight" :min="0" :max="100" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="goalDialog = false">取消</el-button><el-button type="primary" @click="submitGoal">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const activeTab = ref('cycles')
const cycles = ref<any[]>([])
const goals = ref<any[]>([])
const riskGoals = ref<any[]>([])
const selectedCycle = ref<number | undefined>()
const cycleDialog = ref(false)
const goalDialog = ref(false)
const progressDialog = ref(false)
const cycleForm = ref<any>({})
const goalForm = ref<any>({})
const progressForm = ref<any>({})

async function fetchCycles() {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) cycles.value = res.data
    else ElMessage.error(res.error || '获取考核周期失败')
  } catch (e: any) {
    // 响应拦截器已统一提示
  }
}
async function fetchGoals() {
  try {
    const params = selectedCycle.value ? { cycleId: selectedCycle.value } : {}
    const res: any = await api.get('/goals', { params })
    if (res.success) goals.value = res.data
    else ElMessage.error(res.error || '获取绩效目标失败')
  } catch (e: any) {}
}
async function fetchRiskGoals() {
  try {
    const res: any = await api.get('/goals/risks', { params: selectedCycle.value ? { cycleId: selectedCycle.value } : {} })
    if (res.success) {
      riskGoals.value = res.data
      activeTab.value = 'risks'
    } else {
      ElMessage.error(res.error || '获取风险预警失败')
    }
  } catch (e: any) {}
}
onMounted(() => { fetchCycles(); fetchGoals() })
watch(selectedCycle, fetchGoals)

function openProgressDialog(row: any) {
  progressForm.value = { id: row.id, progress: row.progress || 0, actualValue: row.actualValue || '' }
  progressDialog.value = true
}

async function submitProgress() {
  try {
    const res: any = await api.patch(`/goals/${progressForm.value.id}/progress`, { progress: progressForm.value.progress, actualValue: progressForm.value.actualValue })
    if (res.success) {
      ElMessage.success('进展更新成功')
      progressDialog.value = false
      fetchGoals()
    } else {
      ElMessage.error(res.error || '进展更新失败')
    }
  } catch (e: any) {}
}

async function submitCycle() {
  try {
    const fmt = (d: any) => d ? new Date(d).toISOString().slice(0,10) : ''
    const res: any = await api.post('/cycles', { ...cycleForm.value, startDate: fmt(cycleForm.value.startDate), endDate: fmt(cycleForm.value.endDate), reviewStart: fmt(cycleForm.value.reviewStart), reviewEnd: fmt(cycleForm.value.reviewEnd) })
    if (res.success) {
      ElMessage.success('创建成功')
      cycleDialog.value = false
      cycleForm.value = {}
      fetchCycles()
    } else {
      ElMessage.error(res.error || '创建失败')
    }
  } catch (e: any) {}
}
async function submitGoal() {
  try {
    const res: any = await api.post('/goals', goalForm.value)
    if (res.success) {
      ElMessage.success('创建成功')
      goalDialog.value = false
      goalForm.value = {}
      fetchGoals()
    } else {
      ElMessage.error(res.error || '创建失败')
    }
  } catch (e: any) {}
}
async function updateStatus(id: number, status: string) {
  try {
    const res: any = await api.patch(`/cycles/${id}/status`, { status })
    if (res.success) {
      ElMessage.success('状态更新成功')
      fetchCycles()
    } else {
      ElMessage.error(res.error || '状态更新失败')
    }
  } catch (e: any) {}
}
</script>
