import { test } from 'node:test'
import assert from 'node:assert/strict'
import api from '../src/api/axios.js'
import { getGrowthReport, generateGrowthReport } from '../src/api/growthReports.js'
import { listTrash, restoreTrash, deleteTrash } from '../src/api/trash.js'
import { currentWeek, shiftDays, validWeek, weekStartForDate } from '../src/utils/growthWeeks.js'
import { seoulCalendarDate, serviceUseDays } from '../src/utils/seoulDates.js'
import { buildGrowthReport, buildRecordReport, renderReportMarkdown } from '../src/utils/recordReports.js'

test('한국 시간 자정 기준으로 주차가 바뀌며 현재·과거 월요일만 유효하다', () => {
  assert.equal(currentWeek(new Date('2026-12-20T14:59:59Z')), '2026-12-14')
  assert.equal(currentWeek(new Date('2026-12-20T15:00:00Z')), '2026-12-21')
  assert.equal(shiftDays('2026-12-28', 6), '2027-01-03')
  assert.equal(validWeek('2026-12-21', '2026-12-21'), true)
  assert.equal(validWeek('2026-12-28', '2026-12-21'), false)
  assert.equal(validWeek('2026-12-22', '2026-12-21'), false)
  assert.equal(validWeek('2026-11-31', '2026-12-21'), false)
  assert.equal(weekStartForDate('2026-12-23'), '2026-12-21')
  assert.equal(weekStartForDate('2026-12-20'), '2026-12-14')
  assert.equal(weekStartForDate('2027-01-01'), '2026-12-28')
  assert.equal(weekStartForDate('2026-02-30'), null)
})

test('가입 당일부터 서울 날짜를 하루씩 세며 24시간 경과를 요구하지 않는다', () => {
  const joined = '2026-12-22T23:58:00'
  assert.equal(seoulCalendarDate(joined), '2026-12-22')
  assert.equal(serviceUseDays(joined, new Date('2026-12-22T14:59:59Z')), 1)
  assert.equal(serviceUseDays(joined, new Date('2026-12-22T15:00:00Z')), 2)
  assert.equal(serviceUseDays(joined, new Date('2026-12-23T15:00:00Z')), 3)
  assert.equal(serviceUseDays('2026-12-22T15:00:00Z', new Date('2026-12-22T16:00:00Z')), 1)
  assert.equal(seoulCalendarDate('2026-12-22T23:30:00-08:00'), '2026-12-23')
  assert.equal(serviceUseDays('2026-12-31T23:59:00+09:00', new Date('2026-12-31T15:00:00Z')), 2)
  assert.equal(serviceUseDays('not-a-date'), null)
})

test('성장 리포트 조회와 생성 경로는 분리되고 휴지통 작업은 유형과 ID로 요청한다', async () => {
  const requests = []
  const adapter = api.defaults.adapter
  api.defaults.adapter = async (config) => {
    requests.push([config.method, config.url, config.params?.weekStart])
    return { config, status: 200, data: { success: true, data: [] } }
  }
  try {
    assert.deepEqual(await getGrowthReport('2026-12-21'), [])
    await generateGrowthReport('2026-12-21', false)
    await generateGrowthReport('2026-12-21', true)
    assert.deepEqual(await listTrash(), [])
    await restoreTrash({ recordType: 'ERROR', id: 17 })
    await deleteTrash({ recordType: 'TROUBLESHOOTING', id: 18 })
    assert.deepEqual(requests, [
      ['get', '/growth-reports/weekly', '2026-12-21'],
      ['post', '/growth-reports/weekly/generate', '2026-12-21'],
      ['post', '/growth-reports/weekly/regenerate', '2026-12-21'],
      ['get', '/trash', undefined],
      ['post', '/trash/ERROR/17/restore', undefined],
      ['delete', '/trash/TROUBLESHOOTING/18', undefined],
    ])
  } finally {
    api.defaults.adapter = adapter
  }
})

const statistics = {
  weekStart: '2026-12-21', weekEnd: '2026-12-27', timeZone: 'Asia/Seoul',
  newErrors: 2, solvedErrors: 1, solvedNewErrors: 1, unresolvedNewErrors: 1, newErrorResolutionRate: 50,
  troubleshootings: 1, whyEntries: 1, errorAiAnalyses: 0, improvementAiAnalyses: 1,
  languages: [{ name: 'Java', count: 2 }], frameworks: [],
  comparison: { errorChange: 1, solvedChange: 1, troubleshootingChange: 0, whyChange: 0, hasActivity: true },
  definitions: '신규 에러의 현재 상태 기준',
}

test('인쇄와 Markdown은 수정 전 분석을 보존하고 삭제된 원본에서 나온 본문과 사유를 숨긴다', () => {
  const report = {
    statistics, generatedAt: '2026-12-23T12:00:00', modelName: 'test',
    analysis: {
      activitySummary: '주간 활동', technicalProblems: [], repeatedPatterns: [], learningFromWhy: [],
      problemSolvingChanges: [], skillGaps: [], nextWeekGoals: ['한글 학습 목표 '.repeat(140)],
      portfolioCandidates: [{ troubleshootingId: '12', title: '추천 기록', reason: '근거' }],
    },
  }
  const printData = buildGrowthReport(report)
  assert.ok(printData.metadata.some(([, value]) => value === '2026-12-21 ~ 2026-12-27'))
  assert.ok(printData.sections.flatMap((section) => section.blocks).some(({ value }) => value.startsWith('한글 학습 목표')))
  assert.match(renderReportMarkdown(printData), /추천 기록/)
  const stale = renderReportMarkdown(buildGrowthReport({ ...report, stale: true }))
  assert.match(stale, /저장된 분석의 기준 시점이 다릅니다/)
  assert.match(stale, /한글 학습 목표/)
  assert.match(stale, /2026-12-23T12:00:00/)
  const restricted = buildGrowthReport({ ...report, stale: true, analysisRestriction: 'SOURCE_DELETED',
    availableCandidates: [{ title: '남은 기록', reason: '공개하지 않을 사유' }],
  })
  assert.equal(restricted.sections.at(-1).blocks[0].type, 'warning')
  const markdown = renderReportMarkdown(restricted)
  assert.match(markdown, /삭제된 원본 기록의 내용을 안전하게 분리할 수 없어/)
  assert.match(markdown, /남은 기록/)
  assert.doesNotMatch(markdown, /한글 학습 목표|공개하지 않을 사유|\/troubleshootings\//)
})

test('트러블슈팅 인쇄 데이터와 Markdown에 분석 일시와 이전 분석 표시를 포함한다', () => {
  const data = buildRecordReport('troubleshooting', {
    title: '코드 개선 기록', improvementReason: '사용자 WHY', improvementEffect: '측정한 효과',
    improvementAnalysis: {
      summary: 'AI 요약', modelName: 'test', analyzedAt: '2026-12-23T12:00:00', stale: true,
      inputSnapshot: { originalCode: '내보내지 않을 스냅샷' },
    },
  })
  const markdown = renderReportMarkdown(data)
  assert.match(markdown, /사용자 WHY/)
  assert.match(markdown, /이전 시점의 분석 결과/)
  assert.match(markdown, /2026-12-23T12:00:00/)
  assert.match(markdown, /AI 요약/)
  assert.doesNotMatch(markdown, /내보내지 않을 스냅샷/)
})
