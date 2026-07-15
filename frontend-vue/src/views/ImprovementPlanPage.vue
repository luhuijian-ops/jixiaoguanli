<template>
  <div>
    <h2 style="margin-bottom:16px">PIP 改进计划</h2>
    <el-button v-if="canManage" type="primary" @click="openCreateDialog" style="margin-bottom:16px">新增改进计划</el-button>

    <el-table :data="plans" stripe v-loading="loading">
      <el-table-column label="员工" width="120"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
      <el-table-column label="考核周期" width="160"><template #default="{row}">{{ row.cycle?.name }}</template></el-table-column>
      <el-table-column label="计划周期" width="220">
        <template #default="{row}">
          {{ row.startDate?.slice(0,10) }} ~ {{ row.endDate?.slice(0,10) }}
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{row}">
          <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="进度" width="120">
        <template #default="{row}">
          <el-progress :percentage="progress(row.milestones)" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{row}">
          <el-button link @click="openDetail(row)">查看</el-button>
          <el-button v-if="canManage" link @click="openEditDialog(row)">编辑</el-button>
          <el-button v-if="canManage" link type="primary" @click="openMilestoneDialog(row)">里程碑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="计划详情" v-model="detailVisible" width="700">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="改进目标">{{ current.goalDescription }}</el-descriptions-item>
      </el-descriptions>
      <h4 style="margin-top:16px">里程碑</h4>
      <el-table :data="current.milestones" stripe size="small">
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="dueDate" label="截止日期" width="120"><template #default="{row}">{{ row.dueDate?.slice(0,10) }}</template></el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{row}">
            <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="comment" label="备注" show-overflow-tooltip />
      </el-table>
    </el-dialog>

    <el-dialog :title="isEdit ? '编辑改进计划' : '新增改进计划'" v-model="dialogVisible" width="600">
      <el-form :model="form">
        <el-form-item label="结果ID"><el-input-number v-model="form.resultId" style="width:100%" /></el-form-item>
        <el-form-item label="开始日期"><el-date-picker v-model="form.startDate" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="结束日期"><el-date-picker v-model="form.endDate" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="改进目标"><el-input v-model="form.goalDescription" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog title="里程碑管理" v-model="milestoneVisible" width="700">
      <el-button v-if="canManage" type="primary" @click="openAddMilestone" style="margin-bottom:12px">添加里程碑</el-button>
      <el-table :data="current.milestones" stripe size="small">
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="dueDate" label="截止日期" width="120"><template #default="{row}">{{ row.dueDate?.slice(0,10) }}</template></el-table-column>
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{row}">
            <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{row}">
            <el-button v-if="canManage" link @click="openEditMilestone(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog :title="milestoneEditId ? '编辑里程碑' : '添加里程碑'" v-model="milestoneFormVisible" width="500">
      <el-form :model="milestoneForm">
        <el-form-item label="标题"><el-input v-model="milestoneForm.title" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="milestoneForm.description" type="textarea" /></el-form-item>
        <el-form-item label="截止日期"><el-date-picker v-model="milestoneForm.dueDate" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="milestoneForm.status" style="width:100%">
            <el-option label="待完成" value="PENDING" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="有风险" value="AT_RISK" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="milestoneForm.comment" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="milestoneFormVisible = false">取消</el-button>
        <el-button type="primary" @click="submitMilestone">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const plans = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const detailVisible = ref(false)
const milestoneVisible = ref(false)
const milestoneFormVisible = ref(false)
const isEdit = ref(false)
const current = ref<any>({})
const form = ref<any>({})
const milestoneForm = ref<any>({})
const milestoneEditId = ref<number | null>(null)

const canManage = computed(() => ['ADMIN', 'HR', 'MANAGER'].includes(auth.user?.role || ''))

function statusType(status: string) {
  switch (status) {
    case 'COMPLETED': return 'success'
    case 'IN_PROGRESS': return 'primary'
    case 'AT_RISK': return 'warning'
    default: return 'info'
  }
}

function progress(milestones: any[]) {
  if (!milestones || milestones.length === 0) return 0
  const completed = milestones.filter((m: any) => m.status === 'COMPLETED').length
  return Math.round((completed / milestones.length) * 100)
}

async function fetchData() {
  loading.value = true
  try {
    const res: any = await api.get('/improvement-plans')
    if (res.success) {
      plans.value = res.data
    } else {
      ElMessage.error(res.error || '加载失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    loading.value = false
  }
}

onMounted(fetchData)

function openCreateDialog() {
  isEdit.value = false
  form.value = {}
  dialogVisible.value = true
}

function openEditDialog(row: any) {
  isEdit.value = true
  current.value = row
  form.value = { ...row }
  dialogVisible.value = true
}

function openDetail(row: any) {
  current.value = row
  detailVisible.value = true
}

function openMilestoneDialog(row: any) {
  current.value = row
  milestoneVisible.value = true
}

function openAddMilestone() {
  milestoneEditId.value = null
  milestoneForm.value = {}
  milestoneFormVisible.value = true
}

function openEditMilestone(row: any) {
  milestoneEditId.value = row.id
  milestoneForm.value = { ...row }
  milestoneFormVisible.value = true
}

async function submit() {
  try {
    let res: any
    if (isEdit.value) {
      res = await api.put(`/improvement-plans/${current.value.id}`, form.value)
    } else {
      res = await api.post('/improvement-plans', form.value)
    }
    if (res.success) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchData()
    } else {
      ElMessage.error(res.error || '保存失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function submitMilestone() {
  try {
    let res: any
    if (milestoneEditId.value) {
      res = await api.put(`/improvement-plans/milestones/${milestoneEditId.value}`, milestoneForm.value)
    } else {
      res = await api.post(`/improvement-plans/${current.value.id}/milestones`, milestoneForm.value)
    }
    if (res.success) {
      ElMessage.success('保存成功')
      milestoneFormVisible.value = false
      // 刷新当前计划的里程碑
      const detailRes: any = await api.get(`/improvement-plans/${current.value.id}`)
      if (detailRes.success) {
        current.value = detailRes.data
        const idx = plans.value.findIndex(p => p.id === current.value.id)
        if (idx >= 0) plans.value[idx] = detailRes.data
      } else {
        ElMessage.error(detailRes.error || '刷新详情失败')
      }
    } else {
      ElMessage.error(res.error || '保存失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
