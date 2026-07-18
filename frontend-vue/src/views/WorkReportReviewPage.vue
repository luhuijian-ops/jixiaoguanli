<template>
  <div>
    <h2 style="margin-bottom:16px">工作汇报审阅</h2>

    <el-alert type="info" :closable="false" style="margin-bottom:16px">
      审阅对象：已提交（SUBMITTED）状态的工作汇报。
      <span v-if="auth.user?.role !== 'MANAGER'">管理员/HR 可见全部，主管仅可见本部门员工。</span>
    </el-alert>

    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="员工">
        <el-select v-model="filter.employeeId" placeholder="全部" style="width:220px" clearable filterable>
          <el-option v-for="e in employees" :key="e.id" :label="e.user?.name + ' - ' + e.employeeNo" :value="e.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="类型">
        <el-select v-model="filter.type" placeholder="全部" style="width:120px" clearable>
          <el-option label="日报" value="DAILY" />
          <el-option label="周报" value="WEEKLY" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="fetchList">查询</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="16" v-if="stats">
      <el-col :span="6"><el-card><div style="font-size:12px;color:#909399">总汇报数</div><div style="font-size:24px;font-weight:600">{{ stats.totalReports }}</div></el-card></el-col>
      <el-col :span="6"><el-card><div style="font-size:12px;color:#909399">已提交</div><div style="font-size:24px;font-weight:600;color:#e6a23c">{{ stats.submittedReports }}</div></el-card></el-col>
      <el-col :span="6"><el-card><div style="font-size:12px;color:#909399">已确认</div><div style="font-size:24px;font-weight:600;color:#67c23a">{{ stats.confirmedReports }}</div></el-card></el-col>
      <el-col :span="6"><el-card><div style="font-size:12px;color:#909399">总工时</div><div style="font-size:24px;font-weight:600">{{ stats.totalHours }}h</div></el-card></el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="reportDate" label="日期" width="110" />
        <el-table-column label="类型" width="80">
          <template #default="{row}">
            <el-tag size="small" :type="row.type === 'DAILY' ? '' : 'success'">
              {{ row.type === 'DAILY' ? '日报' : '周报' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="工作内容" show-overflow-tooltip min-width="220" />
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
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{row}">
            <el-button size="small" @click="viewDetail(row)">查看</el-button>
            <el-button size="small" type="primary" v-if="row.status === 'SUBMITTED'" @click="openReview(row)">审阅</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="reviewVisible" title="审阅工作汇报" width="600px">
      <el-descriptions :column="2" border v-if="current">
        <el-descriptions-item label="日期">{{ current.reportDate }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ current.type === 'DAILY' ? '日报' : '周报' }}</el-descriptions-item>
        <el-descriptions-item label="工时">{{ current.hours ?? '—' }}h</el-descriptions-item>
        <el-descriptions-item label="完成度">{{ current.completion }}%</el-descriptions-item>
        <el-descriptions-item label="本期工作" :span="2">
          <div style="white-space:pre-wrap">{{ current.content }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="下期计划" :span="2">
          <div style="white-space:pre-wrap">{{ current.nextPlan || '—' }}</div>
        </el-descriptions-item>
        <el-descriptions-item label="问题/风险" :span="2">
          <div style="white-space:pre-wrap">{{ current.problems || '—' }}</div>
        </el-descriptions-item>
      </el-descriptions>
      <el-form label-width="80px" style="margin-top:16px">
        <el-form-item label="审阅意见">
          <el-input v-model="comment" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="可填写意见，将随审阅结果一起记录" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="danger" :loading="acting" @click="doReview('REJECTED')">退回</el-button>
        <el-button type="success" :loading="acting" @click="doReview('CONFIRMED')">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const list = ref<any[]>([])
const loading = ref(false)
const acting = ref(false)
const reviewVisible = ref(false)
const current = ref<any>(null)
const comment = ref('')
const employees = ref<any[]>([])
const stats = ref<any>(null)

const filter = reactive<any>({ employeeId: undefined, type: undefined })

function statusLabel(s: string) {
  return { DRAFT: '草稿', SUBMITTED: '已提交', CONFIRMED: '已确认', REJECTED: '已退回' }[s] || s
}
function statusType(s: string) {
  return { DRAFT: 'info', SUBMITTED: 'warning', CONFIRMED: 'success', REJECTED: 'danger' }[s] || ''
}

async function fetchEmployees() {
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
    const params: any = { status: 'SUBMITTED' }
    if (filter.employeeId) params.employeeId = filter.employeeId
    if (filter.type) params.type = filter.type
    const res: any = await api.get('/work-reports', { params })
    if (res.success) {
      list.value = res.data || []
      await fetchStats()
    } else {
      ElMessage.error(res.error || '获取汇报列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    loading.value = false
  }
}

async function fetchStats() {
  try {
    const params: any = {}
    if (filter.employeeId) params.employeeId = filter.employeeId
    const res: any = await api.get('/work-reports/stats', { params })
    if (res.success) {
      stats.value = res.data
    } else {
      ElMessage.error(res.error || '获取统计数据失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

function viewDetail(row: any) {
  current.value = row
  reviewVisible.value = true
  comment.value = row.reviewComment || ''
}
function openReview(row: any) {
  viewDetail(row)
}

async function doReview(action: string) {
  if (!current.value) return
  acting.value = true
  try {
    const res: any = await api.post(`/work-reports/${current.value.id}/review`, { action, comment: comment.value })
    if (res.success) {
      ElMessage.success(action === 'CONFIRMED' ? '已确认' : '已退回')
      reviewVisible.value = false
      fetchList()
    } else {
      ElMessage.error(res.error || '审阅失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    acting.value = false
  }
}

onMounted(async () => {
  await fetchEmployees()
  await fetchList()
})
</script>
