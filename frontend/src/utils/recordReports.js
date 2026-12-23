import { getImageBlob } from '../api/attachments.js'
import { improvementFields } from '../components/troubleshooting/improvementAnalysis.js'
import { visibleSuggestedCode } from '../components/errors/analysisDisplay.js'

const textEncoder = new TextEncoder()
const imageExtensions = {
  'image/jpeg': 'jpg',
  'image/png': 'png',
  'image/webp': 'webp',
}

function present(value) {
  return value !== null && value !== undefined && String(value).trim() !== ''
}

function block(type, label, value, language = '') {
  return present(value) ? { type, label, value: String(value), language } : null
}

export function buildRecordReport(kind, record, { details = [], analysis = null, author = '' } = {}) {
  const isError = kind === 'error'
  const metadata = [
    ['작성자', author],
    ['언어', record.language],
    ['프레임워크', record.framework],
    ['상태', isError ? (record.status === 'SOLVED' ? '해결 완료' : '미해결') : ''],
    ['관련 에러', isError ? '' : record.errorTitle],
    ['작성일', record.createdAt],
    ['수정일', record.updatedAt],
  ].filter(([, value]) => present(value))

  const sections = []
  if (isError) {
    sections.push({
      title: '에러 상세',
      blocks: details.flatMap((detail, index) => [
        block('text', `상세 ${index + 1} · 파일 경로`, detail.filePath),
        block('text', `상세 ${index + 1} · 에러 메시지`, detail.errorMessage),
        block('code', `상세 ${index + 1} · 관련 코드`, detail.codeSnippet, record.language),
      ]).filter(Boolean),
    })
    if (analysis) {
      sections.push({
        title: '최신 AI 에러 분석',
        blocks: [
          block('text', '근본 원인', analysis.rootCause),
          block('text', '상세 설명', analysis.explanation),
          block('text', '해결 방법', analysis.solution),
          block('code', 'AI 추천 코드', visibleSuggestedCode(analysis.suggestedCode), record.language),
        ].filter(Boolean),
      })
    }
  } else {
    sections.push({
      title: '문제 해결 과정',
      blocks: [block('text', '해결 과정', record.resolutionNote)].filter(Boolean),
    })
    sections.push({
      title: 'Before / After 코드',
      blocks: [
        block('code', 'Before', record.originalCode, record.language),
        block('code', 'After', record.improvedCode, record.language),
      ].filter(Boolean),
    })
    sections.push({
      title: '개선 근거와 결과',
      blocks: [
        block('text', 'WHY', record.improvementReason),
        block('text', '개선 효과', record.improvementEffect),
      ].filter(Boolean),
    })
    const improvement = record.improvementAnalysis
    if (improvement) {
      sections.push({
        title: '저장된 AI 개선 효과 분석',
        blocks: [
          block('text', '분석 일시', improvement.analyzedAt),
          block('text', '사용 모델', improvement.modelName),
          ...(improvement.stale ? [block('text', '분석 상태', '이전 시점의 분석 결과')] : []),
          ...improvementFields.map(([key, label]) => block('text', label, improvement[key])),
        ].filter(Boolean),
      })
    }
  }

  sections.push({
    title: '기타 메모',
    blocks: [block('text', '메모', record.otherMemo)].filter(Boolean),
  })

  return {
    kind: isError ? '에러 기록' : '트러블슈팅',
    title: record.title || 'DevLogix 기록',
    metadata,
    sections: sections.filter((section) => section.blocks.length),
    images: (record.images || []).map((image) => ({
      id: image.id,
      fileName: image.fileName || '',
      contentType: image.contentType || '',
    })),
  }
}

export const growthAnalysisFields = [
  ['technicalProblems', '주요 기술 문제와 해결 경험'],
  ['repeatedPatterns', '반복 문제 유형'],
  ['learningFromWhy', 'WHY에서 얻은 학습'],
  ['problemSolvingChanges', '문제 해결 접근 방식'],
  ['skillGaps', '보완할 기술 영역'],
  ['nextWeekGoals', '다음 주 학습 목표'],
]

