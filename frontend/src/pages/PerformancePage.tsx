import { useEffect, useState } from 'react'
import { Table, Button, Modal, Form, Input, DatePicker, Select, message, Tabs, Tag, InputNumber } from 'antd'
import { PlusOutlined, PlayCircleOutlined, CheckCircleOutlined } from '@ant-design/icons'
import { cycleApi, goalApi } from '../services/api'
import { PerformanceCycle, PerformanceGoal } from '../types'

export default function PerformancePage() {
  const [cycles, setCycles] = useState<PerformanceCycle[]>([])
  const [goals, setGoals] = useState<PerformanceGoal[]>([])
  const [activeTab, setActiveTab] = useState('cycles')
  const [cycleModal, setCycleModal] = useState(false)
  const [goalModal, setGoalModal] = useState(false)
  const [cycleForm] = Form.useForm()
  const [goalForm] = Form.useForm()
  const [selectedCycle, setSelectedCycle] = useState<number | undefined>()

  const fetchCycles = async () => {
    const res: any = await cycleApi.list()
    setCycles(res.data)
  }

  const fetchGoals = async () => {
    const params = selectedCycle ? { cycleId: String(selectedCycle) } : undefined
    const res: any = await goalApi.list(params)
    setGoals(res.data)
  }

  useEffect(() => { fetchCycles() }, [])
  useEffect(() => { fetchGoals() }, [selectedCycle])

  const handleCreateCycle = async (values: any) => {
    const data = {
      ...values,
      startDate: values.startDate.format('YYYY-MM-DD'),
      endDate: values.endDate.format('YYYY-MM-DD'),
      reviewStart: values.reviewStart.format('YYYY-MM-DD'),
      reviewEnd: values.reviewEnd.format('YYYY-MM-DD'),
    }
    await cycleApi.create(data)
    message.success('考核周期创建成功')
    setCycleModal(false)
    cycleForm.resetFields()
    fetchCycles()
  }

  const handleUpdateStatus = async (id: number, status: string) => {
    await cycleApi.updateStatus(id, status)
    message.success('状态更新成功')
    fetchCycles()
  }

  const handleCreateGoal = async (values: any) => {
    await goalApi.create(values)
    message.success('目标创建成功')
    setGoalModal(false)
    goalForm.resetFields()
    fetchGoals()
  }

  const statusColors: Record<string, string> = {
    DRAFT: 'default', PENDING: 'orange', APPROVED: 'blue',
    ACTIVE: 'green', COMPLETED: 'purple', CLOSED: 'red',
  }

  const cycleColumns = [
    { title: '名称', dataIndex: 'name', width: 200 },
    { title: '开始日期', dataIndex: 'startDate', width: 120, render: (v: string) => v?.slice(0, 10) },
    { title: '结束日期', dataIndex: 'endDate', width: 120, render: (v: string) => v?.slice(0, 10) },
    { title: '状态', dataIndex: 'status', width: 100, render: (v: string) => <Tag color={statusColors[v]}>{v}</Tag> },
    { title: '目标数', dataIndex: ['_count', 'goals'], width: 80 },
    {
      title: '操作', width: 200,
      render: (_: any, record: PerformanceCycle) => (
        <>
          {record.status === 'DRAFT' && (
            <Button type="link" icon={<PlayCircleOutlined />} onClick={() => handleUpdateStatus(record.id, 'ACTIVE')}>启动</Button>
          )}
          {record.status === 'ACTIVE' && (
            <Button type="link" icon={<CheckCircleOutlined />} onClick={() => handleUpdateStatus(record.id, 'COMPLETED')}>结束</Button>
          )}
        </>
      ),
    },
  ]

  const goalColumns = [
    { title: '目标', dataIndex: 'title', width: 200 },
    { title: '员工', dataIndex: ['employee', 'user', 'name'], width: 100 },
    { title: '考核周期', dataIndex: ['cycle', 'name'], width: 150 },
    { title: '权重', dataIndex: 'weight', width: 80 },
    { title: '自评分', dataIndex: 'selfScore', width: 80 },
    { title: '上级评分', dataIndex: 'managerScore', width: 80 },
    { title: '状态', dataIndex: 'status', width: 100, render: (v: string) => <Tag color={statusColors[v]}>{v}</Tag> },
  ]

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>绩效考核</h2>
      <Tabs activeKey={activeTab} onChange={setActiveTab} items={[
        {
          key: 'cycles',
          label: '考核周期',
          children: (
            <>
              <div style={{ marginBottom: 16 }}>
                <Button type="primary" icon={<PlusOutlined />} onClick={() => { cycleForm.resetFields(); setCycleModal(true) }}>
                  新建周期
                </Button>
              </div>
              <Table columns={cycleColumns} dataSource={cycles} rowKey="id" />
            </>
          ),
        },
        {
          key: 'goals',
          label: '绩效目标',
          children: (
            <>
              <div style={{ marginBottom: 16 }}>
                <Select
                  placeholder="筛选考核周期"
                  allowClear
                  style={{ width: 200, marginRight: 8 }}
                  options={cycles.map((c) => ({ label: c.name, value: c.id }))}
                  onChange={(v) => setSelectedCycle(v)}
                />
                <Button type="primary" icon={<PlusOutlined />} onClick={() => { goalForm.resetFields(); setGoalModal(true) }}>
                  添加目标
                </Button>
              </div>
              <Table columns={goalColumns} dataSource={goals} rowKey="id" />
            </>
          ),
        },
      ]} />

      <Modal title="新建考核周期" open={cycleModal} onOk={() => cycleForm.submit()} onCancel={() => setCycleModal(false)} width={600}>
        <Form form={cycleForm} layout="vertical" onFinish={handleCreateCycle}>
          <Form.Item name="name" label="周期名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="startDate" label="考核开始日期" rules={[{ required: true }]}>
            <DatePicker style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="endDate" label="考核结束日期" rules={[{ required: true }]}>
            <DatePicker style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="reviewStart" label="评审开始日期" rules={[{ required: true }]}>
            <DatePicker style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="reviewEnd" label="评审结束日期" rules={[{ required: true }]}>
            <DatePicker style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title="添加绩效目标" open={goalModal} onOk={() => goalForm.submit()} onCancel={() => setGoalModal(false)} width={600}>
        <Form form={goalForm} layout="vertical" onFinish={handleCreateGoal}>
          <Form.Item name="cycleId" label="考核周期" rules={[{ required: true }]}>
            <Select options={cycles.map((c) => ({ label: c.name, value: c.id }))} />
          </Form.Item>
          <Form.Item name="employeeId" label="员工ID" rules={[{ required: true }]}>
            <InputNumber style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="title" label="目标标题" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="目标描述">
            <Input.TextArea />
          </Form.Item>
          <Form.Item name="weight" label="权重(%)" rules={[{ required: true }]}>
            <InputNumber min={0} max={100} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="targetValue" label="目标值">
            <Input />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
