import { Request, Response } from 'express'
import { z } from 'zod'
import { prisma } from '../config/database'
import { success, error } from '../utils/response'

const cycleSchema = z.object({
  name: z.string().min(1),
  startDate: z.string().datetime().or(z.string()),
  endDate: z.string().datetime().or(z.string()),
  reviewStart: z.string().datetime().or(z.string()),
  reviewEnd: z.string().datetime().or(z.string()),
  description: z.string().optional(),
})

const goalSchema = z.object({
  cycleId: z.number(),
  title: z.string().min(1),
  description: z.string().optional(),
  weight: z.number().min(0).max(100),
  targetValue: z.string().optional(),
})

const evaluationSchema = z.object({
  evaluateeId: z.number(),
  cycleId: z.number(),
  type: z.enum(['SELF', 'SUPERIOR', 'PEER', 'SUBORDINATE']),
  score: z.number().min(0).max(100),
  comment: z.string().optional(),
  strengths: z.string().optional(),
  improvements: z.string().optional(),
})

export async function getCycles(req: Request, res: Response) {
  const cycles = await prisma.performanceCycle.findMany({
    include: {
      creator: { select: { name: true } },
      _count: { select: { goals: true, results: true } },
    },
    orderBy: { createdAt: 'desc' },
  })
  success(res, cycles)
}

export async function getCycleById(req: Request, res: Response) {
  const id = Number(req.params.id)
  const cycle = await prisma.performanceCycle.findUnique({
    where: { id },
    include: {
      goals: {
        include: {
          employee: { include: { user: { select: { name: true } } } },
        },
      },
      results: {
        include: {
          employee: { include: { user: { select: { name: true } }, department: true } },
        },
      },
      creator: { select: { name: true } },
    },
  })
  if (!cycle) return error(res, '考核周期不存在', 404)
  success(res, cycle)
}

export async function createCycle(req: Request, res: Response) {
  const parsed = cycleSchema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const data = parsed.data
  const userId = (req as any).user?.userId

  const cycle = await prisma.performanceCycle.create({
    data: {
      ...data,
      startDate: new Date(data.startDate),
      endDate: new Date(data.endDate),
      reviewStart: new Date(data.reviewStart),
      reviewEnd: new Date(data.reviewEnd),
      createdBy: userId,
    },
    include: { creator: { select: { name: true } } },
  })
  success(res, cycle, '创建成功', 201)
}

export async function updateCycle(req: Request, res: Response) {
  const id = Number(req.params.id)
  const parsed = cycleSchema.partial().safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const data: any = { ...parsed.data }
  if (data.startDate) data.startDate = new Date(data.startDate)
  if (data.endDate) data.endDate = new Date(data.endDate)
  if (data.reviewStart) data.reviewStart = new Date(data.reviewStart)
  if (data.reviewEnd) data.reviewEnd = new Date(data.reviewEnd)

  const cycle = await prisma.performanceCycle.update({
    where: { id },
    data,
    include: { creator: { select: { name: true } } },
  })
  success(res, cycle, '更新成功')
}

export async function updateCycleStatus(req: Request, res: Response) {
  const id = Number(req.params.id)
  const schema = z.object({ status: z.enum(['DRAFT', 'PENDING', 'APPROVED', 'ACTIVE', 'COMPLETED', 'CLOSED']) })
  const parsed = schema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const cycle = await prisma.performanceCycle.update({
    where: { id },
    data: { status: parsed.data.status },
  })

  if (parsed.data.status === 'COMPLETED') {
    await calculateResults(id)
  }

  success(res, cycle, '状态更新成功')
}

async function calculateResults(cycleId: number) {
  const goals = await prisma.performanceGoal.findMany({
    where: { cycleId },
    include: { employee: true },
  })

  const employeeScores: Record<number, { self: number[]; manager: number[] } > = {}
  for (const g of goals) {
    if (!employeeScores[g.employeeId]) employeeScores[g.employeeId] = { self: [], manager: [] }
    if (g.selfScore != null) employeeScores[g.employeeId].self.push(g.selfScore * g.weight / 100)
    if (g.managerScore != null) employeeScores[g.employeeId].manager.push(g.managerScore * g.weight / 100)
  }

  const evaluations = await prisma.evaluation.findMany({ where: { cycleId } })
  const evalScores: Record<number, Record<string, number[]>> = {}
  for (const e of evaluations) {
    if (!evalScores[e.evaluateeId]) evalScores[e.evaluateeId] = { SELF: [], SUPERIOR: [], PEER: [], SUBORDINATE: [] }
    evalScores[e.evaluateeId][e.type].push(e.score)
  }

  for (const empIdStr of Object.keys(employeeScores)) {
    const empId = Number(empIdStr)
    const s = employeeScores[empId]
    const selfScore = s.self.length ? s.self.reduce((a, b) => a + b, 0) : null
    const supScore = s.manager.length ? s.manager.reduce((a, b) => a + b, 0) : null

    const ev = evalScores[empId] || {}
    const avg = (arr: number[]) => arr.length ? arr.reduce((a, b) => a + b, 0) / arr.length : null
    const selfEval = avg(ev.SELF || [])
    const supEval = avg(ev.SUPERIOR || [])
    const peerEval = avg(ev.PEER || [])
    const subEval = avg(ev.SUBORDINATE || [])

    let total = 0
    let count = 0
    if (selfScore != null) { total += selfScore * 0.2; count++ }
    if (supScore != null) { total += supScore * 0.3; count++ }
    if (selfEval != null) { total += selfEval * 0.1; count++ }
    if (supEval != null) { total += supEval * 0.2; count++ }
    if (peerEval != null) { total += peerEval * 0.1; count++ }
    if (subEval != null) { total += subEval * 0.1; count++ }

    const totalScore = count ? Number(total.toFixed(2)) : 0
    let grade = 'E'
    if (totalScore >= 90) grade = 'A'
    else if (totalScore >= 80) grade = 'B'
    else if (totalScore >= 70) grade = 'C'
    else if (totalScore >= 60) grade = 'D'

    await prisma.performanceResult.upsert({
      where: { employeeId_cycleId: { employeeId: empId, cycleId } },
      update: { totalScore, selfScore, superiorScore: supScore, peerScore: peerEval, grade },
      create: {
        employeeId: empId,
        cycleId,
        totalScore,
        selfScore,
        superiorScore: supScore,
        peerScore: peerEval,
        grade,
      },
    })
  }
}

