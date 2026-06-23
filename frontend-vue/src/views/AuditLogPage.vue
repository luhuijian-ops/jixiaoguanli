<template>
  <div>
    <h2 style="margin-bottom:16px">操作审计日志</h2>
    <el-form :inline="true" style="margin-bottom:16px">
      <el-form-item label="用户ID"><el-input-number v-model="query.userId" :controls="false" /></el-form-item>
      <el-form-item label="动作">
        <el-select v-model="query.action" clearable style="width:180px">
          <el-option v-for="a in actions" :key="a" :label="a" :value="a" />
        </el-select>
      </el-form-item>
      <el-form-item label="对象类型"><el-input v-model="query.entityType" /></el-form-item>
      <el-form-item label="开始"><el-date-picker v-model="query.startDate" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item label="结束"><el-date-picker v-model="query.endDate" value-format="YYYY-MM-DD" /></el-form-item>
      <el-form-item><el-button type="primary" @click="fetchLogs">查询</el-button></el-form-item>
    </el-form>

    <el-table :data="logs" stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" label="操作人" width="120" />
      <el-table-column prop="action" label="动作" width="160" />
      <el-table-column prop="entityType" label="对象类型" width="120" />
      <el-table-column prop="entityId" label="对象ID" width="80" />
      <el-table-column prop="details" label="详情" show-overflow-tooltip />
      <el-table-column prop="ipAddress" label="IP" width="120" />
      <el-table-column label="时间" width="180"><template #default="{row}">{{ row.createdAt?.slice(0,19)?.replace('T',' ') }}</template></el-table-column>
    </el-table>

    <el-pagination v-model:current-page="query.page" :page-size="query.size" :total="total" layout="prev,pager,next"
      @current-change="fetchLogs" style="margin-top:16px" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '../api/request'

const logs = ref<any[]>([])
const actions = ref<string[]>([])
const total = ref(0)
const loading = ref(false)
const query = ref({ userId: undefined, action: '', entityType: '', startDate: '', endDate: '', page: 1, size: 20 })

onMounted(async () => {
  const a: any = await api.get('/audit-logs/actions')
  actions.value = a.data
  fetchLogs()
})

async function fetchLogs() {
  loading.value = true
  const params = { ...query.value, page: query.value.page - 1 }
  const res: any = await api.get('/audit-logs', { params })
  logs.value = res.data.content
  total.value = res.data.totalElements
  loading.value = false
}
</script>
