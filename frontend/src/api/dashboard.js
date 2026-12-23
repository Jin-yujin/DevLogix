
import api from './axios.js'

export async function getDashboard(days = 30) {
  if (!Number.isInteger(days) || days < 1 || days > 90) {
    throw new Error('조회 기간은 1일부터 90일까지 설정할 수 있습니다.')
  }

  const response = await api.get('/dashboard', {
    params: { days },
  })

  return response.data.data
}
