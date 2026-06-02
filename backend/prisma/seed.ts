import { PrismaClient } from '@prisma/client'
import bcrypt from 'bcryptjs'

const prisma = new PrismaClient()

async function main() {
  const password = await bcrypt.hash('123456', 10)

  // Create admin
  const admin = await prisma.user.create({
    data: {
      email: 'admin@company.com',
      password,
      name: '系统管理员',
      role: 'ADMIN',
    },
  })

  // Create HR
  const hr = await prisma.user.create({
    data: {
      email: 'hr@company.com',
      password,
      name: 'HR专员',
      role: 'HR',
    },
  })

  // Create departments
  const techDept = await prisma.department.create({
    data: { name: '技术研发部', description: '负责产品研发与技术架构' },
  })
  const productDept = await prisma.department.create({
    data: { name: '产品设计部', description: '负责产品规划与用户体验设计' },
  })
  const salesDept = await prisma.department.create({
    data: { name: '销售部', description: '负责市场拓展与客户关系' },
  })

  // Create manager users
  const techManagerUser = await prisma.user.create({
    data: { email: 'tech.manager@company.com', password, name: '张技术', role: 'MANAGER' },
  })
  const productManagerUser = await prisma.user.create({
    data: { email: 'product.manager@company.com', password, name: '李产品', role: 'MANAGER' },
  })

  // Create employees
  const techManager = await prisma.employee.create({
    data: {
      userId: techManagerUser.id,
      employeeNo: 'M001',
      departmentId: techDept.id,
      position: '技术总监',
      level: 'M3',
      entryDate: new Date('2020-03-15'),
      phone: '13800138001',
    },
  })

  const productManager = await prisma.employee.create({
    data: {
      userId: productManagerUser.id,
      employeeNo: 'M002',
      departmentId: productDept.id,
      position: '产品总监',
      level: 'M3',
      entryDate: new Date('2019-06-20'),
      phone: '13800138002',
    },
  })

  // Update department managers
  await prisma.department.update({ where: { id: techDept.id }, data: { managerId: techManager.id } })
  await prisma.department.update({ where: { id: productDept.id }, data: { managerId: productManager.id } })

  // Create regular employees
  const empUsers = [
    { email: 'dev1@company.com', name: '王前端', deptId: techDept.id, no: 'E001', pos: '高级前端工程师', level: 'P5', managerId: techManager.id },
    { email: 'dev2@company.com', name: '赵后端', deptId: techDept.id, no: 'E002', pos: '高级后端工程师', level: 'P5', managerId: techManager.id },
    { email: 'dev3@company.com', name: '刘测试', deptId: techDept.id, no: 'E003', pos: '测试工程师', level: 'P4', managerId: techManager.id },
    { email: 'pd1@company.com', name: '陈设计', deptId: productDept.id, no: 'E004', pos: 'UI设计师', level: 'P4', managerId: productManager.id },
    { email: 'sales1@company.com', name: '孙销售', deptId: salesDept.id, no: 'E005', pos: '销售经理', level: 'M2', managerId: null },
  ]

  for (const u of empUsers) {
    const user = await prisma.user.create({
      data: { email: u.email, password, name: u.name, role: 'EMPLOYEE' },
    })
    await prisma.employee.create({
      data: {
        userId: user.id,
        employeeNo: u.no,
        departmentId: u.deptId,
        position: u.pos,
        level: u.level,
        entryDate: new Date('2021-01-01'),
        managerId: u.managerId,
      },
    })
  }

  // Create a performance cycle
  const cycle = await prisma.performanceCycle.create({
    data: {
      name: '2024年Q2绩效考核',
      startDate: new Date('2024-04-01'),
      endDate: new Date('2024-06-30'),
      reviewStart: new Date('2024-07-01'),
      reviewEnd: new Date('2024-07-15'),
      description: '第二季度绩效考核周期',
      status: 'ACTIVE',
      createdBy: hr.id,
    },
  })

  console.log('✅ Seed completed')
  console.log({ admin: admin.email, hr: hr.email, cycle: cycle.name })
}

main()
  .catch((e) => {
    console.error(e)
    process.exit(1)
  })
  .finally(async () => {
    await prisma.$disconnect()
  })
