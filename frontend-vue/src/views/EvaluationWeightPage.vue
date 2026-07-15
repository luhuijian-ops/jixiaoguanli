<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>评价权重配置</h2>
      <el-button type="primary" @click="saveWeights">保存</el-button>
    </div>

    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="考核周期">
        <el-select v-model="selectedCycle" placeholder="全局默认" clearable style="width:260px" @change="fetchWeights">
          <el-option label="全局默认" :value="undefined" />
          <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-form-item>
    </el-form>

    <el-card>
      <el-form label-width="180px">
        <el-form-item label="目标自评权重">
          <el-slider v-model="weights.selfGoalWeight" :max="1" :step="0.05" show-input style="width:400px" />
        </el-form-item>
        <el-form-item label="目标上级评权重">
          <el-slider v-model="weights.superiorGoalWeight" :max="1" :step="0.05" show-input style="width:400px" />
        </el-form-item>
        <el-form-item label="自评权重">
          <el-slider v-model="weights.selfEvalWeight" :max="1" :step="0.05" show-input style="width:400px" />
        </el-form-item>
        <el-form-item label="上级评价权重">
          <el-slider v-model="weights.superiorEvalWeight" :max="1" :step="0.05" show-input style="width:400px" />
        </el-form-item>
        <el-form-item label="同事评价权重">
          <el-slider v-model="weights.peerEvalWeight" :max="1" :step="0.05" show-input style="width:400px" />
        </el-form-item>
        <el-form-item label="下级评价权重">
          <el-slider v-model="weights.subordinateEvalWeight" :max="1" :step="0.05" show-input style="width:400px" />
        </el-form-item>
      </el-form>

      <el-alert :type="sumValid ? 'success' : 'error'" :closable="false">
        当前权重总和: {{ sum.toFixed(3) }} {{ sumValid ? '（符合要求）' : '（必须等于 1.0）' }}
      </el-alert>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const cycles = ref<any[]>([])
const selectedCycle = ref<number | undefined>(undefined)
const weights = ref<any>({
  selfGoalWeight: 0.2,
  superiorGoalWeight: 0.3,
  selfEvalWeight: 0.1,
  superiorEvalWeight: 0.2,
  peerEvalWeight: 0.1,
  subordinateEvalWeight: 0.1
})

const sum = computed(() =>
  weights.value.selfGoalWeight + weights.value.superiorGoalWeight +
  weights.value.selfEvalWeight + weights.value.superiorEvalWeight +
  weights.value.peerEvalWeight + weights.value.subordinateEvalWeight
)
const sumValid = computed(() => Math.abs(sum.value - 1.0) < 0.001)

onMounted(async () => {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) cycles.value = res.data
    else ElMessage.error(res.error || '加载考核周期失败')
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
  await fetchWeights()
})

async function fetchWeights() {
  try {
    const params: any = {}
    if (selectedCycle.value !== undefined) params.cycleId = selectedCycle.value
    const res: any = await api.get('/evaluation-weights', { params })
    if (res.success && res.data) {
      weights.value = {
        selfGoalWeight: res.data.selfGoalWeight ?? 0.2,
        superiorGoalWeight: res.data.superiorGoalWeight ?? 0.3,
        selfEvalWeight: res.data.selfEvalWeight ?? 0.1,
        superiorEvalWeight: res.data.superiorEvalWeight ?? 0.2,
        peerEvalWeight: res.data.peerEvalWeight ?? 0.1,
        subordinateEvalWeight: res.data.subordinateEvalWeight ?? 0.1
      }
    } else if (!res.success) {
      ElMessage.error(res.error || '加载权重失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function saveWeights() {
  if (!sumValid.value) {
    ElMessage.error('权重总和必须等于 1.0')
    return
  }
  try {
    const payload: any = { ...weights.value }
    if (selectedCycle.value !== undefined) payload.cycleId = selectedCycle.value
    const res: any = await api.post('/evaluation-weights', payload)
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
