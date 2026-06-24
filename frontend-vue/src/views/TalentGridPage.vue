<template>
  <div>
    <h2 style="margin-bottom:16px">人才九宫格</h2>

    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="部门">
        <el-select v-model="selectedDepartmentId" clearable placeholder="全部部门" style="width:180px" @change="fetchData">
          <el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" @click="fetchData">查询</el-button></el-form-item>
    </el-form>

    <el-row :gutter="16">
      <el-col :span="16">
        <el-card>
          <template #header><span>绩效 × 潜力分布</span></template>
          <v-chart class="chart" :option="scatterOption" autoresize />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header><span>人才分类统计</span></template>
          <el-table :data="summary" stripe>
            <el-table-column prop="label" label="类别" />
            <el-table-column prop="count" label="人数" width="80" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <template #header><span>明细</span></template>
      <el-table :data="gridData" stripe v-loading="loading">
        <el-table-column label="姓名" width="120"><template #default="{row}">{{ row.employeeName }}</template></el-table-column>
        <el-table-column label="部门" width="140"><template #default="{row}">{{ row.departmentName }}</template></el-table-column>
        <el-table-column prop="position" label="职位" width="140" />
        <el-table-column prop="performanceScore" label="绩效得分" width="100" />
        <el-table-column prop="potentialScore" label="潜力分" width="100" />
        <el-table-column prop="gridLabel" label="人才标签" width="120">
          <template #default="{row}">
            <el-tag :type="gridTagType(row.gridLabel)">{{ row.gridLabel }}</el-tag>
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
import { ScatterChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent, MarkLineComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import api from '../api/request'

use([CanvasRenderer, ScatterChart, GridComponent, TooltipComponent, LegendComponent, TitleComponent, MarkLineComponent])

const gridData = ref<any[]>([])
const departments = ref<any[]>([])
const selectedDepartmentId = ref<number | undefined>(undefined)
const loading = ref(false)

const summary = computed(() => {
  const map: Record<string, number> = {}
  for (const item of gridData.value) {
    map[item.gridLabel] = (map[item.gridLabel] || 0) + 1
  }
  return Object.entries(map).map(([label, count]) => ({ label, count }))
})

const scatterOption = computed(() => {
  const series = [
    { name: '明星员工', color: '#67c23a', data: [] as any[] },
    { name: '核心骨干', color: '#409eff', data: [] as any[] },
    { name: '老黄牛', color: '#909399', data: [] as any[] },
    { name: '潜力股', color: '#e6a23c', data: [] as any[] },
    { name: '稳定贡献', color: '#b3e19d', data: [] as any[] },
    { name: '待观察', color: '#f3d19e', data: [] as any[] },
    { name: '新生力量', color: '#a0cfff', data: [] as any[] },
    { name: '需提升', color: '#fab6b6', data: [] as any[] },
    { name: '问题员工', color: '#f56c6c', data: [] as any[] },
  ]
  for (const item of gridData.value) {
    const s = series.find(s => s.name === item.gridLabel)
    if (s) s.data.push([item.performanceScore, item.potentialScore, item.employeeName])
  }
  return {
    tooltip: {
      trigger: 'item',
      formatter: (params: any) => `${params.value[2]} <br/> 绩效: ${params.value[0]} <br/> 潜力: ${params.value[1]}`
    },
    xAxis: { name: '绩效得分', min: 0, max: 100, splitLine: { show: false } },
    yAxis: { name: '潜力分', min: 0, max: 100, splitLine: { show: false } },
    series: series.filter(s => s.data.length > 0).map(s => ({
      name: s.name,
      type: 'scatter',
      symbolSize: 18,
      data: s.data,
      itemStyle: { color: s.color }
    })),
    markLine: {
      silent: true,
      data: [
        { xAxis: 60, lineStyle: { type: 'dashed', color: '#999' } },
        { xAxis: 80, lineStyle: { type: 'dashed', color: '#999' } },
        { yAxis: 60, lineStyle: { type: 'dashed', color: '#999' } },
        { yAxis: 80, lineStyle: { type: 'dashed', color: '#999' } }
      ]
    }
  }
})

function gridTagType(label: string) {
  switch (label) {
    case '明星员工': return 'success'
    case '核心骨干': return 'primary'
    case '老黄牛': return 'info'
    case '潜力股': return 'warning'
    case '问题员工': return 'danger'
    case '需提升': return 'danger'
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
    const res: any = await api.get('/analysis/talent-grid', { params })
    gridData.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(() => { fetchDepartments(); fetchData() })
</script>

<style scoped>
.chart { height: 500px; }
</style>
