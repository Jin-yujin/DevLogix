import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
import { test } from 'node:test'
import { createPinia, setActivePinia } from 'pinia'
import { createServer } from 'vite'
import { createSSRApp } from 'vue'
import { renderToString } from 'vue/server-renderer'

// 실제 라우터와 스토어를 사용하고 HTTP 전송과 브라우저 저장소만 대체한다.
test('회원 인증과 라우팅', async (t) => {
  const vite = await createServer({ server: { middlewareMode: true, hmr: false } })
  t.after(() => vite.close())
  const storage = new Map()
  Object.defineProperty(globalThis, 'localStorage', {
    configurable: true,
    value: {
      getItem: (key) => storage.get(key),
      setItem: (key, value) => storage.set(key, value),
      removeItem: (key) => storage.delete(key),
    },
  })
  const { default: router } = await vite.ssrLoadModule('/src/router/index.js')
  const { useAuthStore } = await vite.ssrLoadModule('/src/stores/auth.js')
  const { default: api, configureAuth } = await vite.ssrLoadModule('/src/api/axios.js')
  const { changePassword } = await vite.ssrLoadModule('/src/api/auth.js')
  const freshStore = () => {
    setActivePinia(createPinia())
    return useAuthStore()
  }
  let auth = freshStore()
  const { default: App } = await vite.ssrLoadModule('/src/App.vue')
  const render = async () => renderToString(createSSRApp(App).use(router))
  let profile = { id: 1, email: 'member@example.com', nickname: 'Developer' }
  const password = randomUUID()
  const token = randomUUID()
  const credentials = { email: profile.email, password }
  let status = 200
  let requests = 0
  configureAuth(
    () => auth.accessToken,
    () => auth.logout(),
  )
  api.defaults.adapter = async (config) => {
    requests++
    const { url, method, headers, data } = config
    assert.equal(config.baseURL, '/api')
    if (url === '/users/me' && method === 'get') {
      assert.equal(headers.get('Authorization'), 'Bearer ' + token)
    } else if (url === '/users/me' && method === 'put') {
      assert.equal(headers.get('Authorization'), 'Bearer ' + token)
      assert.deepEqual(JSON.parse(data), { nickname: 'Updated Developer' })
      profile = { ...profile, nickname: 'Updated Developer' }
    } else if (url === '/users/me/password') {
      assert.equal(method, 'post')
      assert.equal(headers.get('Authorization'), 'Bearer ' + token)
      assert.deepEqual(JSON.parse(data), {
        currentPassword: password,
        newPassword: 'new-password',
        confirmation: 'new-password',
      })
    } else {
      assert.equal(method, 'post')
      assert.equal(headers.has('Authorization'), false)
      assert.deepEqual(
        JSON.parse(data),
        url === '/auth/login' ? credentials : { ...credentials, nickname: profile.nickname },
      )
    }
    if (status >= 400) throw { config, response: { status, data: { success: false } } }
    const payload = {
      '/auth/login': { accessToken: token },
      '/auth/signup': null,
      '/users/me': profile,
      '/users/me/password': null,
    }
    assert.ok(Object.hasOwn(payload, url))
    return { config, status, data: { success: true, data: payload[url] } }
  }

  await t.test('보호 경로 차단과 404', async () => {
    assert.equal(router.resolve('/mypage').meta.title, '마이페이지')
    assert.equal(router.resolve('/password-change').meta.title, '비밀번호 변경')
    assert.equal(router.resolve('/reports/error/17').meta.title, '보고서 인쇄 / PDF 저장')
    assert.equal(router.resolve('/reports/growth/2026-12-21').meta.requiresAuth, true)
    assert.equal(router.resolve('/growth-report').meta.title, '주간 성장 리포트')
    assert.equal(router.resolve('/trash').meta.requiresAuth, true)
    await router.push('/favorites')
    assert.equal(router.currentRoute.value.path, '/login')
    assert.equal(auth.initialized, true)
    assert.match(await render(), /autocomplete="current-password"/)
    await router.push('/signup')
    assert.match(await render(), /비밀번호 확인/)
    await router.push('/missing')
    assert.equal(router.currentRoute.value.matched[0].path, '/:pathMatch(.*)*')
  })
  await t.test('가입 요청 필드 제한과 중복 이메일', async () => {
    const details = { ...credentials, nickname: profile.nickname, confirmation: password }
    status = 201
    await auth.signup(details)
    status = 409
    await assert.rejects(auth.signup(details), { status: 409 })
    assert.equal(storage.size, 0)
  })
  await t.test('로그인 실패, 중복 요청 방지, 회원 조회 및 게스트 경로 차단', async () => {
    status = 401
    await assert.rejects(auth.login(credentials), { status: 401 })
    assert.equal(auth.notice, '')
    status = 200
    const count = requests
    const first = auth.login(credentials)
    assert.equal(await auth.login(credentials), false)
    await first
    assert.equal(requests - count, 2)
    assert.equal(auth.user.nickname, profile.nickname)
    assert.deepEqual([...storage.values()], [token])
    for (const path of ['/login', '/signup']) {
      await router.push(path)
      assert.equal(router.currentRoute.value.path, '/dashboard')
    }
  })
  await t.test('새로고침 복원, 403 유지 및 401 초기화', async () => {
    auth = freshStore()
    await router.push('/errors')
    assert.equal(auth.isAuthenticated, true)
    assert.equal(router.currentRoute.value.path, '/errors')
    assert.match(await render(), /Developer/)
    status = 403
    await assert.rejects(auth.fetchUser(), { status: 403 })
    assert.equal(auth.isAuthenticated, true)
    status = 401
    auth = freshStore()
    await router.push('/troubleshootings')
    assert.equal(router.currentRoute.value.path, '/login')
    assert.equal(storage.size, 0)
    assert.equal(auth.isAuthenticated, false)
  })
  await t.test('닉네임 갱신과 비밀번호 변경 요청', async () => {
    status = 200
    await auth.login(credentials)
    await auth.updateNickname('Updated Developer')
    assert.equal(auth.user.nickname, 'Updated Developer')
    await changePassword({
      currentPassword: password,
      newPassword: 'new-password',
      confirmation: 'new-password',
    })
    status = 400
    await assert.rejects(
      changePassword({
        currentPassword: password,
        newPassword: 'new-password',
        confirmation: 'new-password',
      }),
      { status: 400 },
    )
    assert.equal(auth.isAuthenticated, true)
  })
  await t.test('로그아웃 후 사용자와 저장 토큰 제거', async () => {
    status = 200
    await auth.login(credentials)
    auth.logout()
    assert.equal(auth.user, null)
    assert.equal(auth.accessToken, '')
    assert.equal(storage.size, 0)
  })
  await t.test('네트워크 오류, 타임아웃 및 서버 오류', async () => {
    for (const [error, pattern] of [
      [{ code: 'ERR_NETWORK' }, /네트워크/],
      [{ code: 'ECONNABORTED' }, /시간이 초과/],
      [{ response: { status: 500 } }, /서버 오류/],
    ]) {
      api.defaults.adapter = () => Promise.reject(error)
      await assert.rejects(auth.login(credentials), pattern)
      assert.equal(auth.isLoading, false)
    }
  })
})
