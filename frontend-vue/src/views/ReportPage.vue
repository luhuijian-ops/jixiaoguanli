<template>
  <div>
    <h2 style="margin-bottom:16px">报表统计</h2>
    <div style="margin-bottom:16px">
      <el-select v-model="selectedCycle" placeholder="选择考核周期" style="width:250px;margin-right:8px">
        <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-button @click="exportResults">导出结果</el-button>
      <el-button @click="exportRanking">导出排名</el-button>
    </div>
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="12"><el-card><v-chart :option="gradeOption" style="height:300px" /></el-card></el-col>
      <el-col :span="12"><el-card><v-chart :option="deptOption" style="height:300px" /></el-card></el-col>
    </el-row>
    <el-card title="绩效排名">
      <el-table :data="results" stripe>
        <el-table-column type="index" label="排名" width="80" />
        <el-table-column label="姓名" width="120"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
        <el-table-column label="部门" width="120"><template #default="{row}">{{ row.employee?.department?.name || '-' }}</template></el-table-column>
        <el-table-column prop="totalScore" label="总分" width="100" />
        <el-table-column label="等级" width="100"><template #default="{row}"><el-tag>{{ row.grade }}</el-tag></template></el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, RadarChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, GridComponent, TitleComponent, RadarComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import api, { downloadBlob } from '../api/request'

use([CanvasRenderer, BarChart, RadarChart, TooltipComponent, LegendComponent, GridComponent, TitleComponent, RadarComponent])

const cycles = ref<any[]>([])
const selectedCycle = ref<number | undefined>()
const deptStats = ref<any[]>([])
const grades = ref<Record<string, number>>({})
const results = ref<any[]>([])

onMounted(async () => {
  const res: any = await api.get('/cycles')
  cycles.value = res.data
  if (res.data.length) selectedCycle.value = res.data[0].id
})

watch(selectedCycle, async (v) => {
  if (!v) return
  const d: any = await api.get('/dashboard/departments', { params: { cycleId: v } })
  deptStats.value = d.data
  const g: any = await api.get('/dashboard/grades', { params: { cycleId: v } })
  grades.value = g.data
  const r: any = await api.get('/results', { params: { cycleId: v } })
  results.value = r.data
})

const gradeOption = computed(() => ({
  title: { text: '等级分布', left: 'center' },
  xAxis: { type: 'category', data: Object.keys(grades.value) },
  yAxis: { type: 'value' },
  series: [{ data: Object.values(grades.value), type: 'bar', itemStyle: { color: '#409eff' } }],
}))

const deptOption = computed(() => ({
  title: { text: '部门绩效对比', left: 'center' },
  radar: { indicator: deptStats.value.map(d => ({ name: d.departmentName, max: 100 })) },
  series: [{ type: 'radar', data: [{ value: deptStats.value.map(d => d.avgScore), name: '部门平均分', areaStyle: { opacity: 0.3 } }] }],
}))

function exportResults() {
  downloadBlob('/export/results', { cycleId: selectedCycle.value }, 'performance-results.xlsx')
}

function exportRanking() {
  downloadBlob('/export/ranking', { cycleId: selectedCycle.value }, 'performance-ranking.xlsx')
}
</script>
