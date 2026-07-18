<template>
  <div>
    <h2 style="margin-bottom:16px">工作汇报（日报 / 周报）</h2>

    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="员工" v-if="canSelectEmployee">
        <el-select v-model="filter.employeeId" placeholder="选择员工" style="width:220px" @change="fetchList" filterable>
          <el-option v-for="e in employees" :key="e.id" :label="e.user?.name + ' - ' + e.employeeNo" :value="e.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="filter.type" placeholder="全部" style="width:120px" @change="fetchList" clearable>
          <el-option label="日报" value="DAILY" />
          <el-option label="周报" value="WEEKLY" />
        </el-select>
      </el-form-item>
      <el-form-item label="日期范围">
        <el-date-picker v-model="filter.dateRange" type="daterange" range-separator="至"
          start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD" @change="fetchList" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="openCreate">+ 新建汇报</el-button>
        <el-button @click="fetchList">刷新</el-button>
      </el-form-item>
    </el-form>

    <el-card>
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="reportDate" label="日期" width="110" />
        <el-table-column label="类型" width="80">
          <template #default="{row}">
            <el-tag :type="row.type === 'DAILY' ? '' : 'success'" size="small">
              {{ row.type === 'DAILY' ? '日报' : '周报' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="goalId" label="关联目标" width="100">
          <template #default="{row}">{{ row.goalId ? '目标#' + row.goalId : '—' }}</template>
        </el-table-column>
        <el-table-column prop="content" label="工作内容" show-overflow-tooltip min-width="200" />
        <el-table-column prop="hours" label="工时" width="80" />
        <el-table-column prop="completion" label="完成度" width="100">
          <template #default="{row}">
            <el-progress v-if="row.completion != null" :percentage="row.completion" :stroke-width="10" />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{row}">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{row}">
            <el-button size="small" @click="openView(row)">查看</el-button>
            <el-button size="small" v-if="canEdit(row)" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="primary" v-if="row.status === 'DRAFT' || row.status === 'REJECTED'" @click="submitReport(row)">提交</el-button>
            <el-button size="small" type="danger" v-if="canDelete(row)" @click="deleteReport(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新建/编辑 弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑工作汇报' : '新建工作汇报'" width="640px" :close-on-click-modal="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio value="DAILY">日报</el-radio>
            <el-radio value="WEEKLY">周报</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="汇报日期" prop="reportDate">
          <el-date-picker v-model="form.reportDate" type="date" value-format="YYYY-MM-DD" style="width:100%" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="关联目标">
          <el-input v-model.number="form.goalId" placeholder="可选，填写目标 ID" />
        </el-form-item>
        <el-form-item label="本期工作" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="4" maxlength="2000" show-word-limit placeholder="完成的工作内容、交付物等" />
        </el-form-item>
        <el-form-item label="下期计划">
          <el-input v-model="form.nextPlan" type="textarea" :rows="3" maxlength="2000" show-word-limit placeholder="明日/下周计划" />
        </el-form-item>
        <el-form-item label="问题/风险">
          <el-input v-model="form.problems" type="textarea" :rows="2" maxlength="1000" show-word-limit placeholder="遇到的问题、需要的支持等" />
        </el-form-item>
        <el-form-item label="工时(小时)">
          <el-input-number v-model="form.hours" :min="0" :max="24" :step="0.5" />
        </el-form-item>
        <el-form-item label="完成度(%)">
          <el-slider v-model="form.completion" :min="0" :max="100" show-stops />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveDraft">保存草稿</el-button>
        <el-button type="success" :loading="saving" @click="saveAndSubmit">保存并提交</el-button>
      </template>
    </el-dialog>

    <!-- 查看弹窗 -->
    <el-dialog v-model="viewVisible" title="工作汇报详情" width="640px">
      <el-descriptions :column="2" border v-if="current">
        <el-descriptions-item label="日期">{{ current.reportDate }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <el-tag :type="current.type === 'DAILY' ? '' : 'success'" size="small">
            {{ current.type === 'DAILY' ? '日报' : '周报' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(current.status)" size="small">{{ statusLabel(current.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="工时">{{ current.hours ?? '—' }} 小时</el-descriptions-item>
        <el-descriptions-item label="完成度">{{ current.completion }}%</el-descriptions-item>
        <el-descriptions-item label="关联目标">{{ current.goalId ? '目标#' + current.goalId : '—' }}</el-descriptions-item>
        <el-descriptions-item label="本期工作" :span="2">
          <div style="white-space:pre-wrap">{{ current.content || '—' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="下期计划" :span="2">
          <div style="white-space:pre-wrap">{{ current.nextPlan || '—' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="问题/风险" :span="2">
          <div style="white-space:pre-wrap">{{ current.problems || '—' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="审阅意见" :span="2">
          {{ current.reviewComment || '—' }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const list = ref<any[]>([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const viewVisible = ref(false)
const current = ref<any>(null)
const employees = ref<any[]>([])

const filter = reactive<any>({
  employeeId: undefined,
  type: undefined,
  dateRange: undefined,
})

const form = reactive<any>({
  id: undefined,
  type: 'DAILY',
  reportDate: new Date().toISOString().slice(0, 10),
  goalId: undefined,
  content: '',
  nextPlan: '',
  problems: '',
  hours: undefined,
  completion: 0,
})

const formRef = ref()

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  reportDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  content: [{ required: true, message: '请填写工作内容', trigger: 'blur' }],
}

const canSelectEmployee = computed(() => ['ADMIN', 'HR', 'MANAGER'].includes(auth.user?.role || ''))

function statusLabel(s: string) {
  return { DRAFT: '草稿', SUBMITTED: '已提交', CONFIRMED: '已确认', REJECTED: '已退回' }[s] || s
}
function statusType(s: string) {
  return { DRAFT: 'info', SUBMITTED: 'warning', CONFIRMED: 'success', REJECTED: 'danger' }[s] || ''
}
function canEdit(row: any) {
  if (auth.user?.role === 'EMPLOYEE') return row.status === 'DRAFT' || row.status === 'REJECTED'
  return ['DRAFT', 'REJECTED'].includes(row.status)
}
function canDelete(row: any) {
  if (auth.user?.role === 'EMPLOYEE') return row.status === 'DRAFT'
  return row.status === 'DRAFT'
}

async function fetchEmployees() {
  if (!canSelectEmployee.value) return
  try {
    const res: any = await api.get('/employees')
    if (res.success) {
      employees.value = res.data || []
    } else {
      ElMessage.error(res.error || '获取员工列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function fetchList() {
  loading.value = true
  try {
    const params: any = {}
    if (filter.employeeId) params.employeeId = filter.employeeId
    if (filter.type) params.type = filter.type
    if (filter.dateRange && filter.dateRange.length === 2) {
      params.start = filter.dateRange[0]
      params.end = filter.dateRange[1]
    }
    const res: any = await api.get('/work-reports', { params })
    if (res.success) {
      list.value = res.data || []
    } else {
      ElMessage.error(res.error || '获取汇报列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    id: undefined,
    type: 'DAILY',
    reportDate: new Date().toISOString().slice(0, 10),
    goalId: undefined,
    content: '',
    nextPlan: '',
    problems: '',
    hours: undefined,
    completion: 0,
  })
}

function openCreate() {
  resetForm()
  if (filter.employeeId) form.employeeId = filter.employeeId
  dialogVisible.value = true
}

function openEdit(row: any) {
  Object.assign(form, {
    id: row.id,
    type: row.type,
    reportDate: row.reportDate,
    goalId: row.goalId,
    content: row.content,
    nextPlan: row.nextPlan,
    problems: row.problems,
    hours: row.hours,
    completion: row.completion || 0,
  })
  dialogVisible.value = true
}

function openView(row: any) {
  current.value = row
  viewVisible.value = true
}

async function save(asSubmit: boolean) {
  if (!formRef.value) return
  await formRef.value.validate()
  saving.value = true
  try {
    const payload: any = { ...form }
    if (!payload.employeeId) {
      if (filter.employeeId) payload.employeeId = filter.employeeId
      else if (auth.user?.id) payload.employeeId = auth.user.id
    }
    const res: any = await api.post('/work-reports', payload)
    if (!res.success) {
      ElMessage.error(res.error || '保存失败')
      return
    }
    const id = res.data?.id || form.id
    if (asSubmit && id) {
      const submitRes: any = await api.post(`/work-reports/${id}/submit`)
      if (!submitRes.success) {
        ElMessage.error(submitRes.error || '提交失败')
        return
      }
    }
    ElMessage.success(asSubmit ? '已保存并提交' : '已保存为草稿')
    dialogVisible.value = false
    resetForm()
    fetchList()
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    saving.value = false
  }
}
function saveDraft() { save(false) }
function saveAndSubmit() { save(true) }

async function submitReport(row: any) {
  try {
    const res: any = await api.post(`/work-reports/${row.id}/submit`)
    if (res.success) {
      ElMessage.success('已提交')
      fetchList()
    } else {
      ElMessage.error(res.error || '提交失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function deleteReport(row: any) {
  await ElMessageBox.confirm('确认删除该汇报？此操作不可恢复。', '提示', { type: 'warning' })
  try {
    const res: any = await api.delete(`/work-reports/${row.id}`)
    if (res.success) {
      ElMessage.success('已删除')
      fetchList()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(async () => {
  await fetchEmployees()
  await fetchList()
})
</script>
