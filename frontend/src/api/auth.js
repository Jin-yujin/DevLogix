import api from './axios.js'

export async function signup({ email, nickname, password }) {
  await api.post('/auth/signup', { email, nickname, password })
}

export async function login({ email, password }) {
  const { data } = await api.post('/auth/login', { email, password })
  if (!data?.data?.accessToken) throw new Error('로그인 응답을 확인할 수 없습니다.')
  return data.data.accessToken
}

export async function getProfile() {
  const { data } = await api.get('/users/me')
  if (!data?.data?.id) throw new Error('회원 정보를 확인할 수 없습니다.')
  return data.data
}

export async function updateNickname(nickname) {
  const { data } = await api.put('/users/me', { nickname })
  if (!data?.data?.id) throw new Error('회원 정보 변경 결과를 확인할 수 없습니다.')
  return data.data
}

export async function changePassword({ currentPassword, newPassword, confirmation }) {
  await api.post('/users/me/password', { currentPassword, newPassword, confirmation })
}