export function growthStatValues(stats) {
  return [
    ['신규 에러', stats.newErrors, '건'],
    ['해결 전환 에러', stats.solvedErrors, '건'],
    ['현재 해결된 신규 에러', stats.solvedNewErrors, '건'],
    ['현재 미해결 신규 에러', stats.unresolvedNewErrors, '건'],
    ['신규 에러 해결률', Number(stats.newErrorResolutionRate).toFixed(1), '%'],
    ['트러블슈팅', stats.troubleshootings, '건'],
    ['WHY 기록', stats.whyEntries, '건'],
    ['AI 에러 분석', stats.errorAiAnalyses, '건'],
    ['AI 개선 효과 분석', stats.improvementAiAnalyses, '건'],
  ]
}

export function growthWeekChanges(comparison) {
  return [
    ['신규 에러', comparison.errorChange],
    ['해결 전환 에러', comparison.solvedChange],
    ['트러블슈팅', comparison.troubleshootingChange],
    ['WHY 기록', comparison.whyChange],
  ].map(([label, value]) => [label, (value > 0 ? '+' : '') + value + '건'])
}

export function growthAnalysisWarning(report) {
  if (report.analysisRestriction === 'SOURCE_DELETED')
    return '삭제된 원본 기록의 내용을 안전하게 분리할 수 없어 이전 분석 본문과 추천 사유를 숨겼습니다.'
  if (report.analysisRestriction === 'LEGACY_EVIDENCE')
    return '이전에 생성한 분석은 변경된 원본과 삭제된 원본을 구분할 정보가 없어 본문과 추천 사유를 숨겼습니다.'
  return report.stale ? '원본 기록이 변경되었습니다. 현재 통계와 저장된 분석의 기준 시점이 다릅니다.' : ''
}

export function buildGrowthReport(report) {
  const stats = report.statistics
  const analysis = report.analysisRestriction ? null : report.analysis
  const warning = growthAnalysisWarning(report)
  const metadata = [
    ['기간', `${stats.weekStart} ~ ${stats.weekEnd}`],
    ['기준 시간대', stats.timeZone],
    ['분석 생성 일시', report.generatedAt],
    ['사용 모델', report.modelName],
  ].filter(([, value]) => present(value))
  const stack = (items) => items.map(({ name, count }) => `${name} (${count}건)`).join('\n') || '기록 없음'
  const sections = [
    {
      title: '주간 활동',
      blocks: [
        ...growthStatValues(stats).map(([label, value, suffix]) => block('text', label, value + suffix)),
        block('text', '집계 기준', stats.definitions),
      ],
    },
    {
      title: '직전 주 대비',
      blocks: [
        ...growthWeekChanges(stats.comparison).map(([label, value]) => block('text', label, value)),
        ...(!stats.comparison.hasActivity ? [block('text', '직전 주', '비교할 활동 기록이 없습니다.')] : []),
      ],
    },
    {
      title: '기술 스택',
      blocks: [block('text', '언어', stack(stats.languages)), block('text', '프레임워크', stack(stats.frameworks))],
    },
  ]
  const analysisBlocks = [block('warning', '분석 상태', warning)]
  if (analysis) analysisBlocks.push(
    block('text', '이번 주 활동 요약', analysis.activitySummary),
    ...growthAnalysisFields.map(([key, label]) => block('text', label, analysis[key].join('\n'))),
    block('text', '포트폴리오 추천 기록', analysis.portfolioCandidates
      .map(({ title, reason }) => `${title} — ${reason}`).join('\n')),
  )
  if (report.analysisRestriction) analysisBlocks.push(
    block('text', '현재 확인할 수 있는 추천 기록', (report.availableCandidates ?? [])
      .map(({ title }) => title).join('\n')),
  )
  if (!analysis && !warning) analysisBlocks.push(block('text', '분석 상태',
    report.insufficientData ? '분석에 필요한 기록이 부족합니다.' : '저장된 분석이 없습니다.'))
  sections.push({ title: 'AI 성장 분석', blocks: analysisBlocks.filter(Boolean) })
  return { kind: '성장 리포트', title: '주간 개발 성장 리포트', metadata, sections, images: [] }
}

