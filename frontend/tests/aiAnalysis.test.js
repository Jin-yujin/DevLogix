import assert from 'node:assert/strict'
import { test } from 'node:test'
import { visibleSuggestedCode } from '../src/components/errors/analysisDisplay.js'
import { buildRecordReport, renderReportMarkdown } from '../src/utils/recordReports.js'

test('missing suggested code values are hidden without altering valid source text', () => {
  for (const value of [null, undefined, 'null', ' NULL ', 'undefined', ' Undefined ', '', ' \n\t ']) {
    assert.equal(visibleSuggestedCode(value), null)
  }

  const source = '  const value = null;\n  return value\n'
  assert.equal(visibleSuggestedCode(source), source)
  assert.equal(visibleSuggestedCode('return undefined;'), 'return undefined;')
})

test('에러 보고서에는 유효한 추천 코드만 포함한다', () => {
  const report = (suggestedCode) => renderReportMarkdown(buildRecordReport('error', { title: '오류' }, {
    analysis: { rootCause: '원인', suggestedCode },
  }))
  assert.doesNotMatch(report(' undefined '), /AI 추천 코드/)
  assert.match(report('return null;'), /return null;/)
})
