<template>
  <div>
    <h2 style="margin-bottom:16px">绩效评价</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="我的待评" name="myPending">
        <div style="margin-bottom:12px;color:#666;font-size:13px">系统按评价矩阵列出要求你评的员工；点击「去评价」可直接提交评价。</div>
        <el-table :data="myPendingList" v-loading="myPendingLoading" stripe>
          <el-table-column label="被评价人" width="120"><template #default="{row}">{{ row.evaluateeName }}</template></el-table-column>
          <el-table-column label="部门" width="120"><template #default="{row}">{{ row.departmentName }}</template></el-table-column>
          <el-table-column label="评价类型" width="100">
            <template #default="{row}"><el-tag :type="row.done ? 'success' : 'warning'">{{ typeLabel(row.type) }}</el-tag></template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{row}"><el-tag :type="row.done ? 'success' : 'danger'">{{ row.done ? '已评' : '未评' }}</el-tag></template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="{row}">
              <el-button link :type="row.done ? 'info' : 'primary'" :disabled="row.done" @click="quickEvaluate(row)">去评价</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!myPendingLoading && myPendingList.length === 0" description="当前无待评任务" />
      </el-tab-pane>
      <el-tab-pane label="评价记录" name="evaluations">
        <div style="margin-bottom:16px">
          <el-button type="primary" @click="dialog = true">提交评价</el-button>
          <el-button @click="exportEvaluations">导出评价明细</el-button>
        </div>
        <el-table :data="evaluations" stripe>
          <el-table-column label="被评价人" width="100"><template #default="{row}">{{ row.evaluatee?.user?.name }}</template></el-table-column>
          <el-table-column label="评价人" width="100"><template #default="{row}">{{ row.evaluator?.name }}</template></el-table-column>
          <el-table-column prop="type" label="类型" width="100" />
          <el-table-column prop="score" label="评分" width="80" />
          <el-table-column prop="comment" label="评语" show-overflow-tooltip />
          <el-table-column label="已评" width="80">
            <template #default="{row}">
              <el-tag :type="isEvaluated(row) ? 'success' : 'danger'">{{ isEvaluated(row) ? '已评' : '未评' }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="考核结果" name="results">
        <el-table :data="results" stripe>
          <el-table-column label="员工" width="100"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
          <el-table-column label="部门" width="120"><template #default="{row}">{{ row.employee?.department?.name || '-' }}</template></el-table-column>
          <el-table-column prop="totalScore" label="总分" width="80" />
          <el-table-column prop="grade" label="等级" width="80"><template #default="{row}"><el-tag>{{ row.grade }}</el-tag></template></el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog title="提交绩效评价" v-model="dialog" width="600">
      <el-form :model="form">
        <el-form-item label="考核周期"><el-select v-model="form.cycleId"><el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="被评价人">
          <el-input v-model="form.evaluateeName" readonly placeholder="点击右侧按钮选择" style="flex:1">
            <template #append><el-button @click="openEmployeePicker">选择</el-button></template>
          </el-input>
        </el-form-item>
        <el-form-item label="评价类型">
          <el-select v-model="form.type"><el-option label="自评" value="SELF" /><el-option label="上级评" value="SUPERIOR" /><el-option label="同事评" value="PEER" /><el-option label="下级评" value="SUBORDINATE" /></el-select>
        </el-form-item>
        <el-form-item label="评分"><el-input-number v-model="form.score" :min="0" :max="100" style="width:100%" /></el-form-item>
        <el-form-item label="评语"><el-input v-model="form.comment" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialog = false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></template>
    </el-dialog>

    <!-- 选人弹窗：2026-07-17 改造，把"被评价人ID"改为人名+工号选择 -->
    <el-dialog title="选择被评价人" v-model="pickerVisible" width="800" append-to-body>
      <div style="display:flex;gap:8px;margin-bottom:12px">
        <el-input v-model="pickerKeyword" placeholder="按工号 / 姓名搜索" clearable style="width:240px" @keyup.enter="searchEmployees" />
        <el-select v-model="pickerDeptId" placeholder="按部门筛选" clearable style="width:200px">
          <el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" />
        </el-select>
        <el-button type="primary" @click="searchEmployees">搜索</el-button>
      </div>
      <el-table :data="pickerEmployees" v-loading="pickerLoading" stripe highlight-current-row @row-dblclick="confirmEmployee">
        <el-table-column prop="employeeNo" label="工号" width="100" />
        <el-table-column label="姓名" width="100"><template #default="{row}">{{ row.user?.name || '-' }}</template></el-table-column>
        <el-table-column label="部门" width="140"><template #default="{row}">{{ row.department?.name || '-' }}</template></el-table-column>
        <el-table-column prop="position" label="职位" width="140" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{row}"><el-button link type="primary" @click="confirmEmployee(row)">选择</el-button></template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="pickerPage" :page-size="pickerPageSize" :total="pickerTotal"
        @current-change="searchEmployees" layout="prev,pager,next" style="margin-top:12px" />
      <template #footer>
        <el-button @click="pickerVisible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api, { downloadBlob } from '../api/request'
import { useAuthStore } from '../stores/auth'

const activeTab = ref('evaluations')
const evaluations = ref<any[]>([])
const results = ref<any[]>([])
const cycles = ref<any[]>([])
const dialog = ref(false)
const form = ref<any>({})

// 「我的待评」tab 数据：按 (evaluateeId, type) 列出当前用户应当评价的员工
const myPendingList = ref<any[]>([])
const myPendingLoading = ref(false)
const auth = useAuthStore()
const employees = ref<any[]>([])

function typeLabel(t: string) {
  return { SELF: '自评', SUPERIOR: '上级评', PEER: '同事评', SUBORDINATE: '下级评' }[t] || t
}

// 评价记录列表的「已评/未评」标记：相对当前列表
function isEvaluated(row: any) {
  if (!row?.evaluateeId || !row?.cycleId || !row?.type || !row?.evaluatorId) return false
  return evaluations.value.some(e =>
    e.cycleId === row.cycleId &&
    e.evaluateeId === row.evaluateeId &&
    e.type === row.type &&
    e.evaluatorId === row.evaluatorId
  )
}

// 选人弹窗状态（2026-07-17 新增）
const pickerVisible = ref(false)
const pickerEmployees = ref<any[]>([])
const pickerKeyword = ref('')
const pickerDeptId = ref<number | undefined>(undefined)
const pickerPage = ref(1)
const pickerPageSize = ref(10)
const pickerTotal = ref(0)
const pickerLoading = ref(false)
const departments = ref<any[]>([])

async function fetchEvaluations() {
  try {
    const res: any = await api.get('/evaluations')
    if (res.success) {
      evaluations.value = res.data
    } else {
      ElMessage.error(res.error || '加载评价记录失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
async function fetchResults() {
  try {
    const res: any = await api.get('/results')
    if (res.success) {
      results.value = res.data
    } else {
      ElMessage.error(res.error || '加载考核结果失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
async function fetchCycles() {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) {
      cycles.value = res.data
    } else {
      ElMessage.error(res.error || '加载考核周期失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
async function fetchEmployees() {
  try {
    const res: any = await api.get('/employees', { params: { page: 1, pageSize: 1000 } })
    if (res.success) employees.value = res.data.list
  } catch (e: any) { /* interceptor 已提示 */ }
}

watch(activeTab, (v) => { if (v === 'myPending') fetchMyPending() })

onMounted(() => { fetchEvaluations(); fetchResults(); fetchCycles(); fetchDepartments(); fetchEmployees() })

// 切换到「我的待评」时拉取：先按当前用户过滤 Evaluation 列表，再对照默认 SELF+SUPERIOR 计算已/未评
async function fetchMyPending() {
  if (!auth.user?.id) {
    myPendingList.value = []
    return
  }
  myPendingLoading.value = true
  try {
    const res: any = await api.get('/evaluations', { params: { evaluatorId: auth.user.id } })
    const done = res.success ? res.data : []
    const doneKeys = new Set(done.map((e: any) => `${e.evaluateeId}|${e.cycleId}|${e.type}`))
    const candidates: any[] = []
    // 简化策略：从已 fetch 的 employees 中选；如空则提示
    if (employees.value.length > 0) {
      for (const emp of employees.value) {
        for (const t of ['SELF', 'SUPERIOR'] as const) {
          const key = `${emp.id}|${form.value.cycleId || ''}|${t}`
          if (!doneKeys.has(key)) {
            candidates.push({ evaluateeId: emp.id, evaluateeName: emp.user?.name || '-', departmentName: emp.department?.name || '-', type: t, cycleId: form.value.cycleId, done: false })
          } else {
            candidates.push({ evaluateeId: emp.id, evaluateeName: emp.user?.name || '-', departmentName: emp.department?.name || '-', type: t, cycleId: form.value.cycleId, done: true })
          }
        }
      }
    }
    myPendingList.value = candidates
  } catch (e: any) {
    // api interceptor 已提示
  } finally {
    myPendingLoading.value = false
  }
}

// 一键跳到评价弹窗并预填被评价人
function quickEvaluate(row: any) {
  form.value = { ...form.value, cycleId: row.cycleId, evaluateeId: row.evaluateeId, evaluateeName: row.evaluateeName, type: row.type }
  dialog.value = true
}

async function fetchDepartments() {
  try {
    const res: any = await api.get('/departments')
    if (res.success) departments.value = res.data
    else ElMessage.error(res.error || '加载部门失败')
  } catch (e: any) { /* api interceptor 已提示 */ }
}

// 打开选人弹窗：第一次打开时拉第一页，之后翻页/搜索用 searchEmployees
async function openEmployeePicker() {
  pickerVisible.value = true
  pickerKeyword.value = ''
  pickerDeptId.value = undefined
  pickerPage.value = 1
  await searchEmployees()
}

async function searchEmployees() {
  pickerLoading.value = true
  try {
    const params: any = { page: pickerPage.value, pageSize: pickerPageSize.value }
    if (pickerKeyword.value?.trim()) params.keyword = pickerKeyword.value.trim()
    if (pickerDeptId.value) params.departmentId = pickerDeptId.value
    const res: any = await api.get('/employees', { params })
    if (res.success) {
      pickerEmployees.value = res.data.list
      pickerTotal.value = res.data.total
    } else {
      ElMessage.error(res.error || '搜索员工失败')
    }
  } catch (e: any) { /* api interceptor 已提示 */ }
  finally { pickerLoading.value = false }
}

// 选中员工：把 employees.id 写回 form.evaluateeId（后端契约不变）
function confirmEmployee(row: any) {
  if (!row || row.id == null) return
  form.value.evaluateeId = row.id
  form.value.evaluateeName = `${row.user?.name || '-'} (${row.employeeNo})`
  pickerVisible.value = false
}

async function submit() {
  try {
    const res: any = await api.post('/evaluations', form.value)
    if (res.success) {
      ElMessage.success('评价提交成功'); dialog.value = false; form.value = {}; fetchEvaluations(); fetchResults()
      if (activeTab.value === 'myPending') fetchMyPending()
    } else {
      ElMessage.error(res.error || '提交失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

function exportEvaluations() {
  downloadBlob('/export/evaluations', { cycleId: cycles.value[0]?.id }, 'evaluations.xlsx')
}
</script>
