import { useEffect, useState } from 'react'
import { Card, Row, Col, Statistic, List, Tag, Timeline } from 'antd'
import {
  TeamOutlined,
  ApartmentOutlined,
  SyncOutlined,
  CheckCircleOutlined,
} from '@ant-design/icons'
import ReactECharts from 'echarts-for-react'
import { dashboardApi } from '../services/api'
import { DashboardStats } from '../types'

export default function Dashboard() {
  const [stats, setStats] = useState<DashboardStats | null>(null)
  const [deptStats, setDeptStats] = useState<any[]>([])
  const [grades, setGrades] = useState<Record<string, number>>({})
  const [activities, setActivities] = useState<any>(null)

  useEffect(() => {
    dashboardApi.stats().then((res: any) => setStats(res.data))
    dashboardApi.deptStats().then((res: any) => setDeptStats(res.data))
    dashboardApi.grades().then((res: any) => setGrades(res.data))
    dashboardApi.activities().then((res: any) => setActivities(res.data))
  }, [])

  const gradeOption = {
    title: { text: '绩效等级分布', left: 'center' },
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      data: Object.entries(grades).map(([name, value]) => ({ name, value })),
    }],
  }

  const deptOption = {
    title: { text: '部门平均绩效', left: 'center' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: deptStats.map((d) => d.departmentName) },
    yAxis: { type: 'value', max: 100 },
    series: [{ data: deptStats.map((d) => d.avgScore), type: 'bar', itemStyle: { color: '#1677ff' } }],
  }

  return (
    <div>
      <h2 style={{ marginBottom: 24 }}>仪表盘</h2>
      <Row gutter={16} style={{ marginBottom: 24 }}>
        <Col span={6}>
          <Card>
            <Statistic title="员工总数" value={stats?.totalEmployees} prefix={<TeamOutlined />} />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic title="部门数量" value={stats?.totalDepartments} prefix={<ApartmentOutlined />} />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic title="进行中考核" value={stats?.activeCycles} prefix={<SyncOutlined />} />
          </Card>
        </Col>
        <Col span={6}>
          <Card>
            <Statistic title="已完成考核" value={stats?.completedCycles} prefix={<CheckCircleOutlined />} />
          </Card>
        </Col>
      </Row>
      <Row gutter={16}>
        <Col span={12}>
          <Card>
            <ReactECharts option={gradeOption} style={{ height: 300 }} />
          </Card>
        </Col>
        <Col span={12}>
          <Card>
            <ReactECharts option={deptOption} style={{ height: 300 }} />
          </Card>
        </Col>
      </Row>
      <Row gutter={16} style={{ marginTop: 16 }}>
        <Col span={12}>
          <Card title="部门绩效概览">
            <List
              dataSource={deptStats}
              renderItem={(item: any) => (
                <List.Item>
                  <span>{item.departmentName}</span>
                  <span>人数: {item.employeeCount}</span>
                  <Tag color={item.avgScore >= 80 ? 'green' : item.avgScore >= 60 ? 'blue' : 'red'}>
                    平均分: {item.avgScore}
                  </Tag>
                </List.Item>
              )}
            />
          </Card>
        </Col>
        <Col span={12}>
          <Card title="最新动态">
            <Timeline
              items={[
                ...(activities?.recentGoals || []).map((g: any) => ({
                  children: `${g.employee?.user?.name} 添加了目标: ${g.title}`,
                  color: 'blue',
                })),
                ...(activities?.recentEvaluations || []).map((e: any) => ({
                  children: `${e.evaluator?.name} 评价了 ${e.evaluatee?.user?.name}`,
                  color: 'green',
                })),
              ].slice(0, 6)}
            />
          </Card>
        </Col>
      </Row>
    </div>
  )
}
