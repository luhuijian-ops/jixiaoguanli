<template>
  <div>
    <div style="display:flex;justify-content:space-between;margin-bottom:16px">
      <h2>流程定义配置</h2>
      <el-button type="primary" @click="openDialog()">新增流程定义</el-button>
    </div>

    <el-table :data="definitions" v-loading="loading" stripe>
      <el-table-column prop="workflowType" label="流程类型" width="140" />
      <el-table-column prop="name" label="名称" width="160" />
      <el-table-column prop="description" label="说明" show-overflow-tooltip />
      <el-table-column label="状态" width="90"><template #default="{row}"><el-tag :type="row.active ? 'success' : 'info'">{{ row.active ? '启用' : '停用' }}</el-tag></template></el-table-column>
      <el-table-column label="节点数" width="90"><template #default="{row}">{{ row.nodes?.length || 0 }}</template></el-table-column>
      <el-table-column label="操作" width="150">
        <template #default="{row}">
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-popconfirm title="确定删除?" @confirm="handleDelete(row.id)">
            <template #reference><el-button link type="danger">删除</el-button></template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="editing ? '编辑流程定义' : '新增流程定义'" v-model="dialogVisible" width="800">
      <el-form :model="form" label-width="100">
        <el-form-item label="流程类型">
          <el-select v-model="form.workflowType" style="width:100%">
            <el-option label="结果发布审批" value="RESULT_PUBLISH" />
            <el-option label="目标变更审批" value="GOAL_CHANGE" />
            <el-option label="目标确认审批" value="GOAL_CONFIRM" />
            <el-option label="申诉审批" value="APPEAL" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.active" /></el-form-item>
      </el-form>

      <div style="display:flex;justify-content:space-between;align-items:center;margin:16px 0 8px">
        <b>审批节点</b>
        <el-button size="small" @click="addNode">添加节点</el-button>
      </div>
      <el-table :data="form.nodes" border size="small">
        <el-table-column label="顺序" width="80"><template #default="{row}"><el-input-number v-model="row.sequence" :min="1" size="small" style="width:60px" /></template></el-table-column>
        <el-table-column label="节点编码" width="140"><template #default="{row}"><el-input v-model="row.nodeKey" size="small" /></template></el-table-column>
        <el-table-column label="节点名称" width="140"><template #default="{row}"><el-input v-model="row.nodeName" size="small" /></template></el-table-column>
        <el-table-column label="审批人类型" width="130">
          <template #default="{row}">
            <el-select v-model="row.assigneeType" size="small" style="width:120px">
              <el-option label="指定用户" value="USER" />
              <el-option label="角色" value="ROLE" />
              <el-option label="关系" value="RELATIONSHIP" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="审批人值" min-width="140">
          <template #default="{row}">
            <el-select v-if="row.assigneeType === 'ROLE'" v-model="row.assigneeValue" size="small" style="width:130px">
              <el-option label="HR" value="HR" />
              <el-option label="ADMIN" value="ADMIN" />
              <el-option label="MANAGER" value="MANAGER" />
            </el-select>
            <el-select v-else-if="row.assigneeType === 'RELATIONSHIP'" v-model="row.assigneeValue" size="small" style="width:140px">
              <el-option label="直接上级" value="DIRECT_MANAGER" />
              <el-option label="部门经理" value="DEPT_MANAGER" />
              <el-option label="副总" value="VP" />
            </el-select>
            <el-input v-else v-model="row.assigneeValue" size="small" placeholder="用户ID" />
          </template>
        </el-table-column>
        <el-table-column label="允许驳回" width="90"><template #default="{row}"><el-checkbox v-model="row.allowReject" /></template></el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ $index }">
            <el-button link type="danger" size="small" @click="removeNode($index)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/request'

interface WorkflowNode {
  id?: number
  nodeKey: string
  nodeName: string
  sequence: number
  assigneeType: 'USER' | 'ROLE' | 'RELATIONSHIP'
  assigneeValue: string
  requiredApprovals?: number
  allowReject?: boolean
}

interface WorkflowDefinition {
  id?: number
  workflowType: string
  name: string
  description?: string
  active: boolean
  nodes?: WorkflowNode[]
}

const definitions = ref<WorkflowDefinition[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const editing = ref<WorkflowDefinition | null>(null)
const form = ref<WorkflowDefinition & { nodes: WorkflowNode[] }>({
  workflowType: 'RESULT_PUBLISH',
  name: '',
  description: '',
  active: true,
  nodes: []
})

onMounted(() => fetchDefinitions())

async function fetchDefinitions() {
  loading.value = true
  try {
    const res: { success: boolean; data?: WorkflowDefinition[]; error?: string } = await api.get('/workflow-definitions')
    if (res.success && res.data) definitions.value = res.data
    else ElMessage.error(res.error || '加载失败')
  } catch (e: any) {
    ElMessage.error(e?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function openDialog(row?: WorkflowDefinition) {
  editing.value = row || null
  if (row) {
    form.value = {
      workflowType: row.workflowType,
      name: row.name,
      description: row.description || '',
      active: row.active,
      nodes: (row.nodes || []).map((n: WorkflowNode) => ({ ...n, allowReject: n.allowReject !== false }))
    }
  } else {
    form.value = {
      workflowType: 'RESULT_PUBLISH',
      name: '',
      description: '',
      active: true,
      nodes: []
    }
  }
  dialogVisible.value = true
}

function addNode() {
  form.value.nodes.push({
    nodeKey: '',
    nodeName: '',
    sequence: form.value.nodes.length + 1,
    assigneeType: 'RELATIONSHIP',
    assigneeValue: 'DIRECT_MANAGER',
    allowReject: true
  })
}

function removeNode(index: number) {
  form.value.nodes.splice(index, 1)
}

async function submit() {
  if (!form.value.name || !form.value.workflowType) {
    ElMessage.error('请填写流程类型和名称')
    return
  }
  if (!form.value.nodes || form.value.nodes.length === 0) {
    ElMessage.error('请至少配置一个审批节点')
    return
  }
  try {
    const payload = { ...form.value }
    const res: { success: boolean; error?: string } = editing.value
      ? await api.put(`/workflow-definitions/${editing.value.id}`, payload)
      : await api.post('/workflow-definitions', payload)
    if (res.success) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchDefinitions()
    } else {
      ElMessage.error(res.error || '保存失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  }
}

async function handleDelete(id: number) {
  try {
    const res: { success: boolean; error?: string } = await api.delete(`/workflow-definitions/${id}`)
    if (res.success) {
      ElMessage.success('删除成功')
      fetchDefinitions()
    } else {
      ElMessage.error(res.error || '删除失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.message || '删除失败')
  }
}
</script>
