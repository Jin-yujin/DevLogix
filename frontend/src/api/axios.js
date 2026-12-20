
import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// 요청 인터셉터
api.interceptors.request.use(
  (config) => {
    return config
  },
  (error) => {
    return Promise.reject(error)
  },
)

// 응답 인터셉터
api.interceptors.response.use(
  (response) => {
    return response
  },
  (error) => {
    const status = error.response?.status
    const message =
      error.response?.data?.message || '서버 연결에 실패했습니다.'

    console.error(`[API Error] ${status || 'NETWORK'}: ${message}`)

    return Promise.reject(error)
  },
)

export default api