function safeInline(value) {
  return String(value)
    .replace(/\|/g, '\\|')
    .replace(/[\r\n]+/g, ' ')
    .replace(/([*_`[\]])/g, '\\$1')
}

function safeText(value) {
  return String(value)
    .replace(/\r\n?/g, '\n')
    .split('\n')
    .map((line, index, lines) => {
      const escaped = line.replace(/^(\s{0,3}(?:#{1,6}\s|>|[-+*]\s|\d+\.\s|`))/, '\\$1')
      return index < lines.length - 1 ? `${escaped}  ` : escaped
    })
    .join('\n')
}

function codeFence(value) {
  const runs = String(value).match(/`+/g) || []
  return '`'.repeat(Math.max(3, ...runs.map((run) => run.length + 1)))
}

export function renderReportMarkdown(report, images = []) {
  const lines = [
    `# ${safeInline(report.title)}`,
    '',
    `> DevLogix ${report.kind} 보고서`,
    '',
    '## 기록 정보',
    '',
    ...report.metadata.map(([label, value]) => `- **${safeInline(label)}:** ${safeInline(value)}`),
  ]

  for (const section of report.sections) {
    lines.push('', `## ${safeInline(section.title)}`, '')
    for (const item of section.blocks) {
      lines.push(`### ${safeInline(item.label)}`, '')
      if (item.type === 'code') {
        const fence = codeFence(item.value)
          lines.push(
            `${fence}${item.language}\n${item.value}${item.value.endsWith('\n') ? '' : '\n'}${fence}`,
            '',
          )
      } else {
        lines.push(safeText(item.value), '')
      }
    }
  }

  if (images.length) {
    lines.push('## 첨부 이미지', '')
    for (const image of images) {
      lines.push(`![${safeInline(image.alt)}](${image.path})`, '')
    }
  }
  return lines.join('\n').trimEnd() + '\n'
}

export function safeExportFilename(value) {
  const invalidFilenameCharacters = '<>:"/\\|?*'
  const safe = Array.from(String(value || 'devlogix-record').normalize('NFKC'), (character) => {
    const code = character.charCodeAt(0)
    return code < 32 || code === 127 || invalidFilenameCharacters.includes(character)
      ? '_'
      : character
  }).join('')
    .replace(/[\s.]+$/g, '')
    .trim()
    .slice(0, 100)
  return safe || 'devlogix-record'
}

function crc32(bytes) {
  let crc = 0xffffffff
  for (const byte of bytes) {
    crc ^= byte
    for (let bit = 0; bit < 8; bit++) {
      crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0)
    }
  }
  return (crc ^ 0xffffffff) >>> 0
}

function header(size, signature) {
  const bytes = new Uint8Array(size)
  const view = new DataView(bytes.buffer)
  view.setUint32(0, signature, true)
  return { bytes, view }
}

function concat(parts) {
  const length = parts.reduce((sum, part) => sum + part.length, 0)
  const output = new Uint8Array(length)
  let offset = 0
  for (const part of parts) {
    output.set(part, offset)
    offset += part.length
  }
  return output
}

