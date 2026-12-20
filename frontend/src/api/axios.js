import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: { 'Content-Type': 'application/json' },
})

const messages = {
  400: '입력값을 확인해 주세요.',
  401: '로그인이 필요합니다.',
  403: '접근 권한이 없습니다.',
  409: '이미 가입된 이메일입니다.',
  500: '서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.',
}

function requestError(error) {
  const status = error.response?.status
  let message = error.response?.data?.message || messages[status] || '요청을 처리하지 못했습니다.'
  if (!error.response) message = '서버에 연결할 수 없습니다. 네트워크를 확인해 주세요.'
  if (['ECONNABORTED', 'ETIMEDOUT'].includes(error.code))
    message = '요청 시간이 초과되었습니다. 다시 시도해 주세요.'
  if (status >= 500) message = messages[500]
  return Object.assign(new Error(message), { status })
}

// 앱 시작 시 인증 동작만 주입해 라우터와 스토어를 직접 참조하지 않는다.
export function configureAuth(getToken, onUnauthorized) {
  api.interceptors.request.use((config) => {
    const path = config.url.split('?')[0]
    const isPublic = /^\/?(auth\/(login|signup)$|test(\/|$))/.test(path)
    const token = getToken()
    if (token && !isPublic && !/^([a-z]+:|\/\/)/i.test(path) && config.baseURL === '/api') {
      config.headers.set('Authorization', 'Bearer ' + token)
    }
    return config
  })

  api.interceptors.response.use(
    (response) => {
      if (response.data?.success === false) throw requestError({ response })
      return response
    },
    (error) => {
      const token = getToken()
      // 이전 세션의 늦은 401이 새 로그인을 해제하지 않도록 요청 당시 토큰을 비교한다.
      if (
        error.response?.status === 401 &&
        token &&
        error.config?.headers?.get('Authorization') === 'Bearer ' + token
      ) {
        onUnauthorized()
      }
      return Promise.reject(requestError(error))
    },
  )
}

export default api
