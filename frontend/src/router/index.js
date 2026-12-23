
import { createRouter, createWebHistory, createMemoryHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

import AuthView from '../views/AuthView.vue'
import ServiceLayout from '../layouts/ServiceLayout.vue'
import PlaceholderView from '../views/PlaceholderView.vue'
import NotFoundView from '../views/NotFoundView.vue'

import TroubleshootingList from '../views/TroubleshootingList.vue'
import TroubleshootingForm from '../views/TroubleshootingForm.vue'
import TroubleshootingDetail from '../views/TroubleshootingDetail.vue'

import ErrorList from '../views/ErrorList.vue'
import ErrorForm from '../views/ErrorForm.vue'
import ErrorDetail from '../views/ErrorDetail.vue'
import DashboardView from '../views/DashboardView.vue'
import MyPageView from '../views/MyPageView.vue'
import PasswordChangeView from '../views/PasswordChangeView.vue'
import PrintReportView from '../views/PrintReportView.vue'
import TrashView from '../views/TrashView.vue'
import GrowthReportView from '../views/GrowthReportView.vue'

import { pages } from './pages'

const pageComponents = {
  dashboard: DashboardView,
  errors: ErrorList,
  troubleshootings: TroubleshootingList,
  favorites: TroubleshootingList,
  'growth-report': GrowthReportView,
}

const router = createRouter({
  history: import.meta.env.SSR
    ? createMemoryHistory()
    : createWebHistory(import.meta.env.BASE_URL),

  routes: [
    {
      path: '/login',
      component: AuthView,
      meta: {
        guest: true,
        title: '로그인',
      },
    },
    {
      path: '/signup',
      component: AuthView,
      props: { signup: true },
      meta: {
        guest: true,
        title: '회원가입',
      },
    },
    {
      path: '/',
      component: ServiceLayout,
      redirect: '/dashboard',
      meta: { requiresAuth: true },

      children: [
        ...pages.map((page) => ({
          path: page.path,
          component:
            pageComponents[page.path] || PlaceholderView,
          props:
            page.path === 'favorites'
              ? { favorites: true }
              : undefined,
          meta: page,
        })),

        {
          path: 'mypage',
          component: MyPageView,
          meta: { title: '마이페이지' },
        },
        {
          path: 'trash',
          component: TrashView,
          meta: { title: '휴지통' },
        },
        {
          path: 'password-change',
          component: PasswordChangeView,
          meta: { title: '비밀번호 변경' },
        },
        {
          path: 'reports/:kind/:id',
          component: PrintReportView,
          meta: { title: '보고서 인쇄 / PDF 저장' },
        },

        // 에러 등록
        {
          path: 'errors/new',
          component: ErrorForm,
          meta: { title: '새 에러 등록' },
        },

        // 에러 상세 및 AI 분석
        {
          path: 'errors/:id',
          component: ErrorDetail,
          meta: { title: '에러 상세' },
        },

        // 에러 수정
        {
          path: 'errors/:id/edit',
          component: ErrorForm,
          meta: { title: '에러 수정' },
        },

        // 기존 트러블슈팅 작성
        {
          path: 'troubleshootings/new',
          component: TroubleshootingForm,
          meta: {
            title: '새 트러블슈팅 작성',
            recordPage: true,
          },
        },

        // 기존 트러블슈팅 상세
        {
          path: 'troubleshootings/:id',
          component: TroubleshootingDetail,
          meta: {
            title: '트러블슈팅 상세',
            recordPage: true,
          },
        },

        // 기존 트러블슈팅 수정
        {
          path: 'troubleshootings/:id/edit',
          component: TroubleshootingForm,
          meta: {
            title: '트러블슈팅 수정',
            recordPage: true,
          },
        },
      ],
    },

    {
      path: '/:pathMatch(.*)*',
      component: NotFoundView,
      meta: {
        title: '페이지를 찾을 수 없습니다',
      },
    },
  ],
})

// 기존 로그인 및 인증 처리 유지
router.beforeEach(async (to) => {
  const auth = useAuthStore()

  await auth.initialize()

  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    return '/login'
  }

  if (to.meta.guest && auth.isAuthenticated) {
    return '/dashboard'
  }
})

router.afterEach((to, from, failure) => {
  if (!failure && !import.meta.env.SSR) {
    document.title = to.meta.title + ' · DevLogix'
  }
})

export default router
