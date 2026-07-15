<template>
  <div>
    <h2 style="margin-bottom:16px">目标变更申请</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="我的申请" name="my">
        <el-button type="primary" @click="dialogVisible = true" style="margin-bottom:16px">提交变更申请</el-button>
        <el-table :data="myRequests" stripe>
          <el-table-column label="目标" width="200"><template #default="{row}">{{ row.goal?.title }}</template></el-table-column>
          <el-table-column prop="changeType" label="变更类型" width="120" />
          <el-table-column prop="oldValue" label="原值" show-overflow-tooltip />
          <el-table-column prop="newValue" label="新值" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="100"><template #default="{row}"><el-tag :type="row.status === 'APPROVED' ? 'success' : row.status === 'REJECTED' ? 'danger' : 'warning'">{{ row.status }}</el-tag></template></el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="待审批" name="pending">
        <el-table :data="pendingRequests" stripe>
          <el-table-column label="申请人" width="120"><template #default="{row}">{{ row.goal?.employee?.user?.name }}</template></el-table-column>
          <el-table-column prop="changeType" label="变更类型" width="120" />
          <el-table-column prop="reason" label="理由" show-overflow-tooltip />
          <el-table-column label="操作" width="150">
            <template #default="{row}">
              <el-button link type="success" @click="handleApprove(row.id, true)">批准</el-button>
              <el-button link type="danger" @click="handleApprove(row.id, false)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog title="提交变更申请" v-model="dialogVisible" width="500">
      <el-form :model="form">
        <el-form-item label="目标ID"><el-input-number v-model="form.goalId" style="width:100%" /></el-form-item>
        <el-form-item label="变更类型">
          <el-select v-model="form.changeType"><el-option label="标题" value="TITLE" /><el-option label="权重" value="WEIGHT" /><el-option label="目标值" value="TARGET_VALUE" /></el-select>
        </el-form-item>
        <el-form-item label="原值"><el-input v-model="form.oldValue" /></el-form-item>
        <el-form-item label="新值"><el-input v-model="form.newValue" /></el-form-item>
        <el-form-item label="变更理由"><el-input v-model="form.reason" type="textarea" /></el-form-item>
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
const myRequests = ref<any[]>([])
const pendingRequests = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})

async function fetchData() {
  try {
    const my: any = await api.get('/change-requests')
    if (my.success) myRequests.value = my.data
    else ElMessage.error(my.error || '加载我的申请失败')
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
  try {
    const pending: any = await api.get('/change-requests', { params: { status: 'PENDING' } })
    if (pending.success) pendingRequests.value = pending.data
    else ElMessage.error(pending.error || '加载待审批失败')
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(fetchData)

async function submit() {
  try {
    const res: any = await api.post('/change-requests', form.value)
    if (res.success) {
      ElMessage.success('申请已提交')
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

async function handleApprove(id: number, approved: boolean) {
  try {
    const res: any = await api.post(`/change-requests/${id}/approve`, { approved })
    if (res.success) {
      ElMessage.success(approved ? '已批准' : '已驳回')
      fetchData()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
