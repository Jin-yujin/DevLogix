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
const open = ref(false)

async function openMenu() {
  open.value = true
  await nextTick()
  dismiss.value?.focus()
}
async function closeMenu() {
  if (!open.value) return
  open.value = false
  await nextTick()
  trigger.value?.focus()
}
function logout() {
  auth.logout()
  router.replace('/login')
}
watch(() => route.path, closeMenu)
let mobile
onMounted(() => {
  mobile = window.matchMedia('(max-width: 760px)')
  mobile.addEventListener('change', closeMenu)
})
onUnmounted(() => mobile?.removeEventListener('change', closeMenu))
</script>

<template>
  <div class="workspace" :class="{ open }" @keydown.esc="closeMenu">
    <div v-if="open" class="scrim" aria-hidden="true" @click="closeMenu"></div>
    <aside id="sidebar" aria-label="서비스 메뉴">
      <header>
        <AppBrand />
        <button ref="dismiss" class="icon-button mobile" aria-label="메뉴 닫기" @click="closeMenu">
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
          @click="closeMenu"
        >
          <AppIcon :name="page.icon" />{{ page.label }}
        </RouterLink>
      </nav>
      <footer>
        <span class="avatar">{{ Array.from(auth.user?.nickname || '')[0] }}</span>
        <strong>{{ auth.user?.nickname }}</strong>
        <button aria-label="로그아웃" title="로그아웃" class="icon-button" @click="logout">
          <AppIcon name="logout" />
        </button>
      </footer>
    </aside>
    <main :inert="open">
      <header>
        <button
          class="icon-button mobile"
          ref="trigger"
          aria-label="메뉴 열기"
          aria-controls="sidebar"
          :aria-expanded="open"
          @click="openMenu"
        >
          <AppIcon name="menu" />
        </button>
        <h1>{{ route.meta.title }}</h1>
      </header>
      <RouterView :key="route.meta.recordPage ? route.fullPath : route.path" />
    </main>
  </div>
</template>
