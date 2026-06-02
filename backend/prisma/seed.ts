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

  // Get all employees for seeding goals and evaluations
  const allEmployees = await prisma.employee.findMany({ include: { user: true } })

  // Create performance goals for each employee
  const goalTemplates = [
    { title: '完成核心模块开发', weight: 40 },
    { title: '代码质量与review', weight: 20 },
    { title: '团队协作与知识分享', weight: 20 },
    { title: '技术创新与优化', weight: 20 },
  ]

  for (const emp of allEmployees) {
    for (const tmpl of goalTemplates) {
      await prisma.performanceGoal.create({
        data: {
          cycleId: cycle.id,
          employeeId: emp.id,
          title: tmpl.title,
          description: `${tmpl.title} - ${emp.user.name}`,
          weight: tmpl.weight,
          targetValue: '100%',
          actualValue: `${80 + Math.floor(Math.random() * 20)}%`,
          selfScore: 70 + Math.floor(Math.random() * 25),
          managerScore: 75 + Math.floor(Math.random() * 20),
          status: 'ACTIVE',
        },
      })
    }
  }

  // Create evaluations (self + superior for each employee)
  for (const emp of allEmployees) {
    // Self evaluation
    await prisma.evaluation.create({
      data: {
        evaluateeId: emp.id,
        evaluatorId: emp.userId,
        cycleId: cycle.id,
        type: 'SELF',
        score: 78 + Math.floor(Math.random() * 15),
        comment: '本季度工作完成情况良好',
        strengths: '技术能力强，学习意愿高',
        improvements: '需加强文档编写',
      },
    })

    // Superior evaluation (if has manager)
    if (emp.managerId) {
      await prisma.evaluation.create({
        data: {
          evaluateeId: emp.id,
          evaluatorId: (await prisma.employee.findUnique({ where: { id: emp.managerId } }))?.userId ?? hr.id,
          cycleId: cycle.id,
          type: 'SUPERIOR',
          score: 75 + Math.floor(Math.random() * 20),
          comment: '整体表现符合预期',
          strengths: '执行力强，责任心高',
          improvements: '可进一步提升主动性',
        },
      })
    }
  }

  // Create performance results
  for (const emp of allEmployees) {
    const empGoals = await prisma.performanceGoal.findMany({ where: { employeeId: emp.id, cycleId: cycle.id } })
    const selfAvg = empGoals.filter(g => g.selfScore != null).reduce((s, g) => s + g.selfScore! * g.weight / 100, 0)
    const mgrAvg = empGoals.filter(g => g.managerScore != null).reduce((s, g) => s + g.managerScore! * g.weight / 100, 0)
    const totalScore = Math.round((selfAvg * 0.3 + mgrAvg * 0.5 + (78 + Math.random() * 15) * 0.2) * 100) / 100
    const grade = totalScore >= 90 ? 'A' : totalScore >= 80 ? 'B' : totalScore >= 70 ? 'C' : totalScore >= 60 ? 'D' : 'E'

    await prisma.performanceResult.create({
      data: {
        employeeId: emp.id,
        cycleId: cycle.id,
        totalScore,
        selfScore: selfAvg,
        superiorScore: mgrAvg,
        grade,
        feedback: `本季度综合评分${totalScore}，等级${grade}。继续保持优势，针对不足制定改进计划。`,
        status: 'COMPLETED',
      },
    })
  }

  console.log('✅ Seed completed with demo data')
  console.log({
    admin: admin.email,
    hr: hr.email,
    cycle: cycle.name,
    employees: allEmployees.length,
    goalsPerEmployee: goalTemplates.length,
  })
}

main()
  .catch((e) => {
    console.error(e)
    process.exit(1)
  })
  .finally(async () => {
    await prisma.$disconnect()
  })
