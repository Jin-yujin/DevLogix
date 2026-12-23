import './assets/main.css'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import { configureAuth } from './api/axios'

const app = createApp(App)
app.use(createPinia())
const auth = useAuthStore()
configureAuth(
  () => auth.accessToken,
  () => {
    auth.logout('인증이 만료되었거나 유효하지 않습니다. 다시 로그인해 주세요.')
    if (auth.initialized && router.currentRoute.value.meta.requiresAuth) {
      router.replace('/login')
    }
  },
)
app.use(router)
app.mount('#app')
