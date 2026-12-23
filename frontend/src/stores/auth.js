import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import * as authApi from '../api/auth.js'

const storageKey = 'devlogix.accessToken'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref('')
  const user = ref(null)
  const isLoading = ref(false)
  const initialized = ref(false)
  const notice = ref('')
  const isAuthenticated = computed(() => Boolean(accessToken.value && user.value))
  let initializing

  function logout(message = '') {
    accessToken.value = ''
    user.value = null
    notice.value = message
    try {
      localStorage.removeItem(storageKey)
    } catch {
      notice.value = '브라우저 저장소에 접근할 수 없습니다. 사이트 데이터를 확인해 주세요.'
    }
  }

  async function fetchUser() {
    const token = accessToken.value
    const profile = await authApi.getProfile()
    if (token && token === accessToken.value) user.value = profile
  }

  async function updateNickname(nickname) {
    const updatedUser = await authApi.updateNickname(nickname)
    user.value = updatedUser
    return updatedUser
  }

  async function run(task) {
    if (isLoading.value) return false
    isLoading.value = true
    notice.value = ''
    try {
      await task()
      return true
    } finally {
      isLoading.value = false
    }
  }

  function initialize() {
    if (initialized.value) return
    initializing ??= run(async () => {
      try {
        accessToken.value = localStorage.getItem(storageKey) || ''
      } catch {
        throw new Error('로그인 상태를 유지하려면 브라우저의 사이트 저장소를 허용해 주세요.')
      }
      if (accessToken.value) await fetchUser()
    })
      .catch((error) => {
        // 일시적 통신 실패나 403에서는 저장된 토큰을 지우지 않는다.
        notice.value ||= error.message
      })
      .finally(() => {
        initialized.value = true
      })
    return initializing
  }

  function login(credentials) {
    return run(async () => {
      const token = await authApi.login(credentials)
      accessToken.value = token
      user.value = null
      try {
        localStorage.setItem(storageKey, token)
      } catch {
        accessToken.value = ''
        throw new Error(
          '로그인 상태를 저장할 수 없습니다. 브라우저의 사이트 저장소를 허용해 주세요.',
        )
      }
      await fetchUser()
      if (!isAuthenticated.value) throw new Error('다시 로그인해 주세요.')
    })
  }

  function signup(details) {
    return run(() => authApi.signup(details))
  }

  return {
    accessToken,
    user,
    isLoading,
    initialized,
    notice,
    isAuthenticated,
    initialize,
    login,
    signup,
    fetchUser,
    updateNickname,
    logout,
  }
})
