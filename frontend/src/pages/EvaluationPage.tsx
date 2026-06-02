import { useEffect, useState } from 'react'
import { Table, Button, Modal, Form, Select, Input, InputNumber, message, Tabs } from 'antd'
import { FormOutlined } from '@ant-design/icons'
import { evalApi, cycleApi, resultApi } from '../services/api'
import { Evaluation, PerformanceCycle, PerformanceResult } from '../types'

export default function EvaluationPage() {
  const [evaluations, setEvaluations] = useState<Evaluation[]>([])
  const [results, setResults] = useState<PerformanceResult[]>([])
  const [cycles, setCycles] = useState<PerformanceCycle[]>([])
  const [modalVisible, setModalVisible] = useState(false)
  const [form] = Form.useForm()
  const [activeTab, setActiveTab] = useState('evaluations')

  useEffect(() => {
    cycleApi.list().then((res: any) => setCycles(res.data))
    fetchEvaluations()
    fetchResults()
  }, [])

  const fetchEvaluations = async () => {
    const res: any = await evalApi.list()
    setEvaluations(res.data)
  }

  const fetchResults = async () => {
    const res: any = await resultApi.list()
    setResults(res.data)
  }

  const handleSubmit = async (values: any) => {
    await evalApi.create(values)
    message.success('评价提交成功')
    setModalVisible(false)
    form.resetFields()
    fetchEvaluations()
    fetchResults()
  }

  const evalColumns = [
    { title: '被评价人', dataIndex: ['evaluatee', 'user', 'name'], width: 100 },
    { title: '评价人', dataIndex: ['evaluator', 'name'], width: 100 },
    { title: '考核周期', dataIndex: 'cycleId', width: 120, render: (v: number) => cycles.find((c) => c.id === v)?.name || v },
    { title: '类型', dataIndex: 'type', width: 100 },
    { title: '评分', dataIndex: 'score', width: 80 },
    { title: '评语', dataIndex: 'comment', width: 200, ellipsis: true },
  ]

  const resultColumns = [
    { title: '员工', dataIndex: ['employee', 'user', 'name'], width: 100 },
    { title: '部门', dataIndex: ['employee', 'department', 'name'], width: 120, render: (v: string) => v || '-' },
    { title: '考核周期', dataIndex: ['cycle', 'name'], width: 150 },
    { title: '总分', dataIndex: 'totalScore', width: 80 },
    { title: '等级', dataIndex: 'grade', width: 80 },
    { title: '排名', dataIndex: 'ranking', width: 80, render: (v: number) => v || '-' },
    { title: '反馈', dataIndex: 'feedback', width: 200, ellipsis: true },
  ]

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>绩效评价</h2>
      <Tabs activeKey={activeTab} onChange={setActiveTab} items={[
        {
          key: 'evaluations',
          label: '评价记录',
          children: (
            <>
              <div style={{ marginBottom: 16 }}>
                <Button type="primary" icon={<FormOutlined />} onClick={() => { form.resetFields(); setModalVisible(true) }}>
                  提交评价
                </Button>
              </div>
              <Table columns={evalColumns} dataSource={evaluations} rowKey="id" />
            </>
          ),
        },
        {
          key: 'results',
          label: '考核结果',
          children: <Table columns={resultColumns} dataSource={results} rowKey="id" />,
        },
      ]} />

      <Modal title="提交绩效评价" open={modalVisible} onOk={() => form.submit()} onCancel={() => setModalVisible(false)} width={600}>
        <Form form={form} layout="vertical" onFinish={handleSubmit}>
          <Form.Item name="cycleId" label="考核周期" rules={[{ required: true }]}>
            <Select options={cycles.map((c) => ({ label: c.name, value: c.id }))} />
          </Form.Item>
          <Form.Item name="evaluateeId" label="被评价人ID" rules={[{ required: true }]}>
            <InputNumber style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="type" label="评价类型" rules={[{ required: true }]}>
            <Select options={[
              { label: '自评', value: 'SELF' },
              { label: '上级评', value: 'SUPERIOR' },
              { label: '同事评', value: 'PEER' },
              { label: '下级评', value: 'SUBORDINATE' },
            ]} />
          </Form.Item>
          <Form.Item name="score" label="评分 (0-100)" rules={[{ required: true }]}>
            <InputNumber min={0} max={100} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="comment" label="评语">
            <Input.TextArea rows={3} />
          </Form.Item>
          <Form.Item name="strengths" label="优势">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item name="improvements" label="改进建议">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
