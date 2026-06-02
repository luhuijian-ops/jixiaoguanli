<template>
  <div>
    <h2 style="margin-bottom:20px">仪表盘</h2>
    <el-row :gutter="16" style="margin-bottom:20px">
      <el-col :span="6"><el-card><el-statistic title="员工总数" :value="stats?.totalEmployees" /></el-card></el-col>
      <el-col :span="6"><el-card><el-statistic title="部门数量" :value="stats?.totalDepartments" /></el-card></el-col>
      <el-col :span="6"><el-card><el-statistic title="进行中考核" :value="stats?.activeCycles" /></el-card></el-col>
      <el-col :span="6"><el-card><el-statistic title="已完成考核" :value="stats?.completedCycles" /></el-card></el-col>
    </el-row>
    <el-row :gutter="16">
      <el-col :span="12"><el-card><v-chart :option="gradeOption" style="height:300px" /></el-card></el-col>
      <el-col :span="12"><el-card><v-chart :option="deptOption" style="height:300px" /></el-card></el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, BarChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, GridComponent, TitleComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import api from '../api/request'

use([CanvasRenderer, PieChart, BarChart, TooltipComponent, LegendComponent, GridComponent, TitleComponent])

const stats = ref<any>(null)
const deptStats = ref<any[]>([])
const grades = ref<Record<string, number>>({})

onMounted(async () => {
  const s: any = await api.get('/dashboard/stats')
  stats.value = s.data
  const d: any = await api.get('/dashboard/departments')
  deptStats.value = d.data
  const g: any = await api.get('/dashboard/grades')
  grades.value = g.data
})

const gradeOption = computed(() => ({
  title: { text: '绩效等级分布', left: 'center' },
  tooltip: { trigger: 'item' },
  series: [{
    type: 'pie', radius: ['40%', '70%'],
    data: Object.entries(grades.value).map(([name, value]) => ({ name, value })),
  }],
}))

const deptOption = computed(() => ({
  title: { text: '部门平均绩效', left: 'center' },
  tooltip: { trigger: 'axis' },
  xAxis: { type: 'category', data: deptStats.value.map(d => d.departmentName) },
  yAxis: { type: 'value', max: 100 },
  series: [{ data: deptStats.value.map(d => d.avgScore), type: 'bar', itemStyle: { color: '#409eff' } }],
}))
</script>
