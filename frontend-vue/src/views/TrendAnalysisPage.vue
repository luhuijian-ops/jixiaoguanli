<template>
  <div>
    <h2 style="margin-bottom:16px">个人趋势分析</h2>

    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="员工" v-if="canSelectEmployee">
        <el-select v-model="selectedEmployeeId" placeholder="选择员工" style="width:260px" @change="fetchData">
          <el-option v-for="e in employees" :key="e.id" :label="e.user?.name + ' - ' + e.employeeNo" :value="e.id" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="fetchData">查询</el-button></el-form-item>
    </el-form>

    <el-card v-if="analysis.employeeName" style="margin-bottom:16px">
      <template #header><span>分析摘要</span></template>
      <el-descriptions :column="4">
        <el-descriptions-item label="员工">{{ analysis.employeeName }}</el-descriptions-item>
        <el-descriptions-item label="部门">{{ analysis.departmentName }}</el-descriptions-item>
        <el-descriptions-item label="历史周期数">{{ analysis.totalCycles }}</el-descriptions-item>
        <el-descriptions-item label="平均分">{{ analysis.averageScore }}</el-descriptions-item>
        <el-descriptions-item label="最新等级">
          <el-tag v-if="analysis.latestGrade" :type="gradeType(analysis.latestGrade)">{{ analysis.latestGrade }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card style="margin-bottom:16px">
          <template #header><span>总分与排名趋势</span></template>
          <v-chart class="chart" :option="scoreOption" autoresize />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card style="margin-bottom:16px">
          <template #header><span>等级变化</span></template>
          <v-chart class="chart" :option="gradeOption" autoresize />
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header><span>周期明细</span></template>
      <el-table :data="analysis.points" stripe v-loading="loading">
        <el-table-column prop="cycleName" label="考核周期" width="160" />
        <el-table-column prop="totalScore" label="总分" width="90" />
        <el-table-column prop="selfScore" label="自评分" width="90" />
        <el-table-column prop="superiorScore" label="上级评分" width="100" />
        <el-table-column prop="peerScore" label="同事评分" width="100" />
        <el-table-column prop="grade" label="等级" width="90">
          <template #default="{row}">
            <el-tag :type="gradeType(row.grade)">{{ row.grade }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ranking" label="排名" width="90" />
        <el-table-column prop="trend" label="趋势" width="100">
          <template #default="{row}">
            <el-tag :type="trendType(row.trend)">{{ trendText(row.trend) }}</el-tag>
          </template>
        </el-table-column>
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
const analysis = ref<any>({})
const employees = ref<any[]>([])
const selectedEmployeeId = ref<number | undefined>(undefined)
const loading = ref(false)

const canSelectEmployee = computed(() => ['ADMIN', 'HR', 'MANAGER'].includes(auth.user?.role || ''))

const scoreOption = computed(() => {
  const points = analysis.value.points || []
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['总分', '排名'] },
    xAxis: { type: 'category', data: points.map((d: any) => d.cycleName) },
    yAxis: [
      { type: 'value', name: '总分', min: 0, max: 100 },
      { type: 'value', name: '排名', inverse: true, min: 1 }
    ],
    series: [
      { name: '总分', type: 'line', data: points.map((d: any) => d.totalScore), smooth: true, areaStyle: { opacity: 0.2 } },
      { name: '排名', type: 'line', yAxisIndex: 1, data: points.map((d: any) => d.ranking), smooth: true }
    ]
  }
})

const gradeOption = computed(() => {
  const points = analysis.value.points || []
  const gradeMap: Record<string, number> = { A: 5, B: 4, C: 3, D: 2, E: 1 }
  return {
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: points.map((d: any) => d.cycleName) },
    yAxis: { type: 'value', min: 1, max: 5, interval: 1, axisLabel: { formatter: (v: number) => ['', 'E', 'D', 'C', 'B', 'A'][v] || '' } },
    series: [{
      data: points.map((d: any) => gradeMap[d.grade] || 0),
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

function trendType(trend: string) {
  switch (trend) {
    case 'UP': return 'success'
    case 'DOWN': return 'danger'
    default: return 'info'
  }
}

function trendText(trend: string) {
  switch (trend) {
    case 'UP': return '上升'
    case 'DOWN': return '下降'
    case 'FLAT': return '持平'
    default: return '初始'
  }
}

async function fetchEmployees() {
  if (!canSelectEmployee.value) return
  const res: any = await api.get('/employees')
  employees.value = res.data.list
}

async function fetchData() {
  const employeeId = selectedEmployeeId.value || auth.user?.id
  if (!employeeId) return
  loading.value = true
  try {
    const res: any = await api.get(`/analysis/trends/${employeeId}`)
    analysis.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await fetchEmployees()
  await fetchData()
})
</script>

<style scoped>
.chart { height: 300px; }
</style>
