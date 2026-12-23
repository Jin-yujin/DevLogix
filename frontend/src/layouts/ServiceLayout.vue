<script setup>
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppBrand from '../components/AppBrand.vue'
import AppIcon from '../components/AppIcon.vue'
import { useAuthStore } from '../stores/auth'
import { pages } from '../router/pages'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const dismiss = ref(null)
const trigger = ref(null)
const profileTrigger = ref(null)
const profileMenuOpen = ref(false)
const open = ref(
  typeof window !== 'undefined' && window.matchMedia('(min-width: 761px)').matches,
)
let mobile

async function closeMenu() {
  if (!open.value) return
  closeProfileMenu()
  open.value = false
  await nextTick()
  trigger.value?.focus()
}
async function toggleMenu() {
  if (open.value) {
    await closeMenu()
    return
  }

  open.value = true
  await nextTick()
  dismiss.value?.focus()
}
function closeMobileMenu() {
  if (mobile?.matches) closeMenu()
}
function syncViewport(event) {
  closeProfileMenu()
  open.value = !event.matches
}
function logout() {
  profileMenuOpen.value = false
  auth.logout()
  router.replace('/login')
}
function closeProfileMenu() {
  profileMenuOpen.value = false
}
function selectProfileLink() {
  closeProfileMenu()
  closeMobileMenu()
}
function dismissProfileMenu(event) {
  if (!profileMenuOpen.value) return
  event.stopPropagation()
  closeProfileMenu()
  profileTrigger.value?.focus()
}
function closeMenus() {
  closeProfileMenu()
  closeMenu()
}
watch(() => route.path, () => {
  closeProfileMenu()
  closeMobileMenu()
})
onMounted(() => {
  mobile = window.matchMedia('(max-width: 760px)')
  syncViewport(mobile)
  mobile.addEventListener('change', syncViewport)
})
onUnmounted(() => mobile?.removeEventListener('change', syncViewport))
</script>

<template>
  <div class="workspace" :class="{ open }" @keydown.esc="closeMenus">
    <div v-if="open && mobile?.matches" class="scrim" aria-hidden="true" @click="closeMenu"></div>
    <aside id="sidebar" aria-label="서비스 메뉴">
      <header>
        <AppBrand />
        <button ref="dismiss" class="icon-button sidebar-dismiss" aria-label="메뉴 닫기" @click="closeMenu">
          <AppIcon name="close" />
        </button>
      </header>
      <nav aria-label="주 메뉴">
        <RouterLink
          v-for="page in pages"
          :class="{
            'router-link-active': route.meta.recordPage && page.path === 'troubleshootings',
          }"
          :key="page.path"
          :to="'/' + page.path"
          @click="closeMobileMenu"
        >
          <AppIcon :name="page.icon" />{{ page.label }}
        </RouterLink>
      </nav>
      <footer>
        <div class="profile-menu-container" @keydown.esc="dismissProfileMenu">
          <button
            ref="profileTrigger"
            class="profile-toggle"
            type="button"
            aria-controls="profile-menu"
            :aria-expanded="profileMenuOpen"
            @click="profileMenuOpen = !profileMenuOpen"
          >
            <span class="avatar">{{ Array.from(auth.user?.nickname || '')[0] }}</span>
            <strong :title="auth.user?.nickname">{{ auth.user?.nickname }}</strong>
            <AppIcon class="profile-caret" name="chevron-up" />
          </button>
          <div v-if="profileMenuOpen" id="profile-menu" class="profile-menu">
            <RouterLink to="/mypage" @click="selectProfileLink">
              <AppIcon name="user" /> 마이페이지
            </RouterLink>
            <RouterLink to="/password-change" @click="selectProfileLink">
              <AppIcon name="lock" /> 비밀번호 변경
            </RouterLink>
            <RouterLink to="/trash" @click="selectProfileLink">
              <AppIcon name="trash" /> 휴지통
            </RouterLink>
            <button type="button" @click="logout">
              <AppIcon name="logout" /> 로그아웃
            </button>
          </div>
        </div>
      </footer>
    </aside>
    <main>
      <header>
        <button
          class="icon-button sidebar-toggle"
          ref="trigger"
          :aria-label="open ? '메뉴 닫기' : '메뉴 열기'"
          aria-controls="sidebar"
          :aria-expanded="open"
          @click="toggleMenu"
        >
          <AppIcon name="menu" />
        </button>
        <h1>{{ route.meta.title }}</h1>
      </header>
      <RouterView :key="route.meta.recordPage ? route.fullPath : route.path" />
    </main>
  </div>
</template>
