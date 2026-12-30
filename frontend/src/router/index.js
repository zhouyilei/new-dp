import { createRouter, createWebHistory } from 'vue-router'
import { getStoredToken } from '@/api/http'

const routes = [
  {
    path: '/',
    name: 'home',
    component: () => import('@/views/HomeView.vue'),
    meta: { title: '发现好店' }
  },
  {
    path: '/shop/:id',
    name: 'shop-detail',
    component: () => import('@/views/ShopDetailView.vue'),
    meta: { title: '商铺详情' }
  },
  {
    path: '/seckill',
    name: 'seckill-hub',
    component: () => import('@/views/SeckillHubView.vue'),
    meta: { title: '秒杀专场' }
  },
  {
    path: '/seckill/:id',
    name: 'seckill-detail',
    component: () => import('@/views/SeckillDetailView.vue'),
    meta: { title: '秒杀详情' }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', bare: true }
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('@/views/ProfileView.vue'),
    meta: { title: '个人中心', requiresAuth: true }
  },
  {
    path: '/console',
    name: 'console',
    component: () => import('@/views/ConsoleView.vue'),
    meta: { title: '商家工具' }
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0, behavior: 'instant' }
  }
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !getStoredToken()) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  document.title = to.meta.title ? `${to.meta.title} · 拾味` : '拾味 · 本地生活'
  return true
})

export default router
