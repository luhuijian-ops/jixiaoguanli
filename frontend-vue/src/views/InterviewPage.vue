<template>
  <div>
    <h2 style="margin-bottom:16px">绩效面谈</h2>
    <el-button v-if="canManage" type="primary" @click="openCreateDialog" style="margin-bottom:16px">新增面谈</el-button>

    <el-table :data="interviews" stripe v-loading="loading">
      <el-table-column label="被面谈人" width="120"><template #default="{row}">{{ row.employee?.user?.name }}</template></el-table-column>
      <el-table-column label="考核周期" width="160"><template #default="{row}">{{ row.cycle?.name }}</template></el-table-column>
      <el-table-column label="面谈时间" width="160"><template #default="{row}">{{ row.interviewTime?.slice(0,19)?.replace('T',' ') }}</template></el-table-column>
      <el-table-column prop="location" label="地点/方式" width="120" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="row.status === 'SIGNED' ? 'success' : row.status === 'COMPLETED' ? 'primary' : 'info'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{row}">
          <el-button link @click="openDetail(row)">查看</el-button>
          <el-button v-if="canManage" link @click="openEditDialog(row)">编辑</el-button>
          <el-button v-if="isSelf(row) && row.status !== 'SIGNED'" link type="success" @click="openSignDialog(row)">签字</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="面谈详情" v-model="detailVisible" width="600">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="面谈内容">{{ current.content }}</el-descriptions-item>
        <el-descriptions-item label="改进建议">{{ current.improvements }}</el-descriptions-item>
        <el-descriptions-item label="员工签字">{{ current.employeeSignature || '未签字' }}</el-descriptions-item>
        <el-descriptions-item label="签字时间">{{ current.signatureTime?.slice(0,19)?.replace('T',' ') }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog :title="isEdit ? '编辑面谈' : '新增面谈'" v-model="dialogVisible" width="600">
      <el-form :model="form">
        <el-form-item label="结果ID"><el-input-number v-model="form.resultId" style="width:100%" /></el-form-item>
        <el-form-item label="面谈时间"><el-date-picker v-model="form.interviewTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="地点/方式"><el-input v-model="form.location" /></el-form-item>
        <el-form-item label="面谈内容"><el-input v-model="form.content" type="textarea" /></el-form-item>
        <el-form-item label="改进建议"><el-input v-model="form.improvements" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog title="员工签字确认" v-model="signVisible" width="400">
      <p>请输入您的姓名作为电子签字确认：</p>
      <el-input v-model="signature" placeholder="请输入姓名" />
      <template #footer>
        <el-button @click="signVisible = false">取消</el-button>
        <el-button type="primary" @click="submitSign">确认签字</el-button>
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
const interviews = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const detailVisible = ref(false)
const signVisible = ref(false)
const isEdit = ref(false)
const current = ref<any>({})
const form = ref<any>({})
const signature = ref('')

const canManage = computed(() => ['ADMIN', 'HR', 'MANAGER'].includes(auth.user?.role || ''))

function isSelf(row: any) {
  return auth.user?.id === row.employee?.user?.id
}

async function fetchData() {
  loading.value = true
  try {
    const res: any = await api.get('/interviews')
    if (res.success) {
      interviews.value = res.data
    } else {
      ElMessage.error(res.error || '加载失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    loading.value = false
  }
}

onMounted(fetchData)

function openCreateDialog() {
  isEdit.value = false
  form.value = {}
  dialogVisible.value = true
}

function openEditDialog(row: any) {
  isEdit.value = true
  current.value = row
  form.value = { ...row }
  dialogVisible.value = true
}

function openDetail(row: any) {
  current.value = row
  detailVisible.value = true
}

function openSignDialog(row: any) {
  current.value = row
  signature.value = ''
  signVisible.value = true
}

async function submit() {
  try {
    const res: any = isEdit.value
      ? await api.put(`/interviews/${current.value.id}`, form.value)
      : await api.post('/interviews', form.value)
    if (res.success) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchData()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function submitSign() {
  if (!signature.value) {
    ElMessage.error('请输入姓名')
    return
  }
  try {
    const res: any = await api.post(`/interviews/${current.value.id}/sign`, { signature: signature.value })
    if (res.success) {
      ElMessage.success('签字确认成功')
      signVisible.value = false
      fetchData()
    } else {
      ElMessage.error(res.error || '操作失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
