import { test } from 'node:test'
import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
import api, { configureAuth } from '../src/api/axios.js'
import {
  createRecord,
  updateRecord,
  analyzeImprovement,
  listRecords,
  recordsForError,
  getRecord,
  deleteRecord,
  setFavorite,
  errorOptions,
  validId,
} from '../src/api/troubleshooting.js'
import { validateRecord, filterRecords } from '../src/components/troubleshooting/fields.js'
import { updateErrorStatus } from '../src/api/errors.js'

const token = randomUUID()
configureAuth(
  () => token,
  () => {},
)
const form = {
  title: '동시성',
  resolutionNote: '재현',
  originalCode: '  old()',
  improvedCode: '  new()',
  improvementReason: '충돌 방지',
  improvementEffect: '안정성',
  otherMemo: '',
}
let response
let sent
let requestedTimeout
api.defaults.adapter = async (config) => {
  requestedTimeout = config.timeout
  sent = { url: config.url, method: config.method, data: config.data && JSON.parse(config.data) }
  assert.equal(config.headers.get('Authorization'), 'Bearer ' + token)
  if (response instanceof Error) throw response
  return { config, status: 200, data: { success: true, data: response } }
}

test('제목, WHY, 본문 바이트와 ID 검증', () => {
  assert.deepEqual(validateRecord(form), {})
  assert.ok(validateRecord({ ...form, title: '   ' }).title)
  assert.ok(validateRecord({ ...form, improvementReason: '\n' }).improvementReason)
  assert.ok(validateRecord({ ...form, title: '가'.repeat(201) }).title)
  assert.ok(validateRecord({ ...form, otherMemo: '😀'.repeat(5001) }).otherMemo)
  assert.deepEqual(
    validateRecord({ ...form, title: '😀'.repeat(200), improvedCode: '가'.repeat(21845) }),
    {},
  )
  assert.ok(validateRecord({ ...form, originalCode: '가'.repeat(21846) }).originalCode)
  for (const id of [0, -1, 'NaN', '9223372036854775808', '1/2']) assert.equal(validId(id), false)
})

test('등록과 수정에는 편집 필드만 전송', async () => {
  response = { id: 8, ...form }
  const data = { ...form, errorRecordId: 7, userId: 10, isFavorite: true, createdAt: '2025' }
  assert.equal((await createRecord(7, data)).id, 8)
  assert.deepEqual(sent, { method: 'post', url: '/errors/7/troubleshootings', data: form })
  await updateRecord(8, data)
  assert.deepEqual(sent, { method: 'put', url: '/troubleshootings/8', data: form })
})

test('이미지 첨부 변경은 multipart 계약을 사용하고 이미지가 없으면 JSON 호환 경로를 유지', async () => {
  const previous = api.defaults.adapter
  let request
  api.defaults.adapter = async (config) => {
    request = config
    return { config, status: 200, data: { success: true, data: { id: 9 } } }
  }

  try {
    const image = new File([new Uint8Array([1, 2])], 'result.webp', { type: 'image/webp' })
    await createRecord(7, form, [image])
    assert.equal(request.url, '/errors/7/troubleshootings/with-images')
    assert.ok(request.data instanceof FormData)
    assert.equal(request.data.getAll('images').length, 1)

    await updateRecord(9, form, { keepImageIds: [], newImages: [] })
    assert.equal(request.url, '/troubleshootings/9/with-images')
    assert.deepEqual(JSON.parse(await request.data.get('keepImageIds').text()), [])

    const improvementAnalysis = { summary: '요약', analysisProof: 'test-proof', inputSnapshot: { errorId: 7 } }
    await updateRecord(9, { ...form, improvementAnalysis }, { keepImageIds: [], newImages: [] })
    assert.deepEqual(JSON.parse(await request.data.get('request').text()), { ...form, improvementAnalysis })

    await createRecord(7, { ...form, improvementAnalysis })
    assert.deepEqual(JSON.parse(request.data), { ...form, improvementAnalysis })

    await createRecord(7, form)
    assert.equal(request.url, '/errors/7/troubleshootings')
    assert.deepEqual(JSON.parse(request.data), form)
  } finally {
    api.defaults.adapter = previous
  }
})

test('개선 효과 분석은 입력만 전송하고 별도 타임아웃을 사용', async () => {
  response = { summary: '변경을 요약했습니다.' }
  await analyzeImprovement(7, {
    ...form,
    errorId: 99,
    title: '제목은 분석 입력에 포함하지 않음',
  })
  assert.equal(sent.url, '/errors/7/troubleshootings/improvement-analysis')
  assert.equal(sent.method, 'post')
  assert.deepEqual(sent.data, {
    originalCode: form.originalCode,
    improvedCode: form.improvedCode,
    resolutionNote: form.resolutionNote,
    improvementReason: form.improvementReason,
  })
  assert.equal(requestedTimeout, 80000)
})

