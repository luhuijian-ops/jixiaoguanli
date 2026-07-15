<template>
  <el-card>
    <template #header>
      <div class="header">
        <span>奖金 / 调薪配置（功能 #8）</span>
        <div>
          <el-select v-model="cycleId" placeholder="选择考核周期（不选=全局默认）" clearable style="width:260px;margin-right:12px;" @change="fetchList">
            <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-button v-if="isAdminOrHr" type="primary" @click="openUpsert()">新增/更新配置</el-button>
        </div>
      </div>
    </template>

    <el-alert type="info" :closable="false" show-icon style="margin-bottom:12px;">
      等级 A/B/C/D/E 对应不同的奖金系数与调薪百分比。同一等级可同时配置全局默认与按周期覆盖，周期配置优先级高于全局默认。
    </el-alert>

    <el-table :data="configs" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="grade" label="等级" width="80" />
      <el-table-column prop="cycleId" label="周期ID" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.cycleId" type="warning">周期 #{{ row.cycleId }}</el-tag>
          <el-tag v-else type="info">全局默认</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="bonusCoefficient" label="奖金系数" width="120">
        <template #default="{ row }">{{ row.bonusCoefficient }} ×</template>
      </el-table-column>
      <el-table-column prop="salaryAdjustPercent" label="调薪比例" width="120">
        <template #default="{ row }">{{ row.salaryAdjustPercent }}%</template>
      </el-table-column>
      <el-table-column prop="description" label="说明" />
      <el-table-column v-if="isAdminOrHr" label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openUpsert(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="upsertVisible" :title="form.id ? '编辑配置' : '新增配置'" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="等级">
          <el-select v-model="form.grade" placeholder="选择等级">
            <el-option v-for="g in ['A','B','C','D','E']" :key="g" :label="g" :value="g" />
          </el-select>
        </el-form-item>
        <el-form-item label="周期ID（可选）">
          <el-input-number v-model="form.cycleId" :min="0" :max="999999" :value-on-clear="null" />
          <span style="margin-left:8px;color:#909399;">留空=全局默认</span>
        </el-form-item>
        <el-form-item label="奖金系数">
          <el-input-number v-model="form.bonusCoefficient" :precision="2" :step="0.1" :min="0" :max="10" />
        </el-form-item>
        <el-form-item label="调薪比例(%)">
          <el-input-number v-model="form.salaryAdjustPercent" :precision="2" :step="0.5" :min="-50" :max="100" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="upsertVisible = false">取消</el-button>
        <el-button type="primary" @click="submitUpsert">保存</el-button>
      </template>
    </el-dialog>

    <el-divider content-position="left">奖金/调薪试算</el-divider>
    <el-form inline>
      <el-form-item label="员工ID"><el-input-number v-model="calc.employeeId" :min="1" /></el-form-item>
      <el-form-item label="周期ID"><el-input-number v-model="calc.cycleId" :min="1" /></el-form-item>
      <el-form-item label="基础月薪"><el-input-number v-model="calc.baseSalary" :min="0" :precision="2" /></el-form-item>
      <el-form-item label="基础奖金"><el-input-number v-model="calc.baseBonus" :min="0" :precision="2" /></el-form-item>
      <el-form-item><el-button type="primary" @click="doCalculate">试算</el-button></el-form-item>
    </el-form>
    <el-descriptions v-if="result" :column="2" border>
      <el-descriptions-item label="等级">{{ result.grade }}</el-descriptions-item>
      <el-descriptions-item label="综合得分">{{ result.totalScore }}</el-descriptions-item>
      <el-descriptions-item label="奖金系数">{{ result.bonusCoefficient }} ×</el-descriptions-item>
      <el-descriptions-item label="调薪比例">{{ result.salaryAdjustPercent }}%</el-descriptions-item>
      <el-descriptions-item label="基础月薪">{{ result.baseSalary }}</el-descriptions-item>
      <el-descriptions-item label="基础奖金">{{ result.baseBonus }}</el-descriptions-item>
      <el-descriptions-item label="预估奖金">{{ result.estimatedBonus }}</el-descriptions-item>
      <el-descriptions-item label="调整后月薪">{{ result.newSalary }}（差额 {{ result.salaryDelta }}）</el-descriptions-item>
    </el-descriptions>
  </el-card>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const isAdminOrHr = computed(() => auth.user?.role === 'ADMIN' || auth.user?.role === 'HR')
const cycles = ref<any[]>([])
const cycleId = ref<number | null>(null)
const configs = ref<any[]>([])
const loading = ref(false)
const upsertVisible = ref(false)
const form = ref<any>({ id: null, grade: 'A', cycleId: null, bonusCoefficient: 1.5, salaryAdjustPercent: 10, description: '' })
const calc = ref({ employeeId: 1, cycleId: 1, baseSalary: 10000, baseBonus: 50000 })
const result = ref<any>(null)

async function fetchCycles() {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) {
      cycles.value = res.data || []
    } else {
      ElMessage.error(res.error || '加载周期失败')
    }
  } catch { /* ignore */ }
}

async function fetchList() {
  loading.value = true
  try {
    const params: any = {}
    if (cycleId.value) params.cycleId = cycleId.value
    const res: any = await api.get('/grade-bonus-configs', { params })
    if (res.success) {
      configs.value = res.data || []
    } else {
      ElMessage.error(res.error || '加载配置失败')
    }
  } catch { /* ignore */ } finally { loading.value = false }
}

function openUpsert(row?: any) {
  if (row) {
    form.value = { ...row }
  } else {
    form.value = { id: null, grade: 'A', cycleId: cycleId.value, bonusCoefficient: 1.5, salaryAdjustPercent: 10, description: '' }
  }
  upsertVisible.value = true
}

async function submitUpsert() {
  try {
    const payload: any = { ...form.value }
    delete payload.id
    const res: any = await api.post('/grade-bonus-configs', payload)
    if (res.success) {
      ElMessage.success('保存成功')
      upsertVisible.value = false
      form.value = {}
      fetchList()
    } else {
      ElMessage.error(res.error || '保存失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function remove(row: any) {
  try {
    const res: any = await api.delete(`/grade-bonus-configs/${row.id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchList()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function doCalculate() {
  try {
    const res: any = await api.get('/compensation/calculate', {
      params: { employeeId: calc.value.employeeId, cycleId: calc.value.cycleId, baseSalary: calc.value.baseSalary, baseBonus: calc.value.baseBonus }
    })
    if (res.success) {
      result.value = res.data
    } else {
      ElMessage.error(res.error || '试算失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(() => { fetchCycles(); fetchList() })
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; }
</style>