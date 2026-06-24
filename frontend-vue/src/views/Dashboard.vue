<!--
  Dashboard.vue 完整优化说明（按用户四点要求分项标注）

  【一、全局页面底色与布局规范】
    - 背景：已通过 src/styles/global.css 统一为 #f0f3f8 柔和浅灰
    - 标题层级：.page-title 字号 22px / weight 600，与卡片间距 20px
    - 侧边菜单：仅在 global.css 中微调 .el-menu-item hover 柔和背景，未改任何逻辑

  【二、顶部4个统计卡（员工/部门/进行中/已完成）】
    ① 卡片底色：#ffffff 纯白 + border-radius 12px + 0 2px 12px rgba(0,0,0,0.06)
    ② 内容排版：
        - .stat-title 13px 浅灰 #909399（小）
        - .stat-value 30px 加粗 #1f2d3d（大），tabular-nums 等宽数字
        - .stat-sub  12px 极浅灰 #c0c4cc
    ③ 左侧彩色标识条：.stat-bar 5px 宽渐变（蓝/绿/橙/灰，对应四类数据）
    ④ hover 交互：translateY(-2px) + 阴影加深，0.25s 缓动

  【三、图表卡（环形图 / 柱状图）】
    ① 卡片容器：继承 global.css 卡片样式（圆角 12px + 浅阴影 + 充足内边距）
    ② 图表标题：.chart-title 16px / weight 600，与图表间距 24px
    ③ ECharts 美化：
        - 环形图：A→E 五档柔和商务配色（绿/蓝/黄/红/灰）+ 扇区白色间隙
                  + 中心标题「绩效等级」+ 总数（echarts graphic）
                  + 图例圆形 icon + 底部居中
        - 柱状图：上→下柔和蓝色渐变 + 顶部 8px 圆角 + 顶部数值标签
                  + 浅灰虚线网格 #eef0f4 + 隐藏轴线 + 部门名过长时倾斜
    ④ 空白适配：图表容器高度 340px + echarts grid padding，四周留白

  【四、硬性约束遵守】
    ① 侧边菜单：未修改 Layout.vue 任何逻辑
    ② ECharts 数据字段：departmentName / avgScore / grade 名称完全保留
    ③ 数字 / 接口请求：onMounted 内 3 个 API 调用不变
    ④ 未引入新 UI 组件库（仅 Element Plus + vue-echarts）
-->
<template>
  <div>
    <!-- 一-2 页面大标题 -->
    <h2 class="page-title">仪表盘</h2>

    <!-- 二 顶部4个统计卡 -->
    <el-row :gutter="20" style="margin-bottom: 20px">
      <el-col :span="6">
        <div class="stat-card stat-blue">
          <!-- 左侧彩色标识条（浅蓝）-->
          <div class="stat-bar"></div>
          <div class="stat-content">
            <div class="stat-title">员工总数</div>
            <div class="stat-value">{{ stats?.totalEmployees ?? '-' }}</div>
            <div class="stat-sub">当前在职人数</div>
          </div>
          <div class="stat-icon">👥</div>
        </div>
      </el-col>

      <el-col :span="6">
        <div class="stat-card stat-green">
          <div class="stat-bar"></div>
          <div class="stat-content">
            <div class="stat-title">部门数量</div>
            <div class="stat-value">{{ stats?.totalDepartments ?? '-' }}</div>
            <div class="stat-sub">组织架构单元</div>
          </div>
          <div class="stat-icon">🏢</div>
        </div>
      </el-col>

      <el-col :span="6">
        <div class="stat-card stat-orange">
          <div class="stat-bar"></div>
          <div class="stat-content">
            <div class="stat-title">进行中考核</div>
            <div class="stat-value">{{ stats?.activeCycles ?? '-' }}</div>
            <div class="stat-sub">活跃周期数</div>
          </div>
          <div class="stat-icon">📊</div>
        </div>
      </el-col>

      <el-col :span="6">
        <div class="stat-card stat-gray">
          <div class="stat-bar"></div>
          <div class="stat-content">
            <div class="stat-title">已完成考核</div>
            <div class="stat-value">{{ stats?.completedCycles ?? '-' }}</div>
            <div class="stat-sub">历史归档数</div>
          </div>
          <div class="stat-icon">✅</div>
        </div>
      </el-col>
    </el-row>

    <!-- 三 下方两块图表卡 -->
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <div class="chart-header">
              <span class="chart-title">绩效等级分布</span>
              <span class="chart-sub">A / B / C / D / E</span>
            </div>
          </template>
          <v-chart :option="gradeOption" autoresize style="height: 340px" />
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <div class="chart-header">
              <span class="chart-title">部门平均绩效</span>
              <span class="chart-sub">满分 100</span>
            </div>
          </template>
          <v-chart :option="deptOption" autoresize style="height: 340px" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, BarChart } from 'echarts/charts'