test('관련 에러 해결 상태 변경은 기존 상태 API를 재사용', async () => {
  response = { status: 'SOLVED' }
  assert.deepEqual(await updateErrorStatus(7, 'SOLVED'), response)
  assert.deepEqual(sent, {
    url: '/errors/7/status',
    method: 'patch',
    data: { status: 'SOLVED' },
  })
})

test('목록, 상세, 에러 연결 및 삭제 경로', async () => {
  response = []
  await listRecords()
  assert.equal(sent.url, '/troubleshootings')
  await listRecords(true)
  assert.equal(sent.url, '/troubleshootings/favorites')
  await recordsForError(7)
  assert.equal(sent.url, '/errors/7/troubleshootings')
  await errorOptions()
  assert.equal(sent.url, '/errors')
  await getRecord(8)
  assert.equal(sent.url, '/troubleshootings/8')
  await deleteRecord(8)
  assert.equal(sent.method, 'delete')
  assert.equal(sent.url, '/troubleshootings/8')
})

test('즐겨찾기 명시적 등록, 실패 시 상태 보존 및 해제', async () => {
  const record = { id: 8, isFavorite: false }
  response = { isFavorite: true }
  await setFavorite(record, true)
  assert.deepEqual(sent, {
    url: '/troubleshootings/8/favorite',
    method: 'patch',
    data: { isFavorite: true },
  })
  assert.equal(record.isFavorite, true)
  response = Object.assign(new Error(), {
    response: { status: 404, data: { message: '기록 없음' } },
  })
  await assert.rejects(setFavorite(record, false), { status: 404, message: '기록 없음' })
  assert.equal(record.isFavorite, true)
  response = { isFavorite: false }
  await setFavorite(record, false)
  assert.equal(record.isFavorite, false)
})

test('에러 제목 검색, 즐겨찾기 필터와 작성순 정렬', () => {
  const a = { id: 1, ...form, createdAt: '2026-01-01', isFavorite: true, errorTitle: 'Timeout' }
  const b = { id: 2, ...form, createdAt: '2026-02-01' }
  assert.deepEqual(filterRecords([a, b], '', false, false), [b, a])
  assert.deepEqual(filterRecords([b, a], '', false, true), [a, b])
  assert.deepEqual(filterRecords([a, b], 'TIME', false, false), [a])
  assert.deepEqual(filterRecords([a, b], '충돌', true, false), [a])
})

test('즐겨찾기 요청 중 화면 전환 시 갱신 후 조회', async () => {
  const previous = api.defaults.adapter
  let finish
  const updated = new Promise((resolve) => {
    finish = resolve
  })
  const methods = []
  try {
    api.defaults.adapter = async (config) => {
      methods.push(config.method)
      if (config.method === 'patch') await updated
      return { config, status: 200, data: { success: true, data: { id: 8, isFavorite: true } } }
    }
    const record = { id: 8, isFavorite: false }
    const saving = setFavorite(record, true)
    const next = Promise.all([getRecord(8), listRecords(true)])
    await new Promise((resolve) => setTimeout(resolve, 0))
    assert.deepEqual(methods, ['patch'])
    assert.equal(record.isFavorite, false)
    finish()
    await Promise.all([saving, next])
    assert.deepEqual(methods, ['patch', 'get', 'get'])
    assert.equal(record.isFavorite, true)
  } finally {
    finish()
    api.defaults.adapter = previous
  }
})

test('코드 비교는 HTML을 텍스트로 렌더링하고 들여쓰기를 보존한다', async (t) => {
  const { createServer } = await import('vite')
  const { createSSRApp } = await import('vue')
  const { renderToString } = await import('vue/server-renderer')
  const vite = await createServer({ server: { middlewareMode: true, hmr: false } })
  t.after(() => vite.close())
  const { default: Comparison } = await vite.ssrLoadModule(
    '/src/components/troubleshooting/CodeComparison.vue',
  )
  const html = await renderToString(
    createSSRApp(Comparison, {
      before: '  <b>old</b>\nnext()',
      after: '  <b>new</b>\nnext()',
    }),
  )
  assert.ok(html.includes('  &lt;b&gt;old&lt;/b&gt;'))
  assert.ok(!html.includes('<b>new</b>'))
  assert.ok(html.includes('aria-label="Before 코드"'))
  assert.ok(html.includes('aria-label="After 코드"'))
  assert.equal(html.match(/diff-cell--changed/g)?.length, 2)
  for (const [before, after] of [
    ['B'.repeat(450), 'after()'],
    ['before()', 'A'.repeat(450)],
    ['B'.repeat(450), 'A'.repeat(450)],
  ]) {
    const comparison = await renderToString(createSSRApp(Comparison, { before, after }))
    assert.equal(comparison.match(/class="diff-pane"/g)?.length, 2)
    assert.equal(comparison.match(/class="diff-lines"/g)?.length, 2)
    assert.ok(comparison.includes(before))
    assert.ok(comparison.includes(after))
  }
})
