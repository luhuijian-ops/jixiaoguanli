<template>
  <div>
    <h2 style="margin-bottom:16px">绩效考核</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="考核周期" name="cycles">
        <el-button type="primary" @click="openCycleDialog()" style="margin-bottom:16px">新建周期</el-button>
        <el-table :data="cycles" stripe>
          <el-table-column prop="name" label="名称" width="200" />
          <el-table-column label="开始日期" width="120"><template #default="{row}">{{ row.startDate?.slice(0,10) }}</template></el-table-column>
          <el-table-column label="结束日期" width="120"><template #default="{row}">{{ row.endDate?.slice(0,10) }}</template></el-table-column>
          <el-table-column label="状态" width="100"><template #default="{row}"><el-tag>{{ row.status }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="280">
            <template #default="{row}">
              <el-button link type="primary" @click="openCycleDialog(row)">编辑</el-button>
              <el-button v-if="row.status === 'DRAFT'" link type="primary" :loading="updatingIds.has(row.id)" :disabled="updatingIds.has(row.id)" @click="updateStatus(row.id, 'ACTIVE')">启动</el-button>
              <el-button v-if="row.status === 'ACTIVE'" link type="warning" :loading="updatingIds.has(row.id)" :disabled="updatingIds.has(row.id)" @click="updateStatus(row.id, 'REVIEWING')">开始评审</el-button>
              <el-button v-if="row.status === 'REVIEWING'" link type="success" :loading="updatingIds.has(row.id)" :disabled="updatingIds.has(row.id)" @click="updateStatus(row.id, 'COMPLETED')">结束考核</el-button>
              <el-button v-if="row.status === 'COMPLETED'" link type="info" :loading="updatingIds.has(row.id)" :disabled="updatingIds.has(row.id)" @click="updateStatus(row.id, 'CLOSED')">关闭</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="绩效目标" name="goals">
        <div style="margin-bottom:16px;display:flex;gap:8px;flex-wrap:wrap;align-items:center">
          <el-select v-model="selectedCycle" placeholder="筛选周期" clearable style="width:200px">
            <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-select v-model="selectedEmployee" placeholder="选择员工" clearable filterable style="width:220px">
            <el-option v-for="e in employees" :key="e.id" :label="(e.user?.name || '-') + ' (' + e.employeeNo + ')'" :value="e.id" />
          </el-select>
          <el-button type="primary" @click="openGoalDialog()" :disabled="!selectedEmployee || !selectedCycle">添加目标</el-button>
          <el-button @click="fetchRiskGoals">查看风险预警</el-button>
        </div>
        <el-alert v-if="selectedEmployee && selectedCycle" :title="weightTip" :type="weightSum === 100 ? 'success' : 'warning'" :closable="false" style="margin-bottom:12px" />
        <el-table :data="goals" stripe>
          <el-table-column prop="title" label="目标" width="180" />
          <el-table-column label="员工" width="120"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
          <el-table-column label="来源" width="90"><template #default="{row}"><el-tag size="small" :type="row.source === 'CUSTOM' ? 'success' : 'info'">{{ row.source === 'CUSTOM' ? '自定义' : '模板' }}</el-tag></template></el-table-column>
          <el-table-column prop="targetValue" label="目标值" width="120" />
          <el-table-column prop="weight" label="权重" width="80" />
          <el-table-column label="进展" width="120"
            ><template #default="{row}">
              <el-progress :percentage="row.progress || 0" :status="row.progress >= 80 ? 'success' : row.progress >= 50 ? '' : 'exception'" />
            </template></el-table-column
          >
          <el-table-column prop="selfScore" label="自评分" width="80" />
          <el-table-column prop="managerScore" label="上级评分" width="80" />
          <el-table-column label="操作" width="200"
            ><template #default="{row}">
              <el-button link type="primary" @click="openProgressDialog(row)">更新进展</el-button>
              <el-button link type="primary" @click="openScoreDialog(row)">打分</el-button>
              <el-button link type="primary" @click="openGoalDialog(row)">编辑</el-button>
              <el-popconfirm title="确定删除该指标?" @confirm="handleDeleteGoal(row.id)">
                <template #reference><el-button link type="danger">删除</el-button></template>
              </el-popconfirm>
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

    <el-dialog :title="editingCycle ? '编辑考核周期' : '新建考核周期'" v-model="cycleDialog" width="600">
      <el-form :model="cycleForm">
        <el-form-item label="名称"><el-input v-model="cycleForm.name" /></el-form-item>
        <el-form-item label="考核开始"><el-date-picker v-model="cycleForm.startDate" style="width:100%" /></el-form-item>
        <el-form-item label="考核结束"><el-date-picker v-model="cycleForm.endDate" style="width:100%" /></el-form-item>
        <el-form-item label="评审开始"><el-date-picker v-model="cycleForm.reviewStart" style="width:100%" /></el-form-item>
        <el-form-item label="评审结束"><el-date-picker v-model="cycleForm.reviewEnd" style="width:100%" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="cycleForm.description" type="textarea" /></el-form-item>
        <el-alert v-if="editingCycle" type="info" :closable="false" title="编辑时仅修改名称与描述；状态由状态机控制，不可在此变更。" />
      </el-form>
      <template #footer><el-button @click="cycleDialog = false">取消</el-button><el-button type="primary" @click="submitCycle">确定</el-button></template>
    </el-dialog>

    <el-dialog title="目标打分" v-model="scoreDialog" width="500">
      <el-form :model="scoreForm">
        <el-form-item label="目标"><span>{{ scoreForm.title }}</span></el-form-item>
        <el-form-item label="权重"><span>{{ scoreForm.weight }}</span></el-form-item>
        <el-form-item label="自评分 (0-100)">
          <el-input-number v-model="scoreForm.selfScore" :min="0" :max="100" :step="0.5" :disabled="!canSelfScore" style="width:100%" />
          <div v-if="!canSelfScore" style="color:#999;font-size:12px;margin-top:4px">仅该目标的所属员工可打分</div>
        </el-form-item>
        <el-form-item label="上级评分 (0-100)">
          <el-input-number v-model="scoreForm.managerScore" :min="0" :max="100" :step="0.5" :disabled="!canManagerScore" style="width:100%" />
          <div v-if="!canManagerScore" style="color:#999;font-size:12px;margin-top:4px">仅该目标所属员工的上级可打分</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scoreDialog = false">取消</el-button>
        <el-button type="primary" @click="submitScore">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog :title="editingGoal ? '编辑绩效目标' : '添加绩效目标'" v-model="goalDialog" width="600">
      <el-form :model="goalForm">
        <el-form-item label="考核周期"><el-select v-model="goalForm.cycleId" disabled style="width:100%"><el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="员工"><el-select v-model="goalForm.employeeId" filterable style="width:100%" :disabled="!!editingGoal"><el-option v-for="e in employees" :key="e.id" :label="(e.user?.name || '-') + ' (' + e.employeeNo + ')'" :value="e.id" /></el-select></el-form-item>
        <el-form-item label="标题"><el-input v-model="goalForm.title" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="goalForm.description" type="textarea" /></el-form-item>
        <el-form-item label="目标值"><el-input v-model="goalForm.targetValue" /></el-form-item>
        <el-form-item label="权重(0-100)"><el-input-number v-model="goalForm.weight" :min="0" :max="100" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="goalDialog = false">取消</el-button><el-button type="primary" @click="submitGoal">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