import { TooltipComponent, LegendComponent, GridComponent, TitleComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import api from '../api/request'

use([CanvasRenderer, PieChart, BarChart, TooltipComponent, LegendComponent, GridComponent, TitleComponent])

/* ============ 数据（接口请求保持不变） ============ */
const stats = ref<any>(null)
const deptStats = ref<any[]>([])
const grades = ref<Record<string, number>>({})

onMounted(async () => {
  const s: any = await api.get('/dashboard/stats')
  stats.value = s.data
  const d: any = await api.get('/dashboard/departments')
  deptStats.value = d.data
  const g: any = await api.get('/dashboard/grades')
  grades.value = g.data
})

/* ============ 三-3 环形图：A→E 商务配色（柔和区分） ============ */
const GRADE_COLOR: Record<string, string> = {
  A: '#67c23a', // 优秀 - 柔和绿
  B: '#5b8def', // 良好 - 商务蓝
  C: '#e6a23c', // 合格 - 暖橙
  D: '#f56c6c', // 欠佳 - 柔红
  E: '#909399', // 不合格 - 中灰
}
const GRADE_ORDER = ['A', 'B', 'C', 'D', 'E']

const gradeOption = computed(() => {
  // 按 A→E 顺序展示，缺失档位补 0
  const data = GRADE_ORDER
    .filter((g) => grades.value[g] !== undefined)
    .map((g) => ({
      name: `${g} 级`,
      value: grades.value[g] || 0,
      itemStyle: { color: GRADE_COLOR[g] },
    }))
  const total = data.reduce((sum, d) => sum + d.value, 0)

  return {
    // 三-3-3 图表底色透明，去掉自带边框
    backgroundColor: 'transparent',

    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(50,50,50,0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 13 },
      formatter: '{b}<br/>人数：<b>{c}</b>　占比：<b>{d}%</b>',
    },

    legend: {
      bottom: 6,
      icon: 'circle',
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 18,
      textStyle: { color: '#606266', fontSize: 13 },
    },

    // 三-3-1 中心文字「绩效等级」+ 总数（graphic 绘制）
    graphic: [
      {
        type: 'text',
        left: 'center',
        top: '38%',
        style: {
          text: '绩效等级',
          fill: '#909399',
          fontSize: 13,
          fontWeight: 400,
        },
      },
      {
        type: 'text',
        left: 'center',
        top: '48%',
        style: {
          text: `${total}`,
          fill: '#1f2d3d',
          fontSize: 26,
          fontWeight: 700,
        },
      },
      {
        type: 'text',
        left: 'center',
        top: '58%',
        style: {
          text: '总人数',
          fill: '#c0c4cc',
          fontSize: 11,
        },
      },
    ],

    series: [
      {
        type: 'pie',
        radius: ['52%', '74%'], // 内外半径加大，环形更舒展
        center: ['50%', '46%'],
        avoidLabelOverlap: true,

        // 三-3-1 扇区白色间隙
        itemStyle: {
          borderRadius: 6,
          borderColor: '#ffffff',
          borderWidth: 3,
        },

        label: {
          show: true,
          position: 'outside',
          formatter: '{b}\n{c} 人',
          fontSize: 12,
          color: '#303133',
          lineHeight: 16,
        },
        labelLine: {
          length: 10,
          length2: 8,
          lineStyle: { color: '#dcdfe6' },
        },

        emphasis: {
          scale: true,
          scaleSize: 6,
          label: { fontSize: 13, fontWeight: 600 },
          itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.12)' },
        },

        data,
      },
    ],
  }
})

