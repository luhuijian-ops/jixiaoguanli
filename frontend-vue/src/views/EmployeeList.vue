<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>员工管理</h2>
      <el-button type="primary" @click="openDialog()">添加员工</el-button>
    </div>
    <el-table :data="employees" v-loading="loading" stripe>
      <el-table-column prop="employeeNo" label="工号" width="100" />
      <el-table-column label="姓名" width="100"><template #default="{row}">{{ row.user?.name }}</template></el-table-column>
      <el-table-column label="邮箱" width="180"><template #default="{row}">{{ row.user?.email }}</template></el-table-column>
      <el-table-column label="部门" width="120"><template #default="{row}">{{ row.department?.name || '-' }}</template></el-table-column>
      <el-table-column prop="position" label="职位" width="140" />
      <el-table-column prop="level" label="职级" width="80" />
      <el-table-column label="状态" width="80"><template #default="{row}"><el-tag :type="row.user?.isActive ? 'success' : 'danger'">{{ row.user?.isActive ? '在职' : '离职' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="150">
        <template #default="{row}">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-popconfirm title="确定删除?" @confirm="handleDelete(row.id)"><template #reference><el-button link type="danger">删除</el-button></template></el-popconfirm>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" @current-change="fetchData" layout="prev,pager,next" style="margin-top:16px" />

    <el-dialog :title="editing ? '编辑员工' : '添加员工'" v-model="dialogVisible" width="600">
      <el-form :model="form" label-width="80">
        <template v-if="!editing">
          <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
          <el-form-item label="密码"><el-input v-model="form.password" type="password" /></el-form-item>
        </template>
        <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="工号"><el-input v-model="form.employeeNo" :disabled="!!editing" /></el-form-item>
        <el-form-item label="部门">
          <el-select v-model="form.departmentId" clearable><el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" /></el-select>
        </el-form-item>
        <el-form-item label="职位"><el-input v-model="form.position" /></el-form-item>
        <el-form-item label="职级"><el-input v-model="form.level" placeholder="如 P5, M3" /></el-form-item>
        <el-form-item label="潜力分"><el-input-number v-model="form.potentialScore" :min="0" :max="100" style="width:100%" /></el-form-item>
        <el-form-item label="入职日期"><el-date-picker v-model="form.entryDate" style="width:100%" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const employees = ref<any[]>([])
const departments = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const editing = ref<any>(null)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const form = ref<any>({})

async function fetchData() {
  loading.value = true
  const res: any = await api.get('/employees', { params: { page: page.value, pageSize: pageSize.value } })
  employees.value = res.data.list
  total.value = res.data.total
  loading.value = false
}

async function fetchDepts() {
  const res: any = await api.get('/departments')
  departments.value = res.data
}

onMounted(() => { fetchData(); fetchDepts() })

function openDialog(row?: any) {
  editing.value = row || null
  form.value = row ? { ...row, entryDate: row.entryDate?.slice(0,10) } : {}
  dialogVisible.value = true
}

async function submit() {
  const data = { ...form.value, entryDate: form.value.entryDate ? new Date(form.value.entryDate).toISOString().slice(0,10) : undefined }
  if (editing.value) {
    await api.put(`/employees/${editing.value.id}`, data)
    ElMessage.success('更新成功')
  } else {
    await api.post('/employees', data)
    ElMessage.success('创建成功')
  }
  dialogVisible.value = false
  fetchData()
}

async function handleDelete(id: number) {
  await api.delete(`/employees/${id}`)
  ElMessage.success('删除成功')
  fetchData()
}
</script>