export async function getGoals(req: Request, res: Response) {
  const { cycleId, employeeId } = req.query
  const where: any = {}
  if (cycleId) where.cycleId = Number(cycleId)
  if (employeeId) where.employeeId = Number(employeeId)

  const goals = await prisma.performanceGoal.findMany({
    where,
    include: {
      employee: { include: { user: { select: { name: true } } } },
      cycle: { select: { name: true } },
    },
    orderBy: { createdAt: 'desc' },
  })
  success(res, goals)
}

export async function createGoal(req: Request, res: Response) {
  const parsed = goalSchema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const userId = (req as any).user?.userId
  const user = await prisma.user.findUnique({ where: { id: userId }, include: { employee: true } })
  const employeeId = user?.employee?.id || parsed.data.cycleId // fallback logic handled below

  const data = parsed.data
  const goal = await prisma.performanceGoal.create({
    data: {
      ...data,
      employeeId: (req.body.employeeId as number) || user?.employee?.id || 0,
    },
    include: {
      employee: { include: { user: { select: { name: true } } } },
      cycle: { select: { name: true } },
    },
  })
  success(res, goal, '创建成功', 201)
}

export async function updateGoal(req: Request, res: Response) {
  const id = Number(req.params.id)
  const parsed = goalSchema.partial().safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const goal = await prisma.performanceGoal.update({
    where: { id },
    data: parsed.data,
    include: {
      employee: { include: { user: { select: { name: true } } } },
      cycle: { select: { name: true } },
    },
  })
  success(res, goal, '更新成功')
}

export async function getEvaluations(req: Request, res: Response) {
  const { cycleId, evaluateeId, evaluatorId } = req.query
  const where: any = {}
  if (cycleId) where.cycleId = Number(cycleId)
  if (evaluateeId) where.evaluateeId = Number(evaluateeId)
  if (evaluatorId) where.evaluatorId = Number(evaluatorId)

  const evaluations = await prisma.evaluation.findMany({
    where,
    include: {
      evaluatee: { include: { user: { select: { name: true } } } },
      evaluator: { select: { name: true } },
    },
    orderBy: { createdAt: 'desc' },
  })
  success(res, evaluations)
}

export async function createEvaluation(req: Request, res: Response) {
  const parsed = evaluationSchema.safeParse(req.body)
  if (!parsed.success) return error(res, parsed.error.errors[0].message)

  const evaluatorId = (req as any).user?.userId
  const data = { ...parsed.data, evaluatorId }

  const existing = await prisma.evaluation.findUnique({
    where: {
      evaluateeId_evaluatorId_cycleId_type: {
        evaluateeId: data.evaluateeId,
        evaluatorId: data.evaluatorId,
        cycleId: data.cycleId,
        type: data.type,
      },
    },
  })
  if (existing) return error(res, '您已经对该员工进行过此类评价')

  const evaluation = await prisma.evaluation.create({
    data,
    include: {
      evaluatee: { include: { user: { select: { name: true } } } },
      evaluator: { select: { name: true } },
    },
  })
  success(res, evaluation, '评价提交成功', 201)
}

export async function getResults(req: Request, res: Response) {
  const { cycleId, employeeId } = req.query
  const where: any = {}
  if (cycleId) where.cycleId = Number(cycleId)
  if (employeeId) where.employeeId = Number(employeeId)

  const results = await prisma.performanceResult.findMany({
    where,
    include: {
      employee: { include: { user: { select: { name: true } }, department: true } },
      cycle: { select: { name: true } },
    },
    orderBy: { totalScore: 'desc' },
  })
  success(res, results)
}
