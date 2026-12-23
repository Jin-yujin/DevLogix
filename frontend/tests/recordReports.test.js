import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  buildRecordReport,
  createZip,
  renderReportMarkdown,
  safeExportFilename,
} from '../src/utils/recordReports.js'

test('에러 보고서에 모든 상세, AI 분석, 메모와 첨부 링크를 보존한다', () => {
  const code = '  const value = `template`;\n  const marker = "```";\n  return value\n'
  const report = buildRecordReport('error', {
    id: 8,
    title: 'API 응답 오류',
    language: 'JavaScript',
    framework: 'Vue',
    status: 'UNSOLVED',
    createdAt: '2026-01-02T03:04:00',
    otherMemo: '추가 내용\n계속',
    images: [{ id: 1, fileName: 'screen.png', contentType: 'image/png' }],
  }, {
    author: 'Developer',
    details: [
      { filePath: 'UserController.java', errorMessage: '첫 번째 오류', codeSnippet: code },
      { filePath: 'src/api/users.js', errorMessage: '두 번째 오류', codeSnippet: '  return null\n' },
    ],
    analysis: {
      rootCause: '응답 구조 불일치',
      explanation: '근거를 확인해야 합니다.',
      solution: '수정 방법',
      suggestedCode: null,
    },
  })

  const markdown = renderReportMarkdown(report, [{
    alt: '화면 캡처',
    path: 'images/image-01.png',
  }])

  assert.match(markdown, /첫 번째 오류/)
  assert.match(markdown, /두 번째 오류/)
  assert.match(markdown, /src\/api\/users\.js/)
  assert.match(markdown, /응답 구조 불일치/)
  assert.ok(markdown.includes('추가 내용  \n계속'))
  assert.match(markdown, /!\[화면 캡처\]\(images\/image-01\.png\)/)
  assert.ok(markdown.includes(`\`\`\`\`JavaScript\n${code}\`\`\`\``))
  assert.ok(!markdown.includes('AI 추천 코드'))
})

test('ZIP 생성은 UTF-8 파일명과 표준 ZIP 헤더를 만든다', () => {
  const zip = createZip([
    { name: 'README.md', data: '# 보고서\n' },
    { name: 'images/image-01.png', data: new Uint8Array([0x89, 0x50, 0x4e, 0x47]) },
  ])
  const view = new DataView(zip.buffer, zip.byteOffset, zip.byteLength)
  assert.equal(view.getUint32(0, true), 0x04034b50)
  assert.equal(view.getUint32(zip.length - 22, true), 0x06054b50)
  assert.equal(view.getUint16(zip.length - 14, true), 2)
  assert.ok(new TextDecoder().decode(zip).includes('README.md'))
  assert.ok(new TextDecoder().decode(zip).includes('images/image-01.png'))
})

test('다운로드 파일명에서 경로 및 Windows 예약 문자를 제거한다', () => {
  assert.equal(safeExportFilename('../name:report. '), '.._name_report')
  assert.equal(safeExportFilename('...'), 'devlogix-record')
})
