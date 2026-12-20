import { createRouter, createWebHistory, createMemoryHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import AuthView from '../views/AuthView.vue'
import ServiceLayout from '../layouts/ServiceLayout.vue'
import PlaceholderView from '../views/PlaceholderView.vue'
import NotFoundView from '../views/NotFoundView.vue'
import TroubleshootingList from '../views/TroubleshootingList.vue'
import TroubleshootingForm from '../views/TroubleshootingForm.vue'
import TroubleshootingDetail from '../views/TroubleshootingDetail.vue'
import { pages } from './pages'

const router = createRouter({
  history: import.meta.env.SSR ? createMemoryHistory() : createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/login', component: AuthView, meta: { guest: true, title: '로그인' } },
    {
      path: '/signup',
      component: AuthView,
      props: { signup: true },
      meta: { guest: true, title: '회원가입' },
    },
    {
      path: '/',
      component: ServiceLayout,
      redirect: '/dashboard',
      meta: { requiresAuth: true },
      children: [
        ...pages.map((page) => ({
          path: page.path,
          component: ['troubleshootings', 'favorites'].includes(page.path)
            ? TroubleshootingList
            : PlaceholderView,
          props: page.path === 'favorites' ? { favorites: true } : undefined,
          meta: page,
        })),
        {
          path: 'troubleshootings/new',
          component: TroubleshootingForm,
          meta: { title: '새 트러블슈팅 작성', recordPage: true },
        },
        {
          path: 'troubleshootings/:id',
          component: TroubleshootingDetail,
          meta: { title: '트러블슈팅 상세', recordPage: true },
        },
        {
          path: 'troubleshootings/:id/edit',
          component: TroubleshootingForm,
          meta: { title: '트러블슈팅 수정', recordPage: true },
        },
      ],
    },
    {
      path: '/:pathMatch(.*)*',
      component: NotFoundView,
      meta: { title: '페이지를 찾을 수 없습니다' },
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  await auth.initialize()
  if (to.meta.requiresAuth && !auth.isAuthenticated) return '/login'
  if (to.meta.guest && auth.isAuthenticated) return '/dashboard'
})

router.afterEach((to, from, failure) => {
  if (!failure && !import.meta.env.SSR) document.title = to.meta.title + ' · DevLogix'
})

export default router
