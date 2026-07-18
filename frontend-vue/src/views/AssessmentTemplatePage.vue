<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>考核模板管理</h2>
      <div>
        <el-button @click="applyDialogVisible = true">应用到周期</el-button>
        <el-button @click="generateDialogVisible = true">生成目标</el-button>
        <el-button type="primary" @click="openCreateDialog">新增模板</el-button>
      </div>
    </div>

    <el-table :data="templates" stripe v-loading="loading">
      <el-table-column prop="name" label="模板名称" width="180" />
      <el-table-column prop="applicablePosition" label="适用岗位" width="120" />
      <el-table-column prop="description" label="说明" show-overflow-tooltip />
      <el-table-column label="指标数" width="90">
        <template #default="{row}">{{ row.items?.length || 0 }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90" />
      <el-table-column label="操作" width="180">
        <template #default="{row}">
          <el-button link type="primary" @click="openViewDialog(row)">查看指标</el-button>
          <el-popconfirm title="确定删除?" @confirm="handleDelete(row.id)">
            <template #reference><el-button link type="danger">删除</el-button></template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑模板 -->
    <el-dialog :title="editing ? '编辑模板' : '新增模板'" v-model="dialogVisible" width="700">
      <el-form :model="form" label-width="90">
        <el-form-item label="模板名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="适用岗位">
          <el-select v-model="form.applicablePosition" placeholder="请选择岗位" style="width:100%">
            <el-option label="技术" value="TECH" />
            <el-option label="销售" value="SALES" />
            <el-option label="管理" value="MANAGEMENT" />
          </el-select>
        </el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width:100%">
            <el-option label="启用" value="ACTIVE" />
            <el-option label="停用" value="INACTIVE" />
          </el-select>
        </el-form-item>
      </el-form>

      <div style="display:flex;justify-content:space-between;align-items:center;margin:16px 0 8px">
        <b>指标项</b>
        <el-button size="small" @click="addItem">添加指标</el-button>
      </div>
      <el-table :data="form.items" border size="small">
        <el-table-column label="名称" width="140">
          <template #default="{row}"><el-input v-model="row.name" size="small" /></template>
        </el-table-column>
        <el-table-column label="说明" min-width="140">
          <template #default="{row}"><el-input v-model="row.description" size="small" /></template>
        </el-table-column>
        <el-table-column label="权重" width="110">
          <template #default="{row}"><el-input-number v-model="row.weight" :min="0" :max="100" :step="5" size="small" style="width:95px" /></template>
        </el-table-column>
        <el-table-column label="单位" width="100">
          <template #default="{row}"><el-input v-model="row.unit" size="small" /></template>
        </el-table-column>
        <el-table-column label="目标值" width="120">
          <template #default="{row}"><el-input v-model="row.targetValue" size="small" /></template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="removeItem($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 查看指标 -->
    <el-dialog title="模板指标" v-model="viewDialogVisible" width="600">
      <el-table :data="currentItems" border size="small">
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="description" label="说明" />
        <el-table-column prop="weight" label="权重" />
        <el-table-column prop="unit" label="单位" />
        <el-table-column prop="targetValue" label="目标值" />
      </el-table>
    </el-dialog>

    <!-- 应用到周期 -->
    <el-dialog title="应用模板到周期" v-model="applyDialogVisible" width="500">
      <el-form label-width="100">
        <el-form-item label="考核周期">
          <el-select v-model="applyCycleId" placeholder="选择周期" style="width:100%" @change="fetchCycleTemplates">
            <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <el-table :data="positions" border size="small" v-loading="applyLoading">
        <el-table-column prop="label" label="岗位" width="120" />
        <el-table-column label="选择模板">
          <template #default="{row}">
            <el-select v-model="applyMap[row.value]" placeholder="不绑定" clearable style="width:100%">
              <el-option v-for="t in templatesForPosition(row.value)" :key="t.id" :label="t.name" :value="t.id" />
            </el-select>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="applyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="applyTemplates" :disabled="!applyCycleId">应用</el-button>
      </template>
    </el-dialog>

    <!-- 生成目标 -->
    <el-dialog title="根据模板生成目标" v-model="generateDialogVisible" width="400">
      <el-form label-width="100">
        <el-form-item label="考核周期">
          <el-select v-model="generateCycleId" placeholder="选择周期" style="width:100%">
            <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="generateGoals" :disabled="!generateCycleId">生成</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

