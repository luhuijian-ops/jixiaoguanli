<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>指标库</h2>
      <el-button type="primary" @click="dialogVisible = true">新增指标</el-button>
    </div>
    <el-table :data="templates" stripe>
      <el-table-column prop="name" label="指标名称" width="200" />
      <el-table-column prop="category" label="分类" width="120" />
      <el-table-column prop="description" label="说明" show-overflow-tooltip />
      <el-table-column prop="defaultWeight" label="默认权重" width="100" />
      <el-table-column prop="unit" label="单位" width="100" />
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-popconfirm title="确定删除?" @confirm="handleDelete(row.id)">
            <template #reference><el-button link type="danger">删除</el-button></template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="新增指标模板" v-model="dialogVisible" width="500">
      <el-form :model="form">
        <el-form-item label="指标名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="分类"><el-input v-model="form.category" placeholder="如：技术、销售、管理" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" /></el-form-item>
        <el-form-item label="默认权重"><el-input-number v-model="form.defaultWeight" :min="0" :max="100" /></el-form-item>
        <el-form-item label="单位"><el-input v-model="form.unit" placeholder="如：%、个、万元" /></el-form-item>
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

const templates = ref<any[]>([])
const dialogVisible = ref(false)
const form = ref<any>({})

async function fetchData() {
  try {
    const res: any = await api.get('/kpi-templates')
    if (res.success) {
      templates.value = res.data
    } else {
      ElMessage.error(res.error || '加载失败')
    }
  } catch (e: any) {
    // api interceptor already shows HTTP errors; do nothing
  }
}

onMounted(fetchData)

async function submit() {
  try {
    const res: any = await api.post('/kpi-templates', form.value)
    if (res.success) {
      ElMessage.success('创建成功')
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
    const res: any = await api.delete(`/kpi-templates/${id}`)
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
</script>
