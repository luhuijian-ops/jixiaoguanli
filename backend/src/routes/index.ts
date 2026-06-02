import { Router } from 'express'
import { authMiddleware, roleMiddleware } from '../middleware/auth'
import * as authController from '../controllers/authController'
import * as employeeController from '../controllers/employeeController'
import * as performanceController from '../controllers/performanceController'
import * as dashboardController from '../controllers/dashboardController'

const router = Router()

// Auth
router.post('/auth/login', authController.login)
router.post('/auth/register', authController.register)
router.get('/auth/me', authMiddleware, authController.getMe)

// Employees
router.get('/employees', authMiddleware, employeeController.getEmployees)
router.get('/employees/:id', authMiddleware, employeeController.getEmployeeById)
router.post('/employees', authMiddleware, roleMiddleware('ADMIN', 'HR'), employeeController.createEmployee)
router.put('/employees/:id', authMiddleware, roleMiddleware('ADMIN', 'HR'), employeeController.updateEmployee)
router.delete('/employees/:id', authMiddleware, roleMiddleware('ADMIN', 'HR'), employeeController.deleteEmployee)

// Departments
router.get('/departments', authMiddleware, employeeController.getDepartments)
router.post('/departments', authMiddleware, roleMiddleware('ADMIN', 'HR'), employeeController.createDepartment)
router.put('/departments/:id', authMiddleware, roleMiddleware('ADMIN', 'HR'), employeeController.updateDepartment)
router.delete('/departments/:id', authMiddleware, roleMiddleware('ADMIN', 'HR'), employeeController.deleteDepartment)

// Performance Cycles
router.get('/cycles', authMiddleware, performanceController.getCycles)
router.get('/cycles/:id', authMiddleware, performanceController.getCycleById)
router.post('/cycles', authMiddleware, roleMiddleware('ADMIN', 'HR'), performanceController.createCycle)
router.put('/cycles/:id', authMiddleware, roleMiddleware('ADMIN', 'HR'), performanceController.updateCycle)
router.patch('/cycles/:id/status', authMiddleware, roleMiddleware('ADMIN', 'HR'), performanceController.updateCycleStatus)

// Goals
router.get('/goals', authMiddleware, performanceController.getGoals)
router.post('/goals', authMiddleware, performanceController.createGoal)
router.put('/goals/:id', authMiddleware, performanceController.updateGoal)

// Evaluations
router.get('/evaluations', authMiddleware, performanceController.getEvaluations)
router.post('/evaluations', authMiddleware, performanceController.createEvaluation)

// Results
router.get('/results', authMiddleware, performanceController.getResults)

// Dashboard
router.get('/dashboard/stats', authMiddleware, dashboardController.getDashboardStats)
router.get('/dashboard/departments', authMiddleware, dashboardController.getDepartmentStats)
router.get('/dashboard/grades', authMiddleware, dashboardController.getGradeDistribution)
router.get('/dashboard/activities', authMiddleware, dashboardController.getRecentActivities)

export default router
