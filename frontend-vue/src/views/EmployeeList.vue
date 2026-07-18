<template>
  <div>
    <h2 style="margin-bottom:16px">员工与部门管理</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="员工管理" name="employees">
        <div style="display:flex;justify-content:flex-end;margin-bottom:16px">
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
      <el-table-column label="操作" width="220">
        <template #default="{row}">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="primary" @click="goCustomGoals(row)">自定义指标</el-button>
          <el-popconfirm title="确定删除?" @confirm="handleDelete(row.id)"><template #reference><el-button link type="danger">删除</el-button></template></el-popconfirm>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" @current-change="fetchData" layout="prev,pager,next" style="margin-top:16px" />

    <el-dialog :title="editing ? '编辑员工' : '添加员工'" v-model="dialogVisible" width="600">
      <el-form :model="form" label-width="80">
        <template v-if="!editing">
          <el-form-item label="邮箱 *" :required="true"><el-input v-model="form.email" /></el-form-item>
          <el-form-item label="密码 *" :required="true"><el-input v-model="form.password" type="password" /></el-form-item>
        </template>
        <el-form-item label="姓名 *" :required="true"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="工号 *" :required="true"><el-input v-model="form.employeeNo" :disabled="!!editing" /></el-form-item>
        <el-form-item label="部门">
          <el-select v-model="form.departmentId" clearable><el-option v-for="d in departments" :key="d.id" :label="d.name" :value="d.id" /></el-select>
        </el-form-item>
        <el-form-item label="职位 *" :required="true"><el-input v-model="form.position" /></el-form-item>
        <el-form-item label="职级 *" :required="true"><el-input v-model="form.level" placeholder="如 P5, M3" /></el-form-item>
        <el-form-item label="潜力分"><el-input-number v-model="form.potentialScore" :min="0" :max="100" style="width:100%" /></el-form-item>
        <el-form-item label="入职日期 *" :required="true"><el-date-picker v-model="form.entryDate" style="width:100%" /></el-form-item>
        <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>
      </el-tab-pane>

      <!-- 部门管理 Tab -->
      <el-tab-pane label="部门管理" name="departments">
        <div style="display:flex;justify-content:flex-end;margin-bottom:16px">
          <el-button type="primary" @click="openDeptDialog()">添加部门</el-button>
        </div>
        <el-table :data="departments" v-loading="deptLoading" stripe>
          <el-table-column prop="id" label="ID" width="80" />
          <el-table-column prop="name" label="部门名称" min-width="140" />
          <el-table-column label="负责人" width="140">
            <template #default="{row}">{{ row.manager?.user?.name || '-' }}</template>
          </el-table-column>
          <el-table-column prop="description" label="描述" show-overflow-tooltip />
          <el-table-column prop="createdAt" label="创建时间" width="170">
            <template #default="{row}">{{ row.createdAt ? row.createdAt.slice(0,16).replace('T',' ') : '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{row}">
              <el-button link type="primary" @click="openDeptDialog(row)">编辑</el-button>
              <el-popconfirm title="确定删除该部门?该操作不可恢复" @confirm="handleDeleteDept(row.id)">
                <template #reference><el-button link type="danger">删除</el-button></template>
              </el-popconfirm>
            </template>
          </el-table-column>
        </el-table>

        <el-dialog :title="deptEditing ? '编辑部门' : '添加部门'" v-model="deptDialogVisible" width="500">
          <el-form :model="deptForm" label-width="90">
            <el-form-item label="部门名称" required>
              <el-input v-model="deptForm.name" placeholder="如:技术研发部" maxlength="50" show-word-limit />
            </el-form-item>
            <el-form-item label="负责人">
              <el-select v-model="deptForm.managerId" clearable filterable placeholder="选择负责人员工(可选)">
                <el-option
                  v-for="e in employees"
                  :key="e.id"
                  :label="(e.user?.name || '-') + ' (' + e.employeeNo + ')'"
                  :value="e.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="描述">
              <el-input v-model="deptForm.description" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="部门职责描述" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="deptDialogVisible = false">取消</el-button>
            <el-button type="primary" @click="submitDept">确定</el-button>
          </template>
        </el-dialog>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const router = useRouter()

const employees = ref<any[]>([])
const departments = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const editing = ref<any>(null)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const form = ref<any>({})

// 部门管理 Tab 状态
const activeTab = ref('employees')
const deptLoading = ref(false)
const deptDialogVisible = ref(false)
const deptEditing = ref<any>(null)
const deptForm = ref<any>({ name: '', managerId: null, description: '' })

async function fetchData() {
  loading.value = true
  try {
    const res: any = await api.get('/employees', { params: { page: page.value, pageSize: pageSize.value } })
    if (res.success) {
      employees.value = res.data.list
      total.value = res.data.total
    } else {
      ElMessage.error(res.error || '加载员工列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    loading.value = false
  }
}

async function fetchDepts() {
  try {
    const res: any = await api.get('/departments')
    if (res.success) {
      departments.value = res.data
    } else {
      ElMessage.error(res.error || '加载部门列表失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(() => { fetchData(); fetchDepts() })

function openDialog(row?: any) {
  editing.value = row || null
  form.value = row ? { ...row, entryDate: row.entryDate?.slice(0,10) } : {}
  dialogVisible.value = true
}

function goCustomGoals(row: any) {
  router.push({ path: '/performance', query: { tab: 'goals', employeeId: row.id } })
}

async function submit() {
  const data = { ...form.value, entryDate: form.value.entryDate ? new Date(form.value.entryDate).toISOString().slice(0,10) : undefined }
  try {
    let res: any
    if (editing.value) {
      res = await api.put(`/employees/${editing.value.id}`, data)
    } else {
      res = await api.post('/employees', data)
    }
    if (res.success) {
      ElMessage.success(editing.value ? '更新成功' : '创建成功')
      dialogVisible.value = false
      form.value = {}
      fetchData()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function handleDelete(id: number) {
  try {
    const res: any = await api.delete(`/employees/${id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchData()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

// ===== 部门管理 Tab 函数 =====
function openDeptDialog(row?: any) {
  deptEditing.value = row || null
  deptForm.value = row
    ? { name: row.name, managerId: row.managerId ?? null, description: row.description ?? '' }
    : { name: '', managerId: null, description: '' }
  deptDialogVisible.value = true
}

async function submitDept() {
  if (!deptForm.value.name || !deptForm.value.name.trim()) {
    ElMessage.error('请填写部门名称')
    return
  }
  const payload = {
    name: deptForm.value.name.trim(),
    managerId: deptForm.value.managerId || null,
    description: deptForm.value.description || ''
  }
  try {
    let res: any
    if (deptEditing.value) {
      res = await api.put(`/departments/${deptEditing.value.id}`, payload)
    } else {
      res = await api.post('/departments', payload)
    }
    if (res.success) {
      ElMessage.success(deptEditing.value ? '更新成功' : '创建成功')
      deptDialogVisible.value = false
      deptForm.value = { name: '', managerId: null, description: '' }
      await fetchDepts()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function handleDeleteDept(id: number) {
  try {
    const res: any = await api.delete(`/departments/${id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      await fetchDepts()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
