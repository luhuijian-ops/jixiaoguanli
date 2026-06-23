<template>
  <div>
    <h2 style="margin-bottom:16px">绩效结果校准</h2>
    <div style="margin-bottom:16px">
      <el-select v-model="selectedCycle" placeholder="选择考核周期" clearable style="width:220px;margin-right:8px">
        <el-option v-for="c in cycles" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-button type="primary" @click="check">校验分布</el-button>
    </div>

    <el-table :data="checkResult" stripe v-loading="loading">
      <el-table-column prop="grade" label="等级" width="80" />
      <el-table-column prop="actualCount" label="实际人数" width="100" />
      <el-table-column prop="actualPercent" label="实际占比(%)" width="120" />
      <el-table-column label="上限(%)" width="100"><template #default="{row}">{{ row.expectedMax ?? '-' }}</template></el-table-column>
      <el-table-column label="下限(%)" width="100"><template #default="{row}">{{ row.expectedMin ?? '-' }}</template></el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{row}">
          <el-tag :type="row.violation ? 'danger' : 'success'">{{ row.violation ? '违规' : '符合' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="说明" />
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import api from '../api/request'

const cycles = ref<any[]>([])
const selectedCycle = ref<number | undefined>()
const checkResult = ref<any[]>([])
const loading = ref(false)

onMounted(async () => {
  const c: any = await api.get('/cycles')
  cycles.value = c.data
})

async function check() {
  loading.value = true
  const res: any = await api.get('/results/distribution-check', { params: { cycleId: selectedCycle.value } })
  checkResult.value = res.data
  loading.value = false
}
</script>
