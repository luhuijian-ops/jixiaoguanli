import { useEffect, useState } from 'react'
import { Card, Select, Table, Tag, Row, Col } from 'antd'
import ReactECharts from 'echarts-for-react'
import { dashboardApi, cycleApi, resultApi } from '../services/api'
import { PerformanceCycle } from '../types'

export default function ReportPage() {
  const [cycles, setCycles] = useState<PerformanceCycle[]>([])
  const [selectedCycle, setSelectedCycle] = useState<number | undefined>()
  const [deptStats, setDeptStats] = useState<any[]>([])
  const [grades, setGrades] = useState<Record<string, number>>({})
  const [results, setResults] = useState<any[]>([])

  useEffect(() => {
    cycleApi.list().then((res: any) => {
      setCycles(res.data)
      if (res.data.length > 0) {
        setSelectedCycle(res.data[0].id)
      }
    })
  }, [])

  useEffect(() => {
    if (!selectedCycle) return
    dashboardApi.deptStats(selectedCycle).then((res: any) => setDeptStats(res.data))
    dashboardApi.grades(selectedCycle).then((res: any) => setGrades(res.data))
    resultApi.list({ cycleId: String(selectedCycle) }).then((res: any) => setResults(res.data))
  }, [selectedCycle])

  const gradeOption = {
    title: { text: '绩效等级分布', left: 'center' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: Object.keys(grades) },
    yAxis: { type: 'value' },
    series: [{ data: Object.values(grades), type: 'bar', itemStyle: { color: '#1677ff' } }],
  }

  const deptOption = {
    title: { text: '部门绩效对比', left: 'center' },
    tooltip: { trigger: 'axis' },
    radar: {
      indicator: deptStats.map((d) => ({ name: d.departmentName, max: 100 })),
    },
    series: [{
      type: 'radar',
      data: [{
        value: deptStats.map((d) => d.avgScore),
        name: '部门平均分',
        areaStyle: { opacity: 0.3 },
      }],
    }],
  }

  const columns = [
    { title: '排名', dataIndex: 'ranking', width: 80, render: (_: any, __: any, idx: number) => idx + 1 },
    { title: '姓名', dataIndex: ['employee', 'user', 'name'], width: 120 },
    { title: '部门', dataIndex: ['employee', 'department', 'name'], width: 120, render: (v: string) => v || '-' },
    { title: '总分', dataIndex: 'totalScore', width: 100 },
    {
      title: '等级',
      dataIndex: 'grade',
      width: 100,
      render: (v: string) => (
        <Tag color={v === 'A' ? 'gold' : v === 'B' ? 'green' : v === 'C' ? 'blue' : v === 'D' ? 'orange' : 'red'}>
          {v}
        </Tag>
      ),
    },
  ]

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>报表统计</h2>
      <div style={{ marginBottom: 16 }}>
        <Select
          style={{ width: 250 }}
          placeholder="选择考核周期"
          value={selectedCycle}
          onChange={setSelectedCycle}
          options={cycles.map((c) => ({ label: c.name, value: c.id }))}
        />
      </div>
      <Row gutter={16} style={{ marginBottom: 16 }}>
        <Col span={12}>
          <Card title="等级分布">
            <ReactECharts option={gradeOption} style={{ height: 300 }} />
          </Card>
        </Col>
        <Col span={12}>
          <Card title="部门雷达图">
            <ReactECharts option={deptOption} style={{ height: 300 }} />
          </Card>
        </Col>
      </Row>
      <Card title="绩效排名">
        <Table columns={columns} dataSource={results} rowKey="id" pagination={{ pageSize: 10 }} />
      </Card>
    </div>
  )
}
