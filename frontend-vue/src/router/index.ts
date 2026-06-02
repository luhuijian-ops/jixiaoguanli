import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import Login from '../views/Login.vue'
import Layout from '../views/Layout.vue'
import Dashboard from '../views/Dashboard.vue'
import EmployeeList from '../views/EmployeeList.vue'
import PerformancePage from '../views/PerformancePage.vue'
import EvaluationPage from '../views/EvaluationPage.vue'
import ReportPage from '../views/ReportPage.vue'
import KpiTemplateList from '../views/KpiTemplateList.vue'
import GoalChangePage from '../views/GoalChangePage.vue'
import EvaluationMatrixPage from '../views/EvaluationMatrixPage.vue'
import AppealPage from '../views/AppealPage.vue'
import NotificationCenter from '../views/NotificationCenter.vue'

const routes = [
  { path: '/login', name: 'Login', component: Login },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: Dashboard },
      { path: 'employees', component: EmployeeList },
      { path: 'performance', component: PerformancePage },
      { path: 'evaluation', component: EvaluationPage },
      { path: 'reports', component: ReportPage },
      { path: 'kpi-templates', component: KpiTemplateList },
      { path: 'goal-changes', component: GoalChangePage },
      { path: 'evaluation-matrices', component: EvaluationMatrixPage },
      { path: 'appeals', component: AppealPage },
      { path: 'notifications', component: NotificationCenter },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.path !== '/login' && !auth.token) {
    return '/login'
  }
})

export default router
