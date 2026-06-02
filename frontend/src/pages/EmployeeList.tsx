import { useEffect, useState } from 'react'
import { Table, Button, Modal, Form, Input, Select, DatePicker, message, Popconfirm, Tag } from 'antd'
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { employeeApi, deptApi } from '../services/api'
import { Employee, Department } from '../types'

export default function EmployeeList() {
  const [employees, setEmployees] = useState<Employee[]>([])
  const [departments, setDepartments] = useState<Department[]>([])
  const [loading, setLoading] = useState(false)
  const [modalVisible, setModalVisible] = useState(false)
  const [editing, setEditing] = useState<Employee | null>(null)
  const [form] = Form.useForm()
  const [pagination, setPagination] = useState({ current: 1, pageSize: 10, total: 0 })

  const fetchData = async (page = 1) => {
    setLoading(true)
    const res: any = await employeeApi.list({ page: String(page), pageSize: '10' })
    setEmployees(res.data.list)
    setPagination({ ...pagination, current: page, total: res.data.total })
    setLoading(false)
  }

  const fetchDepts = async () => {
    const res: any = await deptApi.list()
    setDepartments(res.data)
  }

  useEffect(() => {
    fetchData()
    fetchDepts()
  }, [])

  const handleSubmit = async (values: any) => {
    const data = {
      ...values,
      entryDate: values.entryDate?.format('YYYY-MM-DD'),
      departmentId: values.departmentId || null,
      managerId: values.managerId || null,
    }
    try {
      if (editing) {
        await employeeApi.update(editing.id, data)
        message.success('更新成功')
      } else {
        await employeeApi.create(data)
        message.success('创建成功')
      }
      setModalVisible(false)
      form.resetFields()
      setEditing(null)
      fetchData()
    } catch (e) {
      // handled by interceptor
    }
  }

  const handleEdit = (record: Employee) => {
    setEditing(record)
    form.setFieldsValue({
      ...record,
      departmentId: record.departmentId,
      entryDate: dayjs(record.entryDate),
    })
    setModalVisible(true)
  }

  const handleDelete = async (id: number) => {
    await employeeApi.remove(id)
    message.success('删除成功')
    fetchData()
  }

  const columns = [
    { title: '工号', dataIndex: 'employeeNo', width: 100 },
    { title: '姓名', dataIndex: ['user', 'name'], width: 100 },
    { title: '邮箱', dataIndex: ['user', 'email'], width: 180 },
    { title: '部门', dataIndex: ['department', 'name'], width: 120, render: (v: string) => v || '-' },
    { title: '职位', dataIndex: 'position', width: 140 },
    { title: '职级', dataIndex: 'level', width: 80 },
    {
      title: '状态',
      dataIndex: ['user', 'isActive'],
      width: 80,
      render: (v: boolean) => <Tag color={v ? 'green' : 'red'}>{v ? '在职' : '离职'}</Tag>,
    },
    {
      title: '操作',
      width: 150,
      render: (_: any, record: Employee) => (
        <>
          <Button type="link" icon={<EditOutlined />} onClick={() => handleEdit(record)}>编辑</Button>
          <Popconfirm title="确定删除?" onConfirm={() => handleDelete(record.id)}>
            <Button type="link" danger icon={<DeleteOutlined />}>删除</Button>
          </Popconfirm>
        </>
      ),
    },
  ]

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 16 }}>
        <h2>员工管理</h2>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => { setEditing(null); form.resetFields(); setModalVisible(true) }}>
          添加员工
        </Button>
      </div>
      <Table
        columns={columns}
        dataSource={employees}
        rowKey="id"
        loading={loading}
        pagination={{ ...pagination, onChange: fetchData }}
      />
      <Modal
        title={editing ? '编辑员工' : '添加员工'}
        open={modalVisible}
        onOk={() => form.submit()}
        onCancel={() => { setModalVisible(false); setEditing(null); form.resetFields() }}
        width={600}
      >
        <Form form={form} layout="vertical" onFinish={handleSubmit}>
          {!editing && (
            <>
              <Form.Item name="email" label="邮箱" rules={[{ required: true, type: 'email' }]}>
                <Input />
              </Form.Item>
              <Form.Item name="password" label="初始密码" rules={[{ required: true, min: 6 }]}>
                <Input.Password />
              </Form.Item>
            </>
          )}
          <Form.Item name="name" label="姓名" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="employeeNo" label="工号" rules={[{ required: true }]}>
            <Input disabled={!!editing} />
          </Form.Item>
          <Form.Item name="departmentId" label="部门">
            <Select allowClear options={departments.map((d) => ({ label: d.name, value: d.id }))} />
          </Form.Item>
          <Form.Item name="position" label="职位" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="level" label="职级" rules={[{ required: true }]}>
            <Input placeholder="如 P5, M3" />
          </Form.Item>
          <Form.Item name="entryDate" label="入职日期" rules={[{ required: true }]}>
            <DatePicker style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="phone" label="电话">
            <Input />
          </Form.Item>
          <Form.Item name="managerId" label="直属上级">
            <Select allowClear options={employees.map((e) => ({ label: e.user.name, value: e.id }))} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
