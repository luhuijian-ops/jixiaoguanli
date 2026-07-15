<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>强制分布规则</h2>
      <el-button type="primary" @click="saveRules">保存规则</el-button>
    </div>
    <el-select v-model="selectedCycle" placeholder="选择考核周期（空表示全局）" clearable style="width:260px;margin-bottom:16px">
      <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
    </el-select>

    <el-table :data="ruleList" stripe>
      <el-table-column prop="grade" label="等级" width="80" />
      <el-table-column label="上限(%)" width="160">
        <template #default="{row}">
          <el-input-number v-model="row.maxPercent" :min="0" :max="100" :precision="2" style="width:120px" />
        </template>
      </el-table-column>
      <el-table-column label="下限(%)" width="160">
        <template #default="{row}">
          <el-input-number v-model="row.minPercent" :min="0" :max="100" :precision="2" style="width:120px" />
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const cycles = ref<any[]>([])
const selectedCycle = ref<number | undefined>()
const ruleList = ref<any[]>([])

onMounted(async () => {
  try {
    const c: any = await api.get('/cycles')
    if (c.success) {
      cycles.value = c.data
      resetRules()
    } else {
      ElMessage.error(c.error || '加载周期失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
})

watch(selectedCycle, fetchRules)

function resetRules() {
  ruleList.value = ['A', 'B', 'C', 'D', 'E'].map(grade => ({ grade, maxPercent: null, minPercent: null }))
}

async function fetchRules() {
  try {
    const res: any = await api.get('/distribution-rules', { params: { cycleId: selectedCycle.value } })
    if (res.success) {
      const existing = res.data as any[]
      if (existing.length) {
        ruleList.value = ['A', 'B', 'C', 'D', 'E'].map(grade => {
          const found = existing.find(r => r.grade === grade)
          return { grade, maxPercent: found?.maxPercent, minPercent: found?.minPercent }
        })
      } else {
        resetRules()
      }
    } else {
      ElMessage.error(res.error || '加载规则失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function saveRules() {
  try {
    const res: any = await api.post('/distribution-rules', ruleList.value, { params: { cycleId: selectedCycle.value } })
    if (res.success) {
      ElMessage.success('保存成功')
    } else {
      ElMessage.error(res.error || '保存失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
