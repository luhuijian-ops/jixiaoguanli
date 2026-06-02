import { Request, Response } from 'express'
import bcrypt from 'bcryptjs'
import { z } from 'zod'
import { prisma } from '../config/database'
import { generateToken } from '../utils/jwt'
import { success, error } from '../utils/response'

const loginSchema = z.object({
  email: z.string().email('邮箱格式不正确'),
  password: z.string().min(6, '密码至少6位'),
})

const registerSchema = z.object({
  email: z.string().email(),
  password: z.string().min(6),
  name: z.string().min(1),
  role: z.enum(['ADMIN', 'HR', 'MANAGER', 'EMPLOYEE']).optional(),
})

export async function login(req: Request, res: Response) {
  const parsed = loginSchema.safeParse(req.body)
  if (!parsed.success) {
    return error(res, parsed.error.errors[0].message)
  }

  const { email, password } = parsed.data
  const user = await prisma.user.findUnique({ where: { email } })
  if (!user || !user.isActive) {
    return error(res, '邮箱或密码错误', 401)
  }

  const valid = await bcrypt.compare(password, user.password)
  if (!valid) {
    return error(res, '邮箱或密码错误', 401)
  }

  const token = generateToken({
    userId: user.id,
    email: user.email,
    role: user.role,
  })

  success(res, {
    token,
    user: {
      id: user.id,
      email: user.email,
      name: user.name,
      role: user.role,
      avatar: user.avatar,
    },
  }, '登录成功')
}

export async function register(req: Request, res: Response) {
  const parsed = registerSchema.safeParse(req.body)
  if (!parsed.success) {
    return error(res, parsed.error.errors[0].message)
  }

  const { email, password, name, role } = parsed.data
  const exists = await prisma.user.findUnique({ where: { email } })
  if (exists) {
    return error(res, '邮箱已被注册')
  }

  const hashed = await bcrypt.hash(password, 10)
  const user = await prisma.user.create({
    data: { email, password: hashed, name, role: role || 'EMPLOYEE' },
  })

  const token = generateToken({
    userId: user.id,
    email: user.email,
    role: user.role,
  })

  success(res, {
    token,
    user: {
      id: user.id,
      email: user.email,
      name: user.name,
      role: user.role,
    },
  }, '注册成功', 201)
}

export async function getMe(req: Request, res: Response) {
  const userId = (req as any).user?.userId
  if (!userId) return error(res, '未认证', 401)

  const user = await prisma.user.findUnique({
    where: { id: userId },
    include: {
      employee: {
        include: {
          department: true,
          manager: { include: { user: { select: { name: true } } } },
        },
      },
    },
  })

  if (!user) return error(res, '用户不存在', 404)

  success(res, {
    id: user.id,
    email: user.email,
    name: user.name,
    role: user.role,
    avatar: user.avatar,
    employee: user.employee,
  })
}
