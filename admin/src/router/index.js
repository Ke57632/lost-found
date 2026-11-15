import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: () => import('../layout/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '数据概览' }
      },
      {
        path: 'lost',
        name: 'lost',
        component: () => import('../views/LostList.vue'),
        meta: { title: '失物管理' }
      },
      {
        path: 'found',
        name: 'found',
        component: () => import('../views/FoundList.vue'),
        meta: { title: '拾物管理' }
      },
      {
        path: 'match',
        name: 'match',
        component: () => import('../views/MatchList.vue'),
        meta: { title: '匹配记录' }
      },
      {
        path: 'user',
        name: 'user',
        component: () => import('../views/UserList.vue'),
        meta: { title: '用户管理' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('lf_admin_token')
  if (!token && to.path !== '/login') {
    return { path: '/login' }
  }
  if (token && to.path === '/login') {
    return { path: '/dashboard' }
  }
  return true
})

export default router
