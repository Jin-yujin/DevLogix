import api from './axios.js'
import { recordFormData } from './attachments.js'

const root = '/troubleshootings'
const pendingFavorites = new Map()

export function validId(id) {
  return /^[1-9]\d{0,18}$/.test(String(id)) && BigInt(id) <= 9223372036854775807n
}

function checked(id) {
  if (!validId(id)) throw new Error('올바른 기록 번호가 아닙니다.')
  return id
}

function body({
  title,
  resolutionNote,
  originalCode,
  improvedCode,
  improvementReason,
  improvementEffect,
  otherMemo,
  improvementAnalysis,
}) {
  const result = { title, resolutionNote, originalCode, improvedCode, improvementReason, improvementEffect }
  if (otherMemo !== undefined) result.otherMemo = otherMemo
  if (improvementAnalysis) result.improvementAnalysis = improvementAnalysis
  return result
}

async function result(request) {
  const { data } = await request
  return data.data
}

// 별표 클릭 직후 다른 화면으로 이동해도 변경 이전의 목록이 표시되지 않게 한다.
export async function listRecords(favorites = false) {
  await Promise.allSettled(pendingFavorites.values())
  return result(api.get(favorites ? root + '/favorites' : root))
}
export const recordsForError = (errorId) => result(api.get('/errors/' + checked(errorId) + root))
export async function getRecord(id) {
  await Promise.allSettled([pendingFavorites.get(String(id))])
  return result(api.get(root + '/' + checked(id)))
}
export const createRecord = (errorId, form, images = []) =>
  images.length
    ? result(api.post(
      '/errors/' + checked(errorId) + root + '/with-images',
      recordFormData(body(form), images),
      { headers: { 'Content-Type': 'multipart/form-data' } },
    ))
    : result(api.post('/errors/' + checked(errorId) + root, body(form)))
export const updateRecord = (id, form, imageChanges = null) =>
  imageChanges
    ? result(api.put(
      root + '/' + checked(id) + '/with-images',
      recordFormData(body(form), imageChanges.newImages, imageChanges.keepImageIds),
      { headers: { 'Content-Type': 'multipart/form-data' } },
    ))
    : result(api.put(root + '/' + checked(id), body(form)))
export const analyzeImprovement = (errorId, form) =>
  result(
    api.post(
      '/errors/' + checked(errorId) + root + '/improvement-analysis',
      {
        originalCode: form.originalCode,
        improvedCode: form.improvedCode,
        resolutionNote: form.resolutionNote,
        improvementReason: form.improvementReason,
      },
      { timeout: 80000 },
    ),
  )
export const deleteRecord = (id) => result(api.delete(root + '/' + checked(id)))

export async function setFavorite(record, isFavorite) {
  const id = String(checked(record.id))
  if (pendingFavorites.has(id)) return pendingFavorites.get(id)
  const request = result(api.patch(root + '/' + id + '/favorite', { isFavorite }))
  pendingFavorites.set(id, request)
  try {
    const saved = await request
    record.isFavorite = saved.isFavorite
    record.updatedAt = saved.updatedAt
  } finally {
    pendingFavorites.delete(id)
  }
}

export async function errorOptions() {
  const data = await result(api.get('/errors'))
  const items = Array.isArray(data) ? data : data?.content
  if (!Array.isArray(items)) throw new Error('에러 목록 응답 형식을 확인해 주세요.')
  return items
}
