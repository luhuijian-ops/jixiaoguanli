<template>
  <div>
    <h2 style="margin-bottom:16px">我的待办</h2>
    <el-table :data="tasks" v-loading="loading" stripe>
      <el-table-column prop="id" label="任务ID" width="80" />
      <el-table-column label="流程类型" width="140"><template #default="{row}">{{ row.instance?.workflowType }}</template></el-table-column>
      <el-table-column label="业务标题" min-width="200"><template #default="{row}">{{ row.instance?.businessTitle }}</template></el-table-column>
      <el-table-column label="当前节点" width="140"><template #default="{row}">{{ row.node?.nodeName }}</template></el-table-column>
      <el-table-column label="提交时间" width="160"><template #default="{row}">{{ row.createdAt?.slice(0,16).replace('T',' ') }}</template></el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button link type="primary" @click="openDetail(row)">审批</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="审批详情" v-model="detailVisible" width="700">
      <div v-if="currentTask">
        <p><b>业务标题：</b>{{ currentTask.instance?.businessTitle }}</p>
        <p><b>当前节点：</b>{{ currentTask.node?.nodeName }}</p>
        <el-divider content-position="left">审批意见</el-divider>
        <el-input v-model="comment" type="textarea" placeholder="请输入审批意见" />
      </div>
      <el-divider content-position="left">审批历史</el-divider>
      <el-timeline v-if="history.length">
        <el-timeline-item v-for="h in history" :key="h.id"
          :type="h.status === 'APPROVED' ? 'success' : h.status === 'REJECTED' ? 'danger' : 'info'"
          :hollow="h.status === 'PENDING'"
        >
          <p>{{ h.node?.nodeName }} - {{ h.assignee?.name }} - {{ statusText(h.status) }}</p>
          <p v-if="h.comment" style="color:#666">意见：{{ h.comment }}</p>
          <p style="color:#999;font-size:12px">{{ h.actedAt?.slice(0,16).replace('T',' ') || h.createdAt?.slice(0,16).replace('T',' ') }}</p>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无审批历史" />
      <template #footer>
        <el-button @click="detailVisible = false">取消</el-button>
        <el-button v-if="allowReject" type="danger" @click="doReject">驳回</el-button>
        <el-button type="primary" @click="doApprove">通过</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const tasks = ref<any[]>([])
const loading = ref(false)
const detailVisible = ref(false)
const currentTask = ref<any>(null)
const history = ref<any[]>([])
const comment = ref('')
const allowReject = ref(true)

onMounted(() => fetchTasks())

async function fetchTasks() {
  loading.value = true
  try {
    const res: any = await api.get('/my-workflow-tasks', { params: { status: 'PENDING' } })
    if (res.success) tasks.value = res.data
    else ElMessage.error(res.error || '加载失败')
  } catch (e: any) {
    ElMessage.error(e?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

async function openDetail(row: any) {
  currentTask.value = row
  comment.value = ''
  allowReject.value = row.node?.allowReject !== false
  try {
    const res: any = await api.get(`/workflow-tasks/${row.id}`)
    if (res.success) {
      history.value = res.data.history || []
    } else {
      ElMessage.error(res.error || '加载详情失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '加载详情失败')
  }
  detailVisible.value = true
}

function statusText(status: string) {
  return { PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回', CANCELLED: '已取消' }[status] || status
}

async function doApprove() {
  if (!currentTask.value) return
  try {
    const res: any = await api.post(`/workflow-tasks/${currentTask.value.id}/approve`, { comment: comment.value })
    if (res.success) {
      ElMessage.success('审批通过')
      detailVisible.value = false
      fetchTasks()
    } else {
      ElMessage.error(res.error || '审批失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '审批失败')
  }
}

async function doReject() {
  if (!currentTask.value) return
  try {
    const res: any = await api.post(`/workflow-tasks/${currentTask.value.id}/reject`, { comment: comment.value })
    if (res.success) {
      ElMessage.success('已驳回')
      detailVisible.value = false
      fetchTasks()
    } else {
      ElMessage.error(res.error || '驳回失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '驳回失败')
  }
}
</script>
