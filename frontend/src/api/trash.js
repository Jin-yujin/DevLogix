import api from './axios.js'

export async function listTrash() {
  const { data } = await api.get('/trash')
  return data.data
}

export function restoreTrash({ recordType, id }) {
  return api.post('/trash/' + recordType + '/' + id + '/restore')
}

export function deleteTrash({ recordType, id }) {
  return api.delete('/trash/' + recordType + '/' + id)
}
