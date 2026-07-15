<template>
  <div>
    <h2 style="margin-bottom:16px">绩效评价</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="评价记录" name="evaluations">
        <div style="margin-bottom:16px">
          <el-button type="primary" @click="dialog = true">提交评价</el-button>
          <el-button @click="exportEvaluations">导出评价明细</el-button>
        </div>
        <el-table :data="evaluations" stripe>
          <el-table-column label="被评价人" width="100"><template #default="{row}">{{ row.evaluatee?.user?.name }}</template></el-table-column>
          <el-table-column label="评价人" width="100"><template #default="{row}">{{ row.evaluator?.name }}</template></el-table-column>
          <el-table-column prop="type" label="类型" width="100" />
          <el-table-column prop="score" label="评分" width="80" />
          <el-table-column prop="comment" label="评语" show-overflow-tooltip />
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="考核结果" name="results">
        <el-table :data="results" stripe>
          <el-table-column label="员工" width="100"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
          <el-table-column label="部门" width="120"><template #default="{row}">{{ row.employee?.department?.name || '-' }}</template></el-table-column>
          <el-table-column prop="totalScore" label="总分" width="80" />
          <el-table-column prop="grade" label="等级" width="80"><template #default="{row}"><el-tag>{{ row.grade }}</el-tag></template></el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog title="提交绩效评价" v-model="dialog" width="600">
      <el-form :model="form">
        <el-form-item label="考核周期"><el-select v-model="form.cycleId"><el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="被评价人ID"><el-input-number v-model="form.evaluateeId" style="width:100%" /></el-form-item>
        <el-form-item label="评价类型">
          <el-select v-model="form.type"><el-option label="自评" value="SELF" /><el-option label="上级评" value="SUPERIOR" /><el-option label="同事评" value="PEER" /><el-option label="下级评" value="SUBORDINATE" /></el-select>
        </el-form-item>
        <el-form-item label="评分"><el-input-number v-model="form.score" :min="0" :max="100" style="width:100%" /></el-form-item>
        <el-form-item label="评语"><el-input v-model="form.comment" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialog = false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api, { downloadBlob } from '../api/request'

const activeTab = ref('evaluations')
const evaluations = ref<any[]>([])
const results = ref<any[]>([])
const cycles = ref<any[]>([])
const dialog = ref(false)
const form = ref<any>({})

async function fetchEvaluations() {
  try {
    const res: any = await api.get('/evaluations')
    if (res.success) {
      evaluations.value = res.data
    } else {
      ElMessage.error(res.error || '加载评价记录失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
async function fetchResults() {
  try {
    const res: any = await api.get('/results')
    if (res.success) {
      results.value = res.data
    } else {
      ElMessage.error(res.error || '加载考核结果失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
async function fetchCycles() {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) {
      cycles.value = res.data
    } else {
      ElMessage.error(res.error || '加载考核周期失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
onMounted(() => { fetchEvaluations(); fetchResults(); fetchCycles() })

async function submit() {
  try {
    const res: any = await api.post('/evaluations', form.value)
    if (res.success) {
      ElMessage.success('评价提交成功'); dialog.value = false; form.value = {}; fetchEvaluations(); fetchResults()
    } else {
      ElMessage.error(res.error || '提交失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

function exportEvaluations() {
  downloadBlob('/export/evaluations', { cycleId: cycles.value[0]?.id }, 'evaluations.xlsx')
}
</script>
