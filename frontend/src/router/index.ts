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
    {
      path: '/verify/records/:id/print',
      name: 'verify-record-print',
      component: () => import('@/views/verify/VerifyRecordPrintView.vue'),
      meta: { requiresAuth: true, title: '核验结果打印' },
    },
    /* 管理员模块（新版管理端：7 大核心运维工作台） */
    {
      path: '/admin',
      redirect: '/admin/dashboard',
    },
    {
      path: '/admin/dashboard',
      name: 'admin-dashboard',
      component: () => import('@/views/admin/DashboardView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '运营看板' },
    },
    {
      path: '/admin/brands',
      name: 'admin-brands',
      component: () => import('@/views/admin/BrandPolicyListView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '品牌政策与官方通道' },
    },
    {
      path: '/admin/models',
      name: 'admin-models',
      component: () => import('@/views/admin/ModelCatalogListView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '机型与备件报价库' },
    },
    {
      path: '/admin/models/new',
      name: 'admin-model-create',
      component: () => import('@/views/admin/ModelEditView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '新增机型档案' },
    },
    {
      path: '/admin/models/:modelId',
      name: 'admin-model-edit',
      component: () => import('@/views/admin/ModelEditView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '编辑机型档案' },
    },
    {
      path: '/admin/recalls',
      name: 'admin-recalls',
      component: () => import('@/views/admin/RecallProgramListView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '召回与通病特例' },
    },
    {
      path: '/admin/decision-config',
      name: 'admin-decision-config',
      component: () => import('@/views/admin/DecisionConfigView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '决策与折旧参数配置' },
    },
    {
      path: '/admin/unmatched-queue',
      name: 'admin-unmatched-queue',
      component: () => import('@/views/admin/UnmatchedQueueView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '未命中机型队列' },
    },
    {
      path: '/admin/audit-logs',
      name: 'admin-audit-logs',
      component: () => import('@/views/admin/AuditLogListView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true, title: '核验记录审计' },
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

  // 0) 首页对全部角色开放：应用内左上角品牌标识指向 `/`，这里不能再把管理员弹回 /admin。
  //    管理员登录后的落点由登录页按角色决定（/admin/rules），不依赖本处拦截。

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
