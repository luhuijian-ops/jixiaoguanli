<template>
  <el-card>
    <template #header>
      <div class="header">
        <span>绩效校准会议（Calibration Meeting）</span>
        <el-button v-if="isAdminOrHr" type="primary" @click="openCreate">新建会议</el-button>
      </div>
    </template>

    <el-table :data="meetings" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="title" label="会议主题" />
      <el-table-column prop="cycleId" label="考核周期" width="100" />
      <el-table-column prop="departmentId" label="部门" width="100" />
      <el-table-column prop="scheduledAt" label="计划时间" width="180" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="hostUserId" label="主持人ID" width="100" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openRecords(row)">校准记录</el-button>
          <el-button v-if="isAdminOrHr" size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createVisible" title="新建校准会议" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="会议主题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="考核周期"><el-input-number v-model="form.cycleId" :min="1" /></el-form-item>
        <el-form-item label="部门（可选）"><el-input-number v-model="form.departmentId" :min="0" /></el-form-item>
        <el-form-item label="计划时间"><el-input v-model="form.scheduledAt" placeholder="2026-06-30T14:00:00" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.notes" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCreate">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="recordsVisible" :title="`校准记录 - 会议 #${currentMeeting?.id}`" width="900px">
      <el-table :data="records" v-loading="recordsLoading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="employeeId" label="员工ID" width="100" />
        <el-table-column prop="originalGrade" label="原等级" width="80" />
        <el-table-column prop="calibratedGrade" label="校准等级" width="100" />
        <el-table-column prop="originalScore" label="原分数" width="80" />
        <el-table-column prop="calibratedScore" label="校准分数" width="100" />
        <el-table-column prop="reason" label="校准原因" />
      </el-table>
      <template #footer>
        <el-button @click="recordsVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const isAdminOrHr = computed(() => auth.user?.role === 'ADMIN' || auth.user?.role === 'HR')
const meetings = ref<any[]>([])
const loading = ref(false)
const createVisible = ref(false)
const recordsVisible = ref(false)
const currentMeeting = ref<any>(null)
const records = ref<any[]>([])
const recordsLoading = ref(false)
const form = ref({ title: '', cycleId: 1, departmentId: null as number | null, scheduledAt: '', notes: '' })

async function fetchList() {
  loading.value = true
  try {
    const res: any = await api.get('/calibration-meetings')
    if (res.success) {
      meetings.value = res.data || []
    } else {
      ElMessage.error(res.error || '加载会议列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally { loading.value = false }
}

function openCreate() {
  form.value = { title: '', cycleId: 1, departmentId: null, scheduledAt: '', notes: '' }
  createVisible.value = true
}

async function submitCreate() {
  try {
    const res: any = await api.post('/calibration-meetings', form.value)
    if (res.success) {
      ElMessage.success('会议已创建')
      createVisible.value = false
      form.value = { title: '', cycleId: 1, departmentId: null, scheduledAt: '', notes: '' }
      fetchList()
    } else {
      ElMessage.error(res.error || '创建失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function remove(_row: any) {
  ElMessage.info('删除会议暂未启用端点')
}

async function openRecords(row: any) {
  currentMeeting.value = row
  recordsVisible.value = true
  recordsLoading.value = true
  try {
    const res: any = await api.get(`/calibration-meetings/${row.id}/records`)
    if (res.success) {
      records.value = res.data || []
    } else {
      ElMessage.error(res.error || '加载校准记录失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally { recordsLoading.value = false }
}

function statusLabel(s: string) {
  return ({ PLANNED: '计划中', IN_PROGRESS: '进行中', COMPLETED: '已完成', CANCELLED: '已取消' } as any)[s] || s
}
function statusTagType(s: string) {
  return ({ PLANNED: 'info', IN_PROGRESS: 'warning', COMPLETED: 'success', CANCELLED: 'danger' } as any)[s] || ''
}

onMounted(fetchList)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; }
</style>