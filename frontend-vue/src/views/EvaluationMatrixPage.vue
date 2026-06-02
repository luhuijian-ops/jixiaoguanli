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
        <el-form-item label="被评价人ID"><el-input-number v-model="form.evaluateeId" style="width:100%" /></el-form-item>
        <el-form-item label="评价人ID"><el-input-number v-model="form.evaluatorId" style="width:100%" /></el-form-item>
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
const selectedCycle = ref<number | undefined>()
const matrices = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})

async function fetchCycles() {
  const res: any = await api.get('/cycles')
  cycles.value = res.data
}

async function fetchMatrices() {
  const params = selectedCycle.value ? { cycleId: selectedCycle.value } : {}
  const res: any = await api.get('/evaluation-matrices', { params })
  matrices.value = res.data
}

onMounted(() => { fetchCycles(); fetchMatrices() })
watch(selectedCycle, fetchMatrices)

async function submit() {
  await api.post('/evaluation-matrices', form.value)
  ElMessage.success('创建成功')
  dialogVisible.value = false
  form.value = {}
  fetchMatrices()
}

async function handleDelete(id: number) {
  await api.delete(`/evaluation-matrices/${id}`)
  ElMessage.success('删除成功')
  fetchMatrices()
}
</script>
