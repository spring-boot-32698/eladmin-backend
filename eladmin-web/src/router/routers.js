import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'
import { t as $t } from '@/i18n'

export const constantRouterMap = [
  {
    path: '/login',
    meta: { title: $t('router.routers.login'), noCache: true },
    component: () => import('@/views/login.vue'),
    hidden: true
  },
  {
    path: '/404',
    component: () => import('@/views/features/404.vue'),
    hidden: true
  },
  {
    path: '/401',
    component: () => import('@/views/features/401.vue'),
    hidden: true
  },
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/features/redirect.vue')
      }
    ]
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        component: () => import('@/views/home.vue'),
        name: 'Dashboard',
        meta: { title: $t('common.home'), icon: 'index', affix: true }
      }
    ]
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'center',
        component: () => import('@/views/system/user/center.vue'),
        name: '个人中心',
        meta: { title: $t('common.profile') }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: () => ({ top: 0 }),
  routes: constantRouterMap
})

export default router
