import { createRouter, createWebHistory } from 'vue-router'

const MainLayout = () => import('@/layouts/MainLayout.vue')
const PagePlaceholder = () => import('@/views/PagePlaceholder.vue')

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
          component: PagePlaceholder,
          props: {
            title: '岗位中心',
            description: '岗位搜索、筛选、分页和岗位详情将在这里展示。',
          },
        },
        {
          path: 'login',
          name: 'login',
          component: PagePlaceholder,
          props: {
            title: '用户登录',
            description: '登录页面将在下一步实现。',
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
