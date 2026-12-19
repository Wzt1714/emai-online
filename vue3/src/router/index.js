import { createRouter, createWebHistory } from 'vue-router'
import AppShell from '../components/AppShell.vue'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { title: '登录', public: true },
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
      meta: { title: '注册', public: true },
    },
    {
      path: '/mail/view/:id',
      name: 'mail-view',
      component: () => import('../views/MailViewerView.vue'),
      meta: { title: '邮件查看', requiresAuth: true },
    },
    {
      path: '/',
      component: AppShell,
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          redirect: 'mail/inbox',
        },
        {
          path: 'mail/inbox',
          name: 'mail-inbox',
          component: () => import('../views/MailInboxView.vue'),
          meta: { title: '收件箱', requiresAuth: true },
        },
        {
          path: 'mail/detail/:id',
          name: 'mail-detail',
          component: () => import('../views/MailDetailView.vue'),
          meta: { title: '邮件详情', requiresAuth: true },
        },
        {
          path: 'mail/compose',
          name: 'mail-compose',
          component: () => import('../views/MailComposeView.vue'),
          meta: { title: '写邮件', requiresAuth: true },
        },
        {
          path: 'inbox/manage',
          name: 'inbox-manage',
          component: () => import('../views/InboxManageView.vue'),
          meta: { title: '收件箱管理', requiresAuth: true },
        },
        {
          path: 'settings/notify',
          name: 'settings-notify',
          component: () => import('../views/NotifySettingsView.vue'),
          meta: { title: '通知设置', requiresAuth: true },
        },
        {
          path: 'settings/webhook',
          name: 'settings-webhook',
          component: () => import('../views/WebhookSettingsView.vue'),
          meta: { title: 'Webhook 设置', requiresAuth: true },
        },
      ],
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/mail/inbox',
    },
  ],
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)

  if (requiresAuth && !auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if ((to.name === 'login' || to.name === 'register') && auth.isAuthenticated) {
    return { name: 'mail-inbox' }
  }

  return true
})

export default router
