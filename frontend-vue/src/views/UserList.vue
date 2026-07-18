<template>
  <div>
    <h2 style="margin-bottom:16px">用户管理</h2>

    <!-- 工具栏 -->
    <div style="margin-bottom:16px;display:flex;gap:12px;align-items:center;flex-wrap:wrap;">
      <el-input v-model="keyword" placeholder="邮箱 / 姓名" clearable style="width:240px" @keyup.enter="fetchList" />
      <el-select v-model="roleFilter" placeholder="角色(全部)" clearable style="width:140px" @change="fetchList">
        <el-option v-for="r in ROLES" :key="r" :label="r" :value="r" />
      </el-select>
      <el-button type="primary" @click="fetchList">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <div style="flex:1"></div>
      <el-button v-if="canEdit" type="primary" @click="openUpsert()">新增用户</el-button>
    </div>

    <!-- 表格 -->
    <el-table :data="users" v-loading="loading" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="email" label="邮箱" min-width="200" />
      <el-table-column prop="name" label="姓名" min-width="120" />
      <el-table-column label="角色" width="120">
        <template #default="{ row }">
          <el-tag :type="roleTagType(row.role)">{{ row.role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-switch
            v-if="canEdit && row.id !== auth.user?.id"
            :model-value="row.isActive"
            @change="toggleActive(row)"
            active-text="启用"
            inactive-text="禁用" />
          <el-tag v-else :type="row.isActive ? 'success' : 'info'">
            {{ row.isActive ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template #default="{ row }">
          {{ row.createdAt ? row.createdAt.slice(0,16).replace('T',' ') : '-' }}
        </template>
      </el-table-column>
      <el-table-column v-if="canEdit" label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openUpsert(row)">编辑</el-button>
          <el-button link type="warning" @click="openResetPwd(row)">重置密码</el-button>
          <el-popconfirm
            :title="`确定删除用户「${row.name}」?`"
            @confirm="remove(row)">
            <template #reference>
              <el-button link type="danger" :disabled="row.id === auth.user?.id">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="page"
      :page-size="pageSize"
      :total="total"
      @current-change="fetchList"
      layout="prev, pager, next, total"
      style="margin-top:16px" />

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="editing ? '编辑用户' : '新增用户'" v-model="upsertVisible" width="500px" :close-on-click-modal="false">
      <el-form :model="form" label-width="80px">
        <el-form-item label="邮箱" required>
          <el-input v-model="form.email" placeholder="例如:user@company.com" />
        </el-form-item>
        <el-form-item label="姓名" required>
          <el-input v-model="form.name" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.role" placeholder="请选择角色" style="width:100%">
            <el-option v-for="r in ROLES" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="头像">
          <el-input v-model="form.avatar" placeholder="头像 URL(可选)" />
        </el-form-item>
        <el-form-item v-if="!editing" label="密码" required>
          <el-input v-model="form.password" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="upsertVisible = false">取消</el-button>
        <el-button type="primary" @click="submitUpsert">保存</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码弹窗 -->
    <el-dialog v-model="pwdVisible" title="重置密码" width="420px" :close-on-click-modal="false">
      <el-form :model="pwdForm" label-width="100px">
        <el-form-item label="用户">
          <span>{{ pwdTarget?.name }} ({{ pwdTarget?.email }})</span>
        </el-form-item>
        <el-form-item label="新密码" required>
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="确认密码" required>
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdVisible = false">取消</el-button>
        <el-button type="primary" @click="submitResetPwd">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const isAdminOrHr = computed(() => auth.user?.role === 'ADMIN' || auth.user?.role === 'HR')
const canEdit = isAdminOrHr

const ROLES = ['ADMIN', 'HR', 'MANAGER', 'EMPLOYEE']

const users = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const keyword = ref('')
const roleFilter = ref<string>('')

async function fetchList() {
  loading.value = true
  try {
    const params: any = { page: page.value, pageSize: pageSize.value }
    if (keyword.value && keyword.value.trim()) params.keyword = keyword.value.trim()
    if (roleFilter.value) params.role = roleFilter.value
    const res: any = await api.get('/users', { params })
    if (res.success) {
      users.value = res.data?.list || res.list || []
      total.value = res.data?.total ?? res.total ?? 0
    } else {
      ElMessage.error(res.error || '加载失败')
    }
  } finally {
    loading.value = false
  }
}

function resetSearch() {
  keyword.value = ''
  roleFilter.value = ''
  page.value = 1
  fetchList()
}

function roleTagType(role: string) {
  if (role === 'ADMIN') return 'danger'
  if (role === 'HR') return 'warning'
  if (role === 'MANAGER') return 'success'
  return 'info'
}

// ===== 新增/编辑 =====
const upsertVisible = ref(false)
const editing = ref<any>(null)
const form = ref<any>({ email: '', name: '', role: 'EMPLOYEE', password: '', avatar: '' })

function openUpsert(row?: any) {
  if (row) {
    editing.value = row
    form.value = { email: row.email, name: row.name, role: row.role, avatar: row.avatar || '' }
  } else {
    editing.value = null
    form.value = { email: '', name: '', role: 'EMPLOYEE', password: '', avatar: '' }
  }
  upsertVisible.value = true
}

async function submitUpsert() {
  if (!form.value.email || !form.value.email.includes('@')) {
    ElMessage.error('请输入有效邮箱')
    return
  }
  if (!form.value.name || !form.value.name.trim()) {
    ElMessage.error('请输入姓名')
    return
  }
  if (!editing.value && (!form.value.password || form.value.password.length < 6)) {
    ElMessage.error('密码至少 6 位')
    return
  }
  try {
    let res: any
    if (editing.value) {
      const payload: any = {
        email: form.value.email.trim(),
        name: form.value.name.trim(),
        role: form.value.role,
        avatar: form.value.avatar || ''
      }
      res = await api.put(`/users/${editing.value.id}`, payload)
    } else {
      const payload: any = {
        email: form.value.email.trim(),
        name: form.value.name.trim(),
        role: form.value.role,
        password: form.value.password,
        avatar: form.value.avatar || ''
      }
      res = await api.post('/users', payload)
    }
    if (res.success) {
      ElMessage.success(editing.value ? '更新成功' : '创建成功')
      upsertVisible.value = false
      fetchList()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function remove(row: any) {
  if (row.id === auth.user?.id) {
    ElMessage.error('不能删除自己')
    return
  }
  try {
    const res: any = await api.delete(`/users/${row.id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchList()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function toggleActive(row: any) {
  try {
    const res: any = await api.put(`/users/${row.id}/toggle-active`)
    if (res.success) {
      row.isActive = res.data?.isActive ?? res.isActive
      ElMessage.success(row.isActive ? '已启用' : '已禁用')
    } else {
      ElMessage.error(res.error || '状态切换失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

// ===== 重置密码 =====
const pwdVisible = ref(false)
const pwdTarget = ref<any>(null)
const pwdForm = ref({ newPassword: '', confirmPassword: '' })

function openResetPwd(row: any) {
  pwdTarget.value = row
  pwdForm.value = { newPassword: '', confirmPassword: '' }
  pwdVisible.value = true
}

async function submitResetPwd() {
  if (!pwdForm.value.newPassword || pwdForm.value.newPassword.length < 6) {
    ElMessage.error('新密码至少 6 位')
    return
  }
  if (pwdForm.value.newPassword !== pwdForm.value.confirmPassword) {
    ElMessage.error('两次输入的密码不一致')
    return
  }
  try {
    const res: any = await api.put(`/users/${pwdTarget.value.id}/password`, { newPassword: pwdForm.value.newPassword })
    if (res.success) {
      ElMessage.success('密码已重置')
      pwdVisible.value = false
    } else {
      ElMessage.error(res.error || '重置失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(fetchList)
</script>