const templates = ref<any[]>([])
const cycles = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const viewDialogVisible = ref(false)
const applyDialogVisible = ref(false)
const generateDialogVisible = ref(false)
const editing = ref<any>(null)
const currentItems = ref<any[]>([])
const applyCycleId = ref<number | undefined>(undefined)
const generateCycleId = ref<number | undefined>(undefined)
const applyLoading = ref(false)
const applyMap = ref<Record<string, number | undefined>>({})

const positions = [
  { label: '技术', value: 'TECH' },
  { label: '销售', value: 'SALES' },
  { label: '管理', value: 'MANAGEMENT' }
]

const form = ref<any>({
  name: '',
  applicablePosition: '',
  description: '',
  status: 'ACTIVE',
  items: []
})

onMounted(() => {
  fetchTemplates()
  fetchCycles()
})

async function fetchTemplates() {
  loading.value = true
  try {
    const res: any = await api.get('/assessment-templates')
    if (res.success) {
      templates.value = res.data || []
    } else {
      ElMessage.error(res.error || '加载模板失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    loading.value = false
  }
}

async function fetchCycles() {
  try {
    const res: any = await api.get('/cycles')
    if (res.success) {
      cycles.value = res.data || []
    } else {
      ElMessage.error(res.error || '加载周期失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

function templatesForPosition(position: string) {
  return templates.value.filter((t: any) => t.applicablePosition === position)
}

function openCreateDialog() {
  editing.value = null
  form.value = { name: '', applicablePosition: '', description: '', status: 'ACTIVE', items: [] }
  dialogVisible.value = true
}

function openViewDialog(row: any) {
  currentItems.value = row.items || []
  viewDialogVisible.value = true
}

function addItem() {
  form.value.items.push({ name: '', description: '', weight: 10, unit: '', targetValue: '' })
}

function removeItem(index: number) {
  form.value.items.splice(index, 1)
}

async function submit() {
  if (!form.value.name || !form.value.applicablePosition) {
    ElMessage.error('请填写模板名称和适用岗位')
    return
  }
  const totalWeight = (form.value.items || []).reduce((sum: number, it: any) => sum + (Number(it.weight) || 0), 0)
  if (Math.abs(totalWeight - 100) > 0.001) {
    ElMessage.error(`指标权重之和必须等于 100，当前为 ${totalWeight.toFixed(2)}`)
    return
  }
  try {
    const url = editing.value ? `/assessment-templates/${editing.value.id}` : '/assessment-templates'
    const method = editing.value ? 'put' : 'post'
    const res: any = await (api as any)[method](url, form.value)
    if (res.success) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      form.value = {}
      fetchTemplates()
    } else {
      ElMessage.error(res.error || '保存失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function handleDelete(id: number) {
  try {
    const res: any = await api.delete(`/assessment-templates/${id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchTemplates()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function fetchCycleTemplates() {
  if (!applyCycleId.value) return
  applyLoading.value = true
  applyMap.value = {}
  try {
    const res: any = await api.get(`/cycles/${applyCycleId.value}/templates`)
    if (res.success) {
      const list = res.data || []
      for (const ct of list) {
        applyMap.value[ct.position] = ct.templateId
      }
    } else {
      ElMessage.error(res.error || '加载周期模板失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  } finally {
    applyLoading.value = false
  }
}

async function applyTemplates() {
  if (!applyCycleId.value) return
  try {
    const payload: Record<string, number> = {}
    for (const key of Object.keys(applyMap.value)) {
      const val = applyMap.value[key]
      if (val !== undefined && val !== null) {
        payload[key] = val
      }
    }
    const res: any = await api.post(`/cycles/${applyCycleId.value}/apply-templates`, payload)
    if (res.success) {
      ElMessage.success('应用成功')
      applyDialogVisible.value = false
    } else {
      ElMessage.error(res.error || '应用失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

async function generateGoals() {
  if (!generateCycleId.value) return
  try {
    const res: any = await api.post(`/cycles/${generateCycleId.value}/generate-goals`)
    if (res.success) {
      ElMessage.success(res.message || '生成成功')
      generateDialogVisible.value = false
    } else {
      ElMessage.error(res.error || '生成失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}
</script>