export function createZip(entries) {
  const localParts = []
  const centralParts = []
  let localOffset = 0
  const now = new Date()
  const dosTime = (now.getHours() << 11) | (now.getMinutes() << 5) | Math.floor(now.getSeconds() / 2)
  const dosDate = ((Math.max(1980, now.getFullYear()) - 1980) << 9) |
    ((now.getMonth() + 1) << 5) | now.getDate()

  for (const entry of entries) {
    const name = textEncoder.encode(entry.name)
    const data = typeof entry.data === 'string' ? textEncoder.encode(entry.data) : entry.data
    const checksum = crc32(data)
    const local = header(30, 0x04034b50)
    local.view.setUint16(4, 20, true)
    local.view.setUint16(6, 0x0800, true)
    local.view.setUint16(8, 0, true)
    local.view.setUint16(10, dosTime, true)
    local.view.setUint16(12, dosDate, true)
    local.view.setUint32(14, checksum, true)
    local.view.setUint32(18, data.length, true)
    local.view.setUint32(22, data.length, true)
    local.view.setUint16(26, name.length, true)
    local.view.setUint16(28, 0, true)
    localParts.push(local.bytes, name, data)

    const central = header(46, 0x02014b50)
    central.view.setUint16(4, 20, true)
    central.view.setUint16(6, 20, true)
    central.view.setUint16(8, 0x0800, true)
    central.view.setUint16(10, 0, true)
    central.view.setUint16(12, dosTime, true)
    central.view.setUint16(14, dosDate, true)
    central.view.setUint32(16, checksum, true)
    central.view.setUint32(20, data.length, true)
    central.view.setUint32(24, data.length, true)
    central.view.setUint16(28, name.length, true)
    central.view.setUint16(30, 0, true)
    central.view.setUint16(32, 0, true)
    central.view.setUint16(34, 0, true)
    central.view.setUint16(36, 0, true)
    central.view.setUint32(38, 0, true)
    central.view.setUint32(42, localOffset, true)
    centralParts.push(central.bytes, name)
    localOffset += local.bytes.length + name.length + data.length
  }

  const centralDirectory = concat(centralParts)
  const end = header(22, 0x06054b50)
  end.view.setUint16(4, 0, true)
  end.view.setUint16(6, 0, true)
  end.view.setUint16(8, entries.length, true)
  end.view.setUint16(10, entries.length, true)
  end.view.setUint32(12, centralDirectory.length, true)
  end.view.setUint32(16, localOffset, true)
  end.view.setUint16(20, 0, true)
  return concat([...localParts, centralDirectory, end.bytes])
}

export async function downloadRecordMarkdown(kind, record, options = {}) {
  const report = buildRecordReport(kind, record, options)
  const images = await Promise.all(report.images.map(async (image, index) => {
    const blob = await getImageBlob(image.id)
    const contentType = blob.type || image.contentType
    const extension = imageExtensions[contentType]
    if (!extension) throw new Error('내보낼 수 없는 이미지 형식입니다.')
    return {
      path: `images/image-${String(index + 1).padStart(2, '0')}.${extension}`,
      name: `image-${String(index + 1).padStart(2, '0')}.${extension}`,
      alt: image.fileName || `첨부 이미지 ${index + 1}`,
      data: new Uint8Array(await blob.arrayBuffer()),
    }
  }))
  const markdown = renderReportMarkdown(report, images)
  const filename = safeExportFilename(`${kind}-${record.id}-${record.title}`)
  const content = images.length
    ? new Blob([createZip([
      { name: 'README.md', data: markdown },
      ...images.map((image) => ({ name: image.path, data: image.data })),
    ])], { type: 'application/zip' })
    : new Blob([markdown], { type: 'text/markdown;charset=utf-8' })
  const extension = images.length ? 'zip' : 'md'
  return downloadReportFile(content, `${filename}.${extension}`)
}

export function downloadGrowthMarkdown(data) {
  const markdown = renderReportMarkdown(buildGrowthReport(data))
  return downloadReportFile(new Blob([markdown], { type: 'text/markdown;charset=utf-8' }),
    `growth-report-${data.statistics.weekStart}.md`)
}

function downloadReportFile(content, filename) {
  const url = URL.createObjectURL(content)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  anchor.click()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  return anchor.download
}
