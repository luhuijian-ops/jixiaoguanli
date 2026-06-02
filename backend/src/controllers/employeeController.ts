import { Request, Response } from 'express'
import { z } from 'zod'
import { prisma } from '../config/database'
import { success, error } from '../utils/response'

const createEmployeeSchema = z.object({
  email: z.string().email(),
  password: z.string().min(6),
  name: z.string().min(1),
  employeeNo: z.string().min(1),
  departmentId: z.number().optional().nullable(),
  position: z.string().min(1),
  level: z.string().min(1),
  entryDate: z.string().datetime().or(z.string()),
  phone: z.string().optional(),
  managerId: z.number().optional().nullable(),
})

const updateEmployeeSchema = createEmployeeSchema.partial().omit({ password: true, email: true })

export async function getEmployees(req: Request, res: Response) {
  const { departmentId, keyword, page = '1', pageSize = '20' } = req.query
  const skip = (Number(page) - 1) * Number(pageSize)

  const where: any = {}
  if (departmentId) where.departmentId = Number(departmentId)
  if (keyword) {
    where.OR = [
      { employeeNo: { contains: keyword as string } },
      { user: { name: { contains: keyword as string } } },
    ]
  }

  const [employees, total] = await Promise.all([
    prisma.employee.findMany({
      where,
      skip,
      take: Number(pageSize),
      include: {
        user: { select: { id: true, name: true, email: true, avatar: true, isActive: true } },
        department: true,
        manager: { include: { user: { select: { name: true } } } },
      },
      orderBy: { createdAt: 'desc' },
    }),
    prisma.employee.count({ where }),
  ])

  success(res, { list: employees, total, page: Number(page), pageSize: Number(pageSize) })
}

export async function getEmployeeById(req: Request, res: Response) {
  const id = Number(req.params.id)
  const employee = await prisma.employee.findUnique({
    where: { id },
    include: {
      user: { select: { id: true, name: true, email: true, avatar: true, role: true } },
      department: true,
      manager: { include: { user: { select: { name: true } } } },
      subordinates: { include: { user: { select: { name: true } } } },
    },
  })
  if (!employee) return error(res, '员工不存在', 404)
  success(res, employee)
}

export async function createEmployee(req: Request, res: Response) {
  const parsed = createEmployeeSchema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const { email, password, name, ...empData } = parsed.data

  const existingUser = await prisma.user.findUnique({ where: { email } })
  if (existingUser) return error(res, '邮箱已被使用')

  const existingNo = await prisma.employee.findUnique({ where: { employeeNo: empData.employeeNo } })
  if (existingNo) return error(res, '工号已存在')

  const { hash } = await import('bcryptjs')
  const hashed = await hash(password, 10)

  const result = await prisma.$transaction(async (tx) => {
    const user = await tx.user.create({
      data: { email, password: hashed, name, role: 'EMPLOYEE' },
    })
    const employee = await tx.employee.create({
      data: {
        userId: user.id,
        ...empData,
        entryDate: new Date(empData.entryDate),
      },
      include: {
        user: { select: { id: true, name: true, email: true } },
        department: true,
      },
    })
    return employee
  })

  success(res, result, '创建成功', 201)
}

export async function updateEmployee(req: Request, res: Response) {
  const id = Number(req.params.id)
  const parsed = updateEmployeeSchema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const data = parsed.data
  const updateData: any = { ...data }
  if (data.entryDate) updateData.entryDate = new Date(data.entryDate)

  const employee = await prisma.employee.update({
    where: { id },
    data: updateData,
    include: {
      user: { select: { id: true, name: true, email: true } },
      department: true,
    },
  })

  success(res, employee, '更新成功')
}

export async function deleteEmployee(req: Request, res: Response) {
  const id = Number(req.params.id)
  const employee = await prisma.employee.findUnique({ where: { id } })
  if (!employee) return error(res, '员工不存在', 404)

  await prisma.$transaction([
    prisma.employee.delete({ where: { id } }),
    prisma.user.delete({ where: { id: employee.userId } }),
  ])

  success(res, null, '删除成功')
}

export async function getDepartments(req: Request, res: Response) {
  const departments = await prisma.department.findMany({
    include: {
      manager: { include: { user: { select: { name: true } } } },
      _count: { select: { employees: true } },
    },
    orderBy: { createdAt: 'desc' },
  })
  success(res, departments)
}

export async function createDepartment(req: Request, res: Response) {
  const schema = z.object({ name: z.string().min(1), description: z.string().optional(), managerId: z.number().optional().nullable() })
  const parsed = schema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const dept = await prisma.department.create({
    data: parsed.data,
    include: { manager: { include: { user: { select: { name: true } } } } },
  })
  success(res, dept, '创建成功', 201)
}

export async function updateDepartment(req: Request, res: Response) {
  const id = Number(req.params.id)
  const schema = z.object({ name: z.string().min(1).optional(), description: z.string().optional().nullable(), managerId: z.number().optional().nullable() })
  const parsed = schema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const dept = await prisma.department.update({
    where: { id },
    data: parsed.data,
    include: { manager: { include: { user: { select: { name: true } } } } },
  })
  success(res, dept, '更新成功')
}

export async function deleteDepartment(req: Request, res: Response) {
  const id = Number(req.params.id)
  const count = await prisma.employee.count({ where: { departmentId: id } })
  if (count > 0) return error(res, '该部门下仍有员工，无法删除')
  await prisma.department.delete({ where: { id } })
  success(res, null, '删除成功')
}
