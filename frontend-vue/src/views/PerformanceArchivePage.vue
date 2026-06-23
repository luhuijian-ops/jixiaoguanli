<template>
  <div>
    <h2 style="margin-bottom:16px">绩效档案</h2>

    <el-form :inline="true" style="margin-bottom:16px" v-if="canSelectEmployee">
      <el-form-item label="员工">
        <el-select v-model="selectedEmployeeId" placeholder="选择员工" style="width:220px" @change="fetchArchive">
          <el-option v-for="e in employees" :key="e.id" :label="e.user?.name + ' - ' + e.employeeNo" :value="e.id" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="fetchArchive">查询</el-button></el-form-item>
    </el-form>

    <el-card v-if="archive.employeeName" style="margin-bottom:16px">
      <template #header>
        <span>{{ archive.employeeName }} - {{ archive.position }} / {{ archive.level }}</span>
      </template>
      <el-descriptions :column="3">
        <el-descriptions-item label="部门">{{ archive.departmentName }}</el-descriptions-item>
        <el-descriptions-item label="历史周期数">{{ archive.history?.length }}</el-descriptions-item>
        <el-descriptions-item label="最新等级">
          <el-tag v-if="latestGrade" :type="gradeType(latestGrade)">{{ latestGrade }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card style="margin-bottom:16px">
          <template #header><span>得分趋势</span></template>
          <v-chart class="chart" :option="scoreOption" autoresize />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card style="margin-bottom:16px">
          <template #header><span>等级分布</span></template>
          <v-chart class="chart" :option="gradeOption" autoresize />
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header><span>历史绩效记录</span></template>
      <el-table :data="archive.history" stripe>
        <el-table-column prop="cycleName" label="考核周期" width="180" />
        <el-table-column prop="totalScore" label="总分" width="100" />
        <el-table-column prop="grade" label="等级" width="100">
          <template #default="{row}">
            <el-tag :type="gradeType(row.grade)">{{ row.grade }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ranking" label="排名" width="100" />
        <el-table-column label="时间" width="180"><template #default="{row}">{{ row.createdAt?.slice(0,19)?.replace('T',' ') }}</template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent, TitleComponent])

const auth = useAuthStore()
const archive = ref<any>({})
const trend = ref<any[]>([])
const employees = ref<any[]>([])
const selectedEmployeeId = ref<number | undefined>(undefined)

const canSelectEmployee = computed(() => ['ADMIN', 'HR', 'MANAGER'].includes(auth.user?.role || ''))
const latestGrade = computed(() => {
  const h = archive.value.history
  return h && h.length > 0 ? h[h.length - 1].grade : null
})

const scoreOption = computed(() => {
  const data = trend.value
  return {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: data.map((d: any) => d.cycleName) },
    yAxis: { type: 'value', min: 0, max: 100 },
    series: [{
      data: data.map((d: any) => d.totalScore),
      type: 'line',
      smooth: true,
      areaStyle: { opacity: 0.2 }
    }]
  }
})

const gradeOption = computed(() => {
  const h = archive.value.history || []
  const gradeMap: Record<string, number> = {}
  for (const item of h) {
    gradeMap[item.grade] = (gradeMap[item.grade] || 0) + 1
  }
  const grades = ['A', 'B', 'C', 'D', 'E']
  return {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: grades },
    yAxis: { type: 'value' },
    series: [{
      data: grades.map(g => gradeMap[g] || 0),
      type: 'bar',
      itemStyle: { color: '#409eff' }
    }]
  }
})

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

async function fetchEmployees() {
  if (!canSelectEmployee.value) return
  const res: any = await api.get('/employees')
  employees.value = res.data
}

async function fetchArchive() {
  const employeeId = selectedEmployeeId.value || auth.user?.id
  if (!employeeId) return
  const res: any = await api.get(`/performance-archive/${employeeId}`)
  archive.value = res.data
  const t: any = await api.get(`/performance-archive/${employeeId}/trend`)
  trend.value = t.data
}

onMounted(async () => {
  await fetchEmployees()
  await fetchArchive()
})
</script>

<style scoped>
.chart { height: 300px; }
</style>
