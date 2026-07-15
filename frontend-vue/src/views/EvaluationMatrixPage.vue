<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>评价关系配置</h2>
      <el-button type="primary" @click="dialogVisible = true">添加关系</el-button>
    </div>
    <el-select v-model="selectedCycle" placeholder="选择考核周期" style="width:250px;margin-bottom:16px">
      <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
    </el-select>
    <el-table :data="matrices" stripe>
      <el-table-column label="被评价人" width="120"><template #default="{row}">{{ row.evaluatee?.user?.name }}</template></el-table-column>
      <el-table-column label="评价人" width="120"><template #default="{row}">{{ row.evaluator?.user?.name }}</template></el-table-column>
      <el-table-column prop="type" label="类型" width="100" />
      <el-table-column label="操作" width="100">
        <template #default="{row}">
          <el-button link type="danger" @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="添加评价关系" v-model="dialogVisible" width="500">
      <el-form :model="form">
        <el-form-item label="考核周期"><el-select v-model="form.cycleId"><el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" /></el-select></el-form-item>
        <el-form-item label="被评价人">
          <el-select v-model="form.evaluateeId" filterable clearable placeholder="请选择被评价人" style="width:100%">
            <el-option v-for="e in employees" :key="e.id" :label="e.user?.name + ' (' + e.employeeNo + ')'" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="评价人">
          <el-select v-model="form.evaluatorId" filterable clearable placeholder="请选择评价人" style="width:100%">
            <el-option v-for="e in employees" :key="e.id" :label="e.user?.name + ' (' + e.employeeNo + ')'" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type"><el-option label="上级评" value="SUPERIOR" /><el-option label="同事评" value="PEER" /><el-option label="下级评" value="SUBORDINATE" /></el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const cycles = ref<any[]>([])
const employees = ref<any[]>([])
const selectedCycle = ref<number | undefined>()
const matrices = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})

async function fetchCycles() {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) {
      cycles.value = res.data
    } else {
      ElMessage.error(res.error || '加载周期失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function fetchEmployees() {
  try {
    const res: any = await api.get('/employees', { params: { page: 1, pageSize: 1000 } })
    if (res.success) {
      employees.value = res.data.list
    } else {
      ElMessage.error(res.error || '加载员工列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function fetchMatrices() {
  try {
    const params = selectedCycle.value ? { cycleId: selectedCycle.value } : {}
    const res: any = await api.get('/evaluation-matrices', { params })
    if (res.success) {
      matrices.value = res.data
    } else {
      ElMessage.error(res.error || '加载关系失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(() => { fetchCycles(); fetchEmployees(); fetchMatrices() })
watch(selectedCycle, fetchMatrices)

async function submit() {
  try {
    const res: any = await api.post('/evaluation-matrices', form.value)
    if (res.success) {
      ElMessage.success('创建成功')
      dialogVisible.value = false
      form.value = {}
      fetchMatrices()
    } else {
      ElMessage.error(res.error || '创建失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function handleDelete(id: number) {
  try {
    const res: any = await api.delete(`/evaluation-matrices/${id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchMatrices()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