interface User {
  id: number
  name?: string
}

interface Employee {
  id: number
  employeeNo: string
  user?: User
}

interface Cycle {
  id: number
  name: string
  startDate?: string
  endDate?: string
  reviewStart?: string
  reviewEnd?: string
  description?: string
  status: string
}

interface Goal {
  id: number
  title: string
  description?: string
  targetValue?: string
  actualValue?: string
  weight: number
  progress?: number
  selfScore?: number
  managerScore?: number
  source?: string
  employee?: Employee
}

interface RiskGoal {
  goal?: Goal
  expectedProgress?: number
  actualProgress?: number
  gap?: number
}

const route = useRoute()
const auth = useAuthStore()
const activeTab = ref('cycles')
const cycles = ref<Cycle[]>([])
const goals = ref<Goal[]>([])
const riskGoals = ref<RiskGoal[]>([])
const employees = ref<Employee[]>([])
const selectedCycle = ref<number | undefined>()
const selectedEmployee = ref<number | undefined>()
const cycleDialog = ref(false)
const goalDialog = ref(false)
const progressDialog = ref(false)
const scoreDialog = ref(false)
const cycleForm = ref<Record<string, any>>({})
const goalForm = ref<Record<string, any>>({ source: 'CUSTOM' })
const progressForm = ref<Record<string, any>>({})
const scoreForm = ref<Record<string, any>>({})
const editingGoal = ref<Goal | null>(null)
const editingCycle = ref<Cycle | null>(null)
const updatingIds = ref<Set<number>>(new Set())

const weightSum = computed(() => goals.value.reduce((sum, g) => sum + (Number(g.weight) || 0), 0))
const weightTip = computed(() => `当前权重合计：${weightSum.value.toFixed(2)}%${weightSum.value === 100 ? '（已满足）' : '（需要等于 100%）'}`)

// 目标打分对话框的当前目标 + 权限（EMPLOYEE 只能自评；MANAGER+ 还能打上级评）
const scoringGoal = ref<Goal | null>(null)
const canSelfScore = ref(false)
const canManagerScore = ref(false)

function openScoreDialog(row: Goal) {
  scoringGoal.value = row
  scoreForm.value = {
    id: row.id,
    title: row.title,
    weight: row.weight,
    selfScore: row.selfScore ?? 0,
    managerScore: row.managerScore ?? 0
  }
  // 前端可见性：EMPLOYEE 仅可改 selfScore；MANAGER/HR/ADMIN 可改两项
  const role = auth.user?.role
  canSelfScore.value = !!role
  canManagerScore.value = role === 'MANAGER' || role === 'HR' || role === 'ADMIN'
  scoreDialog.value = true
}

async function submitScore() {
  if (!scoringGoal.value) return
  try {
    const res: { success: boolean; error?: string } = await api.put(`/goals/${scoringGoal.value.id}`, {
      selfScore: scoreForm.value.selfScore,
      managerScore: scoreForm.value.managerScore
    })
    if (res.success) {
      ElMessage.success('打分已保存')
      scoreDialog.value = false
      scoringGoal.value = null
      fetchGoals()
    } else {
      ElMessage.error(res.error || '打分失败')
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}

async function fetchCycles() {
  try {
    const res: { success: boolean; data?: Cycle[]; error?: string } = await api.get('/cycles')
    if (res.success && res.data) cycles.value = res.data
    else ElMessage.error(res.error || '获取考核周期失败')
  } catch (e: any) {
    // 响应拦截器已统一提示
  }
}
async function fetchEmployees() {
  try {
    const res: { success: boolean; data?: { list: Employee[] }; error?: string } = await api.get('/employees', { params: { page: 1, pageSize: 1000 } })
    if (res.success && res.data) employees.value = res.data.list
    else ElMessage.error(res.error || '获取员工列表失败')
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}
async function fetchGoals() {
  try {
    const params: Record<string, any> = {}
    if (selectedCycle.value) params.cycleId = selectedCycle.value
    if (selectedEmployee.value) params.employeeId = selectedEmployee.value
    const res: { success: boolean; data?: Goal[]; error?: string } = await api.get('/goals', { params })
    if (res.success && res.data) goals.value = res.data
    else ElMessage.error(res.error || '获取绩效目标失败')
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}
async function fetchRiskGoals() {
  try {
    const res: { success: boolean; data?: RiskGoal[]; error?: string } = await api.get('/goals/risks', { params: selectedCycle.value ? { cycleId: selectedCycle.value } : {} })
    if (res.success && res.data) {
      riskGoals.value = res.data
      activeTab.value = 'risks'
    } else {
      ElMessage.error(res.error || '获取风险预警失败')
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}
onMounted(() => {
  fetchCycles()
  fetchEmployees()
  if (route.query.tab) activeTab.value = route.query.tab as string
  if (route.query.cycleId) selectedCycle.value = Number(route.query.cycleId)
  if (route.query.employeeId) selectedEmployee.value = Number(route.query.employeeId)
  fetchGoals()
})
watch([selectedCycle, selectedEmployee], fetchGoals)

function openProgressDialog(row: Goal) {
  progressForm.value = { id: row.id, progress: row.progress || 0, actualValue: row.actualValue || '' }
  progressDialog.value = true
}

function openGoalDialog(row?: Goal) {
  editingGoal.value = row || null
  goalForm.value = row
    ? { ...row }
    : { cycleId: selectedCycle.value, employeeId: selectedEmployee.value, source: 'CUSTOM', title: '', description: '', targetValue: '', weight: 0 }
  goalDialog.value = true
}

async function submitProgress() {
  try {
    const res: { success: boolean; error?: string } = await api.patch(`/goals/${progressForm.value.id}/progress`, { progress: progressForm.value.progress, actualValue: progressForm.value.actualValue })
    if (res.success) {
      ElMessage.success('进展更新成功')
      progressDialog.value = false
      fetchGoals()
    } else {
      ElMessage.error(res.error || '进展更新失败')
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}

async function submitCycle() {
  try {
    const fmt = (d: any) => d ? new Date(d).toISOString().slice(0,10) : ''
    const payload = { ...cycleForm.value, startDate: fmt(cycleForm.value.startDate), endDate: fmt(cycleForm.value.endDate), reviewStart: fmt(cycleForm.value.reviewStart), reviewEnd: fmt(cycleForm.value.reviewEnd) }
    const url = editingCycle.value ? `/cycles/${editingCycle.value.id}` : '/cycles'
    const res: { success: boolean; error?: string } = editingCycle.value
      ? await api.put(url, payload)
      : await api.post(url, payload)
    if (res.success) {
      ElMessage.success(editingCycle.value ? '更新成功' : '创建成功')
      cycleDialog.value = false
      cycleForm.value = {}
      editingCycle.value = null
      fetchCycles()
    } else {
      ElMessage.error(res.error || (editingCycle.value ? '更新失败' : '创建失败'))
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}

function openCycleDialog(row?: Cycle) {
  editingCycle.value = row || null
  cycleForm.value = row
    ? { ...row, startDate: row.startDate?.slice(0,10), endDate: row.endDate?.slice(0,10), reviewStart: row.reviewStart?.slice(0,10), reviewEnd: row.reviewEnd?.slice(0,10) }
    : {}
  cycleDialog.value = true
}
async function submitGoal() {
  try {
    if (!goalForm.value.title || goalForm.value.weight === undefined || goalForm.value.weight === null) {
      ElMessage.error('请填写标题和权重')
      return
    }
    const url = editingGoal.value ? `/goals/${editingGoal.value.id}` : '/goals'
    const res: { success: boolean; error?: string } = editingGoal.value
      ? await api.put(url, goalForm.value)
      : await api.post(url, goalForm.value)
    if (res.success) {
      ElMessage.success(editingGoal.value ? '更新成功' : '创建成功')
      goalDialog.value = false
      goalForm.value = { source: 'CUSTOM' }
      editingGoal.value = null
      fetchGoals()
    } else {
      ElMessage.error(res.error || (editingGoal.value ? '更新失败' : '创建失败'))
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}
async function handleDeleteGoal(id: number) {
  try {
    const res: { success: boolean; error?: string } = await api.delete(`/goals/${id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchGoals()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
}
async function updateStatus(id: number, status: string) {
  if (updatingIds.value.has(id)) return
  updatingIds.value.add(id)
  try {
    const res: { success: boolean; error?: string } = await api.patch(`/cycles/${id}/status`, { status })
    if (res.success) {
      ElMessage.success('状态更新成功')
      fetchCycles()
    } else {
      ElMessage.error(res.error || '状态更新失败')
    }
  } catch (e: any) { ElMessage.error(e?.message || '操作失败') }
  finally { updatingIds.value.delete(id) }
}
</script>
