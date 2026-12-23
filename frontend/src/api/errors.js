
import api from './axios.js'
import { validId } from './troubleshooting.js'
import { errorRequestBody } from '../components/errors/errorDetails.js'
import { recordFormData } from './attachments.js'

const root = '/errors'

// 에러 기록 ID 검증
function checked(id) {
  if (!validId(id)) {
    throw new Error('올바른 에러 기록 번호가 아닙니다.')
  }
  return id
}

// 공통 API 응답에서 실제 데이터 추출
async function result(request) {
  const { data } = await request
  return data.data
}

// 에러 목록 조회 및 검색, 필터링
export function listErrors(filters = {}) {
  const params = {}

  if (filters.keyword?.trim()) {
    params.keyword = filters.keyword.trim()
  }

  if (filters.language?.trim()) {
    params.language = filters.language.trim()
  }

  if (filters.languageExact?.trim()) {
    params.languageExact = filters.languageExact.trim()
    delete params.language
  }

  if (filters.status) {
    params.status = filters.status
  }

  return result(api.get(root, { params }))
}

// 에러 상세 조회
export function getError(id) {
  return result(api.get(root + '/' + checked(id)))
}

// 에러 등록
export function createError(form, images = []) {
  const body = errorRequestBody(form)
  return images.length
    ? result(api.post(root + '/with-images', recordFormData(body, images), {
      headers: { 'Content-Type': 'multipart/form-data' },
    }))
    : result(api.post(root, body))
}

// 에러 수정
export function updateError(id, form, imageChanges = null) {
  const body = errorRequestBody(form)
  return imageChanges
    ? result(api.put(
      root + '/' + checked(id) + '/with-images',
      recordFormData(body, imageChanges.newImages, imageChanges.keepImageIds),
      { headers: { 'Content-Type': 'multipart/form-data' } },
    ))
    : result(api.put(root + '/' + checked(id), body))
}

// 에러 삭제
export function deleteError(id) {
  return result(api.delete(root + '/' + checked(id)))
}

// 에러 해결 상태 변경
export function updateErrorStatus(id, status) {
  return result(
    api.patch(root + '/' + checked(id) + '/status', { status }),
  )
}

// AI 분석 및 재분석 요청
export function analyzeError(id) {
  return result(
    api.post(root + '/' + checked(id) + '/analyze', null, {
      timeout: 80000,
    }),
  )
}

// AI 분석 이력 조회
export function listAnalyses(id) {
  return result(
    api.get(root + '/' + checked(id) + '/analyses'),
  )
}