/* ============ 三-3 柱状图：柔和蓝色渐变 + 浅虚线网格 ============ */
const deptOption = computed(() => {
  const names = deptStats.value.map((d) => d.departmentName)
  const values = deptStats.value.map((d) => d.avgScore)

  return {
    backgroundColor: 'transparent',

    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(74,123,247,0.06)' } },
      backgroundColor: 'rgba(50,50,50,0.92)',
      borderWidth: 0,
      textStyle: { color: '#fff', fontSize: 13 },
      formatter: '{b}<br/>平均分：<b>{c}</b>',
    },

    // 三-4 四周留白
    grid: { left: 48, right: 24, top: 32, bottom: 48, containLabel: true },

    xAxis: {
      type: 'category',
      data: names,
      // 三-3-2 弱化坐标轴线条
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: {
        color: '#606266',
        fontSize: 12,
        interval: 0,
        rotate: names.length > 6 ? 25 : 0,
      },
    },

    yAxis: {
      type: 'value',
      max: 100,
      // 三-3-2 淡化网格线（浅灰细虚线）
      splitLine: { lineStyle: { color: '#eef0f4', type: 'dashed', width: 1 } },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#909399', fontSize: 12 },
    },

    series: [
      {
        type: 'bar',
        data: values,
        barWidth: '40%',
        // 三-3-2 柔和蓝色渐变
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: '#a8c5ff' }, // 顶部浅蓝
              { offset: 1, color: '#4a7bf7' }, // 底部深蓝
            ],
          },
        },
        // 三-3-2 hover 加深高亮
        emphasis: {
          itemStyle: {
            color: {
              type: 'linear',
              x: 0, y: 0, x2: 0, y2: 1,
              colorStops: [
                { offset: 0, color: '#7ba9ff' },
                { offset: 1, color: '#3866e6' },
              ],
            },
          },
        },
        label: {
          show: true,
          position: 'top',
          color: '#303133',
          fontSize: 12,
          fontWeight: 600,
          formatter: '{c}',
        },
      },
    ],
  }
})
</script>

<style scoped>
/* ============ 一-2 页面大标题 ============ */
.page-title {
  margin: 0 0 20px;
  font-size: 22px;
  font-weight: 600;
  color: #1f2d3d;
  letter-spacing: 0.5px;
}

/* ============ 二 顶部统计卡 ============ */
.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  background: #ffffff;
  border-radius: 12px;
  padding: 22px 24px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  overflow: hidden;
  min-height: 110px;
  /* 二-4 hover 柔和过渡 */
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.08);
}

/* 二-3 左侧彩色标识条（商务配色：浅蓝/浅绿/浅橙/浅灰） */
.stat-bar {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 5px;
  border-radius: 12px 0 0 12px;
}
.stat-blue  .stat-bar { background: linear-gradient(180deg, #a8c5ff, #5b8def); }
.stat-green .stat-bar { background: linear-gradient(180deg, #b3e19d, #67c23a); }
.stat-orange .stat-bar { background: linear-gradient(180deg, #f3c98e, #e6a23c); }
.stat-gray  .stat-bar { background: linear-gradient(180deg, #d6d9de, #909399); }

.stat-content {
  flex: 1;
  padding-left: 12px;
}

/* 二-2 内容排版层级 */
.stat-title {
  font-size: 13px;
  color: #909399;
  margin-bottom: 6px;
  letter-spacing: 0.5px;
}
.stat-value {
  font-size: 30px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.2;
  margin-bottom: 4px;
  font-variant-numeric: tabular-nums; /* 等宽数字 */
}
.stat-sub {
  font-size: 12px;
  color: #c0c4cc;
}
.stat-icon {
  font-size: 36px;
  opacity: 0.9;
  margin-left: 8px;
}

/* ============ 三 图表卡 ============ */
.chart-card {
  /* 继承 global.css 的卡片样式，保持视觉一致 */
  border-radius: 12px;
}
.chart-card :deep(.el-card__header) {
  padding: 18px 22px;
}
.chart-card :deep(.el-card__body) {
  padding: 12px 16px 18px;
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}
/* 三-2 图表标题 */
.chart-title {
  font-size: 16px;
  font-weight: 600;
  color: #1f2d3d;
}
.chart-sub {
  font-size: 12px;
  color: #909399;
}
</style>