import { createRouter, createWebHistory } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import { isLoggedIn } from '@/api/request'
import { useUserStore } from '@/stores/user'

declare module 'vue-router' {
  interface RouteMeta {
    /** 需要登录才能访问，未登录时跳转登录页并带上回跳地址 */
    requiresAuth?: boolean
    /** 需要管理员权限 */
    requiresAdmin?: boolean
    /** 页面顶栏面包屑标题 */
    title?: string
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    if (to.hash) {
      return {
        el: to.hash,
        top: 72,
      }
    }
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'landing',
      component: () => import('@/views/LandingView.vue'),
    },
    {
      path: '/assets',
      name: 'asset-list',
      component: () => import('@/views/asset/AssetListView.vue'),
      meta: { requiresAuth: true, title: '设备档案' },
    },
    {
      path: '/assets/new',
      name: 'asset-create',
      component: () => import('@/views/asset/AssetFormView.vue'),
      meta: { requiresAuth: true, title: '新建档案' },
    },
    {
      path: '/assets/:id',
      name: 'asset-detail',
      component: () => import('@/views/asset/AssetDetailView.vue'),
      meta: { requiresAuth: true, title: '档案详情' },
    },
    {
      path: '/assets/:id/edit',
      name: 'asset-edit',
      component: () => import('@/views/asset/AssetFormView.vue'),
      meta: { requiresAuth: true, title: '编辑档案' },
    },
    /* 保修核验 */
    {
      path: '/verify/:assetId?',
      name: 'verify-workflow',
      component: () => import('@/views/verify/VerifyWorkflowView.vue'),
      meta: { requiresAuth: true, title: '保修核验' },
    },
    {
      path: '/verify/records',
      name: 'verify-record-list',
      component: () => import('@/views/verify/VerifyRecordListView.vue'),
      meta: { requiresAuth: true, title: '核验记录' },
    },
    {
      path: '/verify/records/:id',
      name: 'verify-record-detail',
      component: () => import('@/views/verify/VerifyRecordDetailView.vue'),
      meta: { requiresAuth: true, title: '记录详情' },
    },
    /* 管理员模块 */
    {
      path: '/admin/rules',
      name: 'admin-rule-list',
      component: () => import('@/views/admin/RuleListView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '保修规则库' },
    },
    {
      path: '/admin/rules/new',
      name: 'admin-rule-create',
      component: () => import('@/views/admin/RuleEditView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '新建规则' },
    },
    {
      path: '/admin/rules/:id',
      name: 'admin-rule-detail',
      component: () => import('@/views/admin/RuleEditView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '规则详情' },
    },
    {
      path: '/admin/channels',
      name: 'admin-channel-list',
      component: () => import('@/views/admin/ChannelListView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '官方售后渠道' },
    },
    {
      path: '/admin/channels/new',
      name: 'admin-channel-create',
      component: () => import('@/views/admin/ChannelEditView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '新建渠道' },
    },
    {
      path: '/admin/channels/:id',
      name: 'admin-channel-detail',
      component: () => import('@/views/admin/ChannelEditView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '渠道详情' },
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('@/views/RegisterView.vue'),
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { title: '页面不存在' },
    },
  ],
})

router.beforeEach(async (to) => {
  const loggedIn = isLoggedIn()

  // 0) 管理员访问 Landing 自动跳转管理端
  if (to.name === 'landing' && loggedIn) {
    const userStore = useUserStore()
    if (userStore.user?.role === 'ADMIN') {
      return { path: '/admin/rules' }
    }
  }

  // 1) 未登录访问 /admin/** —— 先要求登录，避免用 404 探测管理端路径
  if (!loggedIn && (to.path === '/admin' || to.path.startsWith('/admin/'))) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  // 2) 其它需要登录的页面（现状保留）
  if (to.meta.requiresAuth && !loggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  // 3) 管理员校验（现状保留，判定条件与跳转目标都不许改）
  if (to.meta.requiresAdmin) {
    const userStore = useUserStore()
    if (!userStore.user && isLoggedIn()) {
      try {
        await userStore.fetchMe()
      } catch {
        return { name: 'login', query: { redirect: to.fullPath } }
      }
    }
    if (userStore.user?.role !== 'ADMIN') {
      return { path: '/assets' }
    }
  }

  return true
})

router.afterEach((to) => {
  const t = to.meta.title
  document.title = t ? `${t} · ${BRAND_NAME}` : BRAND_NAME
})

export default router
