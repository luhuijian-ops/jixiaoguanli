<template>
  <div>
    <h2 style="margin-bottom:16px">评价进度监控</h2>
    <div style="margin-bottom:16px">
      <el-select v-model="selectedCycle" placeholder="选择考核周期" style="width:220px;margin-right:8px">
        <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-select v-model="selectedDept" placeholder="选择部门" clearable style="width:180px;margin-right:8px">
        <el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" />
      </el-select>
      <el-button type="primary" @click="fetchProgress">查询</el-button>
    </div>
    <el-table :data="progressList" stripe v-loading="loading">
      <el-table-column label="员工" width="120"><template #default="{row}">{{ row.employeeName }}</template></el-table-column>
      <el-table-column label="部门" width="120"><template #default="{row}">{{ row.departmentName }}</template></el-table-column>
      <el-table-column label="自评" width="80"><template #default="{row}"><el-tag :type="row.completedByType.SELF ? 'success' : 'danger'">{{ row.completedByType.SELF ? '完成' : '未完成' }}</el-tag></template></el-table-column>
      <el-table-column label="上级" width="80"><template #default="{row}"><el-tag :type="row.completedByType.SUPERIOR ? 'success' : 'danger'">{{ row.completedByType.SUPERIOR ? '完成' : '未完成' }}</el-tag></template></el-table-column>
      <el-table-column label="同事" width="80"><template #default="{row}"><el-tag :type="row.completedByType.PEER ? 'success' : 'danger'">{{ row.completedByType.PEER ? '完成' : '未完成' }}</el-tag></template></el-table-column>
      <el-table-column label="下级" width="80"><template #default="{row}"><el-tag :type="row.completedByType.SUBORDINATE ? 'success' : 'danger'">{{ row.completedByType.SUBORDINATE ? '完成' : '未完成' }}</el-tag></template></el-table-column>
      <el-table-column label="完成率" width="120"><template #default="{row}"><el-progress :percentage="row.completionRate" /></template></el-table-column>
      <el-table-column label="操作" width="280">
        <template #default="{row}">
          <el-button v-for="type in ['SELF','SUPERIOR','PEER','SUBORDINATE']" :key="type" link type="primary" size="small" @click="remind(row, type)">催{{ typeLabel(type) }}</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const cycles = ref<any[]>([])
const departments = ref<any[]>([])
const selectedCycle = ref<number | undefined>()
const selectedDept = ref<number | undefined>()
const progressList = ref<any[]>([])
const loading = ref(false)

onMounted(async () => {
  const c: any = await api.get('/cycles')
  cycles.value = c.data
  const d: any = await api.get('/departments')
  departments.value = d.data
})

function typeLabel(type: string) {
  const map: Record<string, string> = { SELF: '自', SUPERIOR: '上', PEER: '同', SUBORDINATE: '下' }
  return map[type] || type
}

async function fetchProgress() {
  if (!selectedCycle.value) {
    ElMessage.warning('请选择考核周期')
    return
  }
  loading.value = true
  const params: any = { cycleId: selectedCycle.value }
  if (selectedDept.value) params.departmentId = selectedDept.value
  const res: any = await api.get('/evaluations/progress', { params })
  progressList.value = res.data
  loading.value = false
}

async function remind(row: any, type: string) {
  await api.post(`/evaluations/${row.employeeId}/remind`, { cycleId: row.cycleId, type })
  ElMessage.success('催办已发送')
}
</script>
