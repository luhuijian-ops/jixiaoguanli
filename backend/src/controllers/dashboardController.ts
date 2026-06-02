import { Request, Response } from 'express'
import { prisma } from '../config/database'
import { success } from '../utils/response'

export async function getDashboardStats(req: Request, res: Response) {
  const [totalEmployees, totalDepartments, activeCycles, completedCycles] = await Promise.all([
    prisma.employee.count(),
    prisma.department.count(),
    prisma.performanceCycle.count({ where: { status: { in: ['ACTIVE', 'APPROVED'] } } }),
    prisma.performanceCycle.count({ where: { status: 'COMPLETED' } }),
  ])

  success(res, {
    totalEmployees,
    totalDepartments,
    activeCycles,
    completedCycles,
  })
}

export async function getDepartmentStats(req: Request, res: Response) {
  const { cycleId } = req.query
  const cycleIdNum = cycleId ? Number(cycleId) : undefined

  const departments = await prisma.department.findMany({
    include: {
      employees: {
        include: {
          results: cycleIdNum ? { where: { cycleId: cycleIdNum } } : { take: 1, orderBy: { createdAt: 'desc' } },
          user: { select: { name: true } },
        },
      },
    },
  })

  const stats = departments.map((dept) => {
    const scores = dept.employees
      .flatMap((e) => e.results)
      .map((r) => r.totalScore)
      .filter((s) => s != null)
    const avgScore = scores.length ? Number((scores.reduce((a, b) => a + b, 0) / scores.length).toFixed(2)) : 0
    return {
      departmentId: dept.id,
      departmentName: dept.name,
      employeeCount: dept.employees.length,
      avgScore,
    }
  })

  success(res, stats)
}

export async function getGradeDistribution(req: Request, res: Response) {
  const { cycleId } = req.query
  const where = cycleId ? { cycleId: Number(cycleId) } : {}

  const results = await prisma.performanceResult.findMany({
    where,
    select: { grade: true },
  })

  const distribution: Record<string, number> = { A: 0, B: 0, C: 0, D: 0, E: 0 }
  for (const r of results) {
    distribution[r.grade] = (distribution[r.grade] || 0) + 1
  }

  success(res, distribution)
}

export async function getRecentActivities(req: Request, res: Response) {
  const [recentGoals, recentEvaluations, recentResults] = await Promise.all([
    prisma.performanceGoal.findMany({
      take: 5,
      orderBy: { createdAt: 'desc' },
      include: { employee: { include: { user: { select: { name: true } } } }, cycle: { select: { name: true } } },
    }),
    prisma.evaluation.findMany({
      take: 5,
      orderBy: { createdAt: 'desc' },
      include: { evaluatee: { include: { user: { select: { name: true } } } }, evaluator: { select: { name: true } } },
    }),
    prisma.performanceResult.findMany({
      take: 5,
      orderBy: { createdAt: 'desc' },
      include: { employee: { include: { user: { select: { name: true } } } }, cycle: { select: { name: true } } },
    }),
  ])

  success(res, {
    recentGoals,
    recentEvaluations,
    recentResults,
  })
}
