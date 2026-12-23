import api from './axios.js'

const root = '/growth-reports/weekly'

export async function getGrowthReport(weekStart) {
  const { data } = await api.get(root, { params: { weekStart } })
  return data.data
}

export async function generateGrowthReport(weekStart, regenerate) {
  const action = regenerate ? 'regenerate' : 'generate'
  const { data } = await api.post(root + '/' + action, null, { params: { weekStart }, timeout: 80000 })
  return data.data
}
