export interface User {
  id: number
  email: string
  name: string
  role: 'ADMIN' | 'HR' | 'MANAGER' | 'EMPLOYEE'
  avatar?: string
}

export interface Employee {
  id: number
  userId: number
  employeeNo: string
  departmentId?: number
  position: string
  level: string
  entryDate: string
  phone?: string
  managerId?: number
  user: User
  department?: Department
  manager?: Employee & { user: { name: string } }
}

export interface Department {
  id: number
  name: string
  description?: string
  managerId?: number
  manager?: Employee & { user: { name: string } }
  _count?: { employees: number }
}

export interface PerformanceCycle {
  id: number
  name: string
  startDate: string
  endDate: string
  reviewStart: string
  reviewEnd: string
  status: string
  description?: string
  createdBy: number
  creator?: { name: string }
  _count?: { goals: number; results: number }
}

export interface PerformanceGoal {
  id: number
  cycleId: number
  employeeId: number
  title: string
  description?: string
  weight: number
  targetValue?: string
  actualValue?: string
  selfScore?: number
  managerScore?: number
  status: string
  employee?: Employee & { user: { name: string } }
  cycle?: { name: string }
}

export interface Evaluation {
  id: number
  evaluateeId: number
  evaluatorId: number
  cycleId: number
  type: string
  score: number
  comment?: string
  strengths?: string
  improvements?: string
  evaluatee?: Employee & { user: { name: string } }
  evaluator?: { name: string }
}

export interface PerformanceResult {
  id: number
  employeeId: number
  cycleId: number
  totalScore: number
  selfScore?: number
  superiorScore?: number
  peerScore?: number
  grade: string
  ranking?: number
  feedback?: string
  status: string
  employee?: Employee & { user: { name: string }; department?: Department }
  cycle?: { name: string }
}

export interface DashboardStats {
  totalEmployees: number
  totalDepartments: number
  activeCycles: number
  completedCycles: number
}
