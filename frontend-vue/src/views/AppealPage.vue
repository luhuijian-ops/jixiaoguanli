<template>
  <div>
    <h2 style="margin-bottom:16px">绩效申诉</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="我的申诉" name="my">
        <el-button type="primary" @click="dialogVisible = true" style="margin-bottom:16px">提交申诉</el-button>
        <el-table :data="myAppeals" stripe>
          <el-table-column label="考核周期" width="180"><template #default="{row}">{{ row.result?.cycle?.name }}</template></el-table-column>
          <el-table-column prop="reason" label="申诉理由" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="100"><template #default="{row}"><el-tag :type="row.status === 'ACCEPTED' ? 'success' : row.status === 'REJECTED' ? 'danger' : 'warning'">{{ row.status }}</el-tag></template></el-table-column>
          <el-table-column prop="response" label="处理回复" show-overflow-tooltip />
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="待处理" name="pending">
        <el-table :data="pendingAppeals" stripe>
          <el-table-column label="申诉人" width="120"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
          <el-table-column prop="reason" label="申诉理由" show-overflow-tooltip />
          <el-table-column label="操作" width="200">
            <template #default="{row}">
              <el-button link type="success" @click="handleProcess(row.id, true)">受理</el-button>
              <el-button link type="danger" @click="handleProcess(row.id, false)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog title="提交绩效申诉" v-model="dialogVisible" width="500">
      <el-form :model="form">
        <el-form-item label="结果ID"><el-input-number v-model="form.resultId" style="width:100%" /></el-form-item>
        <el-form-item label="申诉理由"><el-input v-model="form.reason" type="textarea" /></el-form-item>
        <el-form-item label="佐证材料"><el-input v-model="form.evidence" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const activeTab = ref('my')
const myAppeals = ref<any[]>([])
const pendingAppeals = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})

async function fetchData() {
  try {
    const my: any = await api.get('/appeals')
    if (my.success) {
      myAppeals.value = my.data
    } else {
      ElMessage.error(my.error || '加载我的申诉失败')
    }
    const pending: any = await api.get('/appeals', { params: { status: 'PENDING' } })
    if (pending.success) {
      pendingAppeals.value = pending.data
    } else {
      ElMessage.error(pending.error || '加载待处理申诉失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(fetchData)

async function submit() {
  try {
    const res: any = await api.post('/appeals', form.value)
    if (res.success) {
      ElMessage.success('申诉已提交')
      dialogVisible.value = false
      form.value = {}
      fetchData()
    } else {
      ElMessage.error(res.error || '提交失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function handleProcess(id: number, accepted: boolean) {
  try {
    const res: any = await api.post(`/appeals/${id}/handle`, { accepted })
    if (res.success) {
      ElMessage.success(accepted ? '已受理' : '已驳回')
      fetchData()
    } else {
      ElMessage.error(res.error || '处理失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
