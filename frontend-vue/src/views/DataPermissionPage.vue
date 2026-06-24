<template>
  <div>
    <h2 style="margin-bottom:16px">数据权限配置</h2>

    <el-card>
      <template #header><span>用户数据范围</span></template>
      <el-table :data="permissions" stripe v-loading="loading">
        <el-table-column prop="userName" label="用户" width="150" />
        <el-table-column prop="scope" label="当前范围" width="140">
          <template #default="{row}">
            {{ scopeText(row.scope) }}
          </template>
        </el-table-column>
        <el-table-column label="调整为" min-width="200">
          <template #default="{row}">
            <el-select v-model="row.scope" style="width:180px" @change="save(row)">
              <el-option label="仅自己" value="SELF" />
              <el-option label="下属" value="SUBORDINATES" />
              <el-option label="本部门" value="DEPARTMENT" />
            </el-select>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const permissions = ref<any[]>([])
const loading = ref(false)

function scopeText(scope: string) {
  switch (scope) {
    case 'SELF': return '仅自己'
    case 'SUBORDINATES': return '下属'
    case 'DEPARTMENT': return '本部门'
    default: return scope
  }
}

async function fetchData() {
  loading.value = true
  try {
    const res: any = await api.get('/data-permissions')
    permissions.value = res.data
  } finally {
    loading.value = false
  }
}

async function save(row: any) {
  try {
    await api.post('/data-permissions', { userId: row.userId, scope: row.scope })
    ElMessage.success('保存成功')
  } catch (e) {
    fetchData()
  }
}

onMounted(fetchData)
</script>
