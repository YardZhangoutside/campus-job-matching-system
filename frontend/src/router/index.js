import { createRouter, createWebHistory } from 'vue-router'

const MainLayout = () => import('@/layouts/MainLayout.vue')
const LoginView = () => import('@/views/LoginView.vue')
const RegisterView = () => import('@/views/RegisterView.vue')
const JobsView = () => import('@/views/JobsView.vue')
const JobDetailView = () => import('@/views/JobDetailView.vue')
const StudentProfileView = () => import('@/views/StudentProfileView.vue')
const StudentSkillsView = () => import('@/views/StudentSkillsView.vue')
const StudentResumesView = () => import('@/views/StudentResumesView.vue')
const StudentAssessmentsView = () => import('@/views/StudentAssessmentsView.vue')
const StudentRecommendationsView = () =>
  import('@/views/StudentRecommendationsView.vue')
const StudentFavoritesView = () => import('@/views/StudentFavoritesView.vue')
const StudentApplicationsView = () =>
  import('@/views/StudentApplicationsView.vue')
const EnterpriseProfileView = () =>
  import('@/views/EnterpriseProfileView.vue')
const EnterpriseJobsView = () => import('@/views/EnterpriseJobsView.vue')
const EnterpriseApplicationsView = () =>
  import('@/views/EnterpriseApplicationsView.vue')
const AdminDashboardView = () => import('@/views/AdminDashboardView.vue')
const AdminCompaniesView = () => import('@/views/AdminCompaniesView.vue')
const AdminJobsView = () => import('@/views/AdminJobsView.vue')

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: MainLayout,
      children: [
        {
          path: '',
          redirect: '/jobs',
        },
        {
          path: 'jobs',
          name: 'jobs',
          component: JobsView,
        },
        {
          path: 'jobs/:id',
          name: 'job-detail',
          component: JobDetailView,
        },
        {
          path: 'login',
          name: 'login',
          component: LoginView,
        },
        {
          path: 'register',
          name: 'register',
          component: RegisterView,
        },
        {
          path: 'student/profile',
          name: 'student-profile',
          component: StudentProfileView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'student/skills',
          name: 'student-skills',
          component: StudentSkillsView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'student/resumes',
          name: 'student-resumes',
          component: StudentResumesView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'student/assessments',
          name: 'student-assessments',
          component: StudentAssessmentsView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'student/recommendations',
          name: 'student-recommendations',
          component: StudentRecommendationsView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'student/favorites',
          name: 'student-favorites',
          component: StudentFavoritesView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'student/applications',
          name: 'student-applications',
          component: StudentApplicationsView,
          meta: {
            requiresAuth: true,
            role: 'STUDENT',
          },
        },
        {
          path: 'enterprise/profile',
          name: 'enterprise-profile',
          component: EnterpriseProfileView,
          meta: {
            requiresAuth: true,
            role: 'ENTERPRISE',
          },
        },
        {
          path: 'enterprise/jobs',
          name: 'enterprise-jobs',
          component: EnterpriseJobsView,
          meta: {
            requiresAuth: true,
            role: 'ENTERPRISE',
          },
        },
        {
          path: 'enterprise/applications',
          name: 'enterprise-applications',
          component: EnterpriseApplicationsView,
          meta: {
            requiresAuth: true,
            role: 'ENTERPRISE',
          },
        },
        {
          path: 'admin/dashboard',
          name: 'admin-dashboard',
          component: AdminDashboardView,
          meta: {
            requiresAuth: true,
            role: 'ADMIN',
          },
        },
        {
          path: 'admin/companies',
          name: 'admin-companies',
          component: AdminCompaniesView,
          meta: {
            requiresAuth: true,
            role: 'ADMIN',
          },
        },
        {
          path: 'admin/jobs',
          name: 'admin-jobs',
          component: AdminJobsView,
          meta: {
            requiresAuth: true,
            role: 'ADMIN',
          },
        },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.meta.requiresAuth && !token) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath,
      },
    }
  }

  if (to.meta.role) {
    try {
      const user = JSON.parse(localStorage.getItem('user') || 'null')
      if (user?.roleCode !== to.meta.role) {
        return '/jobs'
      }
    } catch {
      return '/login'
    }
  }
  return true
})

export default router
