<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>消息通知</h2>
      <el-button @click="markAllRead">全部已读</el-button>
    </div>
    <el-table :data="notifications" stripe>
      <el-table-column prop="title" label="标题" width="200" />
      <el-table-column prop="content" label="内容" show-overflow-tooltip />
      <el-table-column prop="type" label="类型" width="100" />
      <el-table-column prop="createdAt" label="时间" width="180"><template #default="{row}">{{ row.createdAt?.slice(0,19)?.replace('T',' ') }}</template></el-table-column>
      <el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="row.isRead ? 'info' : 'primary'">{{ row.isRead ? '已读' : '未读' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="100">
        <template #default="{row}">
          <el-button v-if="!row.isRead" link type="primary" @click="markRead(row.id)">标记已读</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const notifications = ref<any[]>([])

async function fetchData() {
  try {
    const res: any = await api.get('/notifications')
    if (res.success) {
      notifications.value = res.data
    } else {
      ElMessage.error(res.error || '加载失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(fetchData)

async function markRead(id: number) {
  try {
    const res: any = await api.patch(`/notifications/${id}/read`)
    if (res.success) {
      ElMessage.success('已标记为已读')
      fetchData()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function markAllRead() {
  try {
    const res: any = await api.patch('/notifications/read-all')
    if (res.success) {
      ElMessage.success('全部已读')
      fetchData()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
