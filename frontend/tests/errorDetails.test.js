import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  MAX_ERROR_DETAILS,
  errorRequestBody,
  getErrorDetails,
  newErrorDetail,
  utf8Bytes,
  validateErrorForm,
} from '../src/components/errors/errorDetails.js'
import api, { configureAuth } from '../src/api/axios.js'
import { createError, listErrors } from '../src/api/errors.js'

configureAuth(
  () => 'error-details-test-token',
  () => {},
)

const form = () => ({
  title: '여러 파일 오류',
  language: 'JavaScript',
  framework: 'Vue',
  details: [{ ...newErrorDetail(), errorMessage: '첫 번째 오류', codeSnippet: '  first()' }],
})

test('에러 상세 helper preserves order and supports legacy flat responses', () => {
  const record = {
    details: [
      { filePath: 'src/first.js', errorMessage: 'first', codeSnippet: '  first()' },
      { filePath: 'src/second.js', errorMessage: 'second', codeSnippet: 'second()' },
    ],
  }
  assert.deepEqual(
    getErrorDetails(record).map(({ filePath }) => filePath),
    ['src/first.js', 'src/second.js'],
  )
  assert.deepEqual(getErrorDetails({ errorMessage: 'legacy', codeSnippet: '  old()' }), [
    { filePath: '', errorMessage: 'legacy', codeSnippet: '  old()' },
  ])
})

test('detail validation requires at least one message and enforces byte/count limits', () => {
  const value = form()
  assert.equal(validateErrorForm(value), '')
  assert.match(validateErrorForm({ ...value, details: [] }), /1개 이상/)
  assert.match(
    validateErrorForm({
      ...value,
      details: [{ ...value.details[0], errorMessage: ' ' }],
    }),
    /에러 메시지/,
  )
  assert.match(
    validateErrorForm({
      ...value,
      details: [{ ...value.details[0], errorMessage: '가'.repeat(21846) }],
    }),
    /65,535바이트/,
  )
  assert.match(
    validateErrorForm({
      ...value,
      details: Array.from({ length: MAX_ERROR_DETAILS + 1 }, () => ({
        ...value.details[0],
      })),
    }),
    /10개까지/,
  )
  assert.equal(utf8Bytes('가'), 3)
})

test('request payload sends ordered details and mirrors first detail to legacy fields', () => {
  const value = form()
  value.details.push({
    filePath: 'src/second.js',
    errorMessage: '두 번째 오류',
    codeSnippet: 'second()',
  })

  assert.deepEqual(errorRequestBody(value), {
    title: '여러 파일 오류',
    language: 'JavaScript',
    framework: 'Vue',
    errorMessage: '첫 번째 오류',
    codeSnippet: '  first()',
    details: [
      { filePath: null, errorMessage: '첫 번째 오류', codeSnippet: '  first()' },
      { filePath: 'src/second.js', errorMessage: '두 번째 오류', codeSnippet: 'second()' },
    ],
  })
})

test('error creation sends detail array without changing source code formatting', async () => {
  const previous = api.defaults.adapter
  let sent
  try {
    api.defaults.adapter = async (config) => {
      sent = JSON.parse(config.data)
      return {
        config,
        status: 201,
        data: { success: true, data: { id: 8 } },
      }
    }

    const value = form()
    await createError(value)
    assert.equal(sent.details.length, 1)
    assert.equal(sent.errorMessage, '첫 번째 오류')
    assert.equal(sent.details[0].codeSnippet, '  first()')
  } finally {
    api.defaults.adapter = previous
  }
})

test('error-list filters trim language and omit blank language values', async () => {
  const previous = api.defaults.adapter
  const requests = []
  try {
    api.defaults.adapter = async (config) => {
      requests.push(config.params)
      return {
        config,
        status: 200,
        data: { success: true, data: [] },
      }
    }

    await listErrors({ keyword: ' script ', language: '  javaScript  ', status: 'UNSOLVED' })
    await listErrors({ language: '   ' })

    assert.deepEqual(requests, [
      { keyword: 'script', language: 'javaScript', status: 'UNSOLVED' },
      {},
    ])
  } finally {
    api.defaults.adapter = previous
  }
})
