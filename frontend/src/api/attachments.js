import api from './axios.js'
import { validId } from './troubleshooting.js'

export async function getImageBlob(id) {
  if (!validId(id)) throw new Error('올바른 이미지 번호가 아닙니다.')
  const { data } = await api.get('/images/' + id, { responseType: 'blob' })
  return data
}

export function recordFormData(body, newImages = [], keepImageIds = null) {
  const formData = new FormData()
  formData.append('request', new Blob([JSON.stringify(body)], { type: 'application/json' }))
  for (const image of newImages) formData.append('images', image, image.name)
  if (keepImageIds !== null) {
    formData.append(
      'keepImageIds',
      new Blob([JSON.stringify(keepImageIds)], { type: 'application/json' }),
    )
  }
  return formData
}
