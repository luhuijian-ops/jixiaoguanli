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
import EvaluationProgressPage from '../views/EvaluationProgressPage.vue'
import DistributionRulePage from '../views/DistributionRulePage.vue'
import DistributionCheckPage from '../views/DistributionCheckPage.vue'
import AppealPage from '../views/AppealPage.vue'
import NotificationCenter from '../views/NotificationCenter.vue'
import AuditLogPage from '../views/AuditLogPage.vue'
import InterviewPage from '../views/InterviewPage.vue'
import ImprovementPlanPage from '../views/ImprovementPlanPage.vue'
import PerformanceArchivePage from '../views/PerformanceArchivePage.vue'
import TalentGridPage from '../views/TalentGridPage.vue'
import TrendAnalysisPage from '../views/TrendAnalysisPage.vue'
import TurnoverRiskPage from '../views/TurnoverRiskPage.vue'
import DataPermissionPage from '../views/DataPermissionPage.vue'
import EvaluationWeightPage from '../views/EvaluationWeightPage.vue'
import AssessmentTemplatePage from '../views/AssessmentTemplatePage.vue'
import CalibrationMeetingPage from '../views/CalibrationMeetingPage.vue'
import BonusConfigPage from '../views/BonusConfigPage.vue'
import WorkReportPage from '../views/WorkReportPage.vue'
import WorkReportReviewPage from '../views/WorkReportReviewPage.vue'
import UserList from '../views/UserList.vue'
import WorkflowDefinitionPage from '../views/WorkflowDefinitionPage.vue'
import MyTaskPage from '../views/MyTaskPage.vue'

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
      { path: 'evaluation-progress', component: EvaluationProgressPage },
      { path: 'distribution-rules', component: DistributionRulePage },
      { path: 'distribution-check', component: DistributionCheckPage },
      { path: 'appeals', component: AppealPage },
      { path: 'interviews', component: InterviewPage },
      { path: 'improvement-plans', component: ImprovementPlanPage },
      { path: 'performance-archive', component: PerformanceArchivePage },
      { path: 'talent-grid', component: TalentGridPage },
      { path: 'trend-analysis', component: TrendAnalysisPage },
      { path: 'turnover-risks', component: TurnoverRiskPage },
      { path: 'notifications', component: NotificationCenter },
      { path: 'audit-logs', component: AuditLogPage },
      { path: 'data-permissions', component: DataPermissionPage },
      { path: 'evaluation-weights', component: EvaluationWeightPage },
      { path: 'assessment-templates', component: AssessmentTemplatePage },
      { path: 'calibration-meetings', component: CalibrationMeetingPage },
      { path: 'bonus-configs', component: BonusConfigPage },
      { path: 'work-reports', component: WorkReportPage },
      { path: 'work-reports/review', component: WorkReportReviewPage },
      { path: 'users', component: UserList },
      { path: 'workflow-definitions', component: WorkflowDefinitionPage },
      { path: 'my-tasks', component: MyTaskPage },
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
