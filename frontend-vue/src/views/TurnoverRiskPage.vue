<template>
  <div>
    <h2 style="margin-bottom:16px">离职风险预警</h2>

    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="部门">
        <el-select v-model="selectedDepartmentId" clearable placeholder="全部部门" style="width:180px" @change="fetchData">
          <el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="fetchData">查询</el-button></el-form-item>
    </el-form>

    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="8">
        <el-card>
          <template #header><span>高风险</span></template>
          <div style="font-size:32px;color:#f56c6c;font-weight:bold">{{ highCount }}</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header><span>中风险</span></template>
          <div style="font-size:32px;color:#e6a23c;font-weight:bold">{{ mediumCount }}</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header><span>低风险</span></template>
          <div style="font-size:32px;color:#409eff;font-weight:bold">{{ lowCount }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header><span>风险人员明细</span></template>
      <el-table :data="risks" stripe v-loading="loading">
        <el-table-column label="姓名" width="120"><template #default="{row}">{{ row.employeeName }}</template></el-table-column>
        <el-table-column label="部门" width="140"><template #default="{row}">{{ row.departmentName }}</template></el-table-column>
        <el-table-column prop="position" label="职位" width="140" />
        <el-table-column label="风险等级" width="110">
          <template #default="{row}">
            <el-tag :type="riskTagType(row.riskLevel)">{{ riskText(row.riskLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="riskReason" label="风险原因" min-width="200" />
        <el-table-column label="最新绩效" width="120">
          <template #default="{row}">
            {{ row.latestScore }} <el-tag size="small" :type="gradeType(row.latestGrade)">{{ row.latestGrade }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="pipStatus" label="PIP状态" width="110">
          <template #default="{row}">
            <el-tag v-if="row.pipStatus !== 'NONE'" type="warning">{{ row.pipStatus }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="最后考核时间" width="160"><template #default="{row}">{{ row.lastResultAt?.slice(0,19)?.replace('T',' ') }}</template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import api from '../api/request'

const risks = ref<any[]>([])
const departments = ref<any[]>([])
const selectedDepartmentId = ref<number | undefined>(undefined)
const loading = ref(false)

const highCount = computed(() => risks.value.filter(r => r.riskLevel === 'HIGH').length)
const mediumCount = computed(() => risks.value.filter(r => r.riskLevel === 'MEDIUM').length)
const lowCount = computed(() => risks.value.filter(r => r.riskLevel === 'LOW').length)

function riskTagType(level: string) {
  switch (level) {
    case 'HIGH': return 'danger'
    case 'MEDIUM': return 'warning'
    case 'LOW': return 'info'
    default: return 'info'
  }
}

function riskText(level: string) {
  switch (level) {
    case 'HIGH': return '高风险'
    case 'MEDIUM': return '中风险'
    case 'LOW': return '低风险'
    default: return level
  }
}

function gradeType(grade: string) {
  switch (grade) {
    case 'A': return 'success'
    case 'B': return 'primary'
    case 'C': return 'warning'
    case 'D': return 'danger'
    case 'E': return 'danger'
    default: return 'info'
  }
}

async function fetchDepartments() {
  const res: any = await api.get('/departments')
  departments.value = res.data
}

async function fetchData() {
  loading.value = true
  try {
    const params: any = {}
    if (selectedDepartmentId.value) params.departmentId = selectedDepartmentId.value
    const res: any = await api.get('/analysis/turnover-risks', { params })
    risks.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(() => { fetchDepartments(); fetchData() })
</script>
