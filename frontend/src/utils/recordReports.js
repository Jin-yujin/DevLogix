import { getImageBlob } from '../api/attachments.js'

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
          block('code', 'AI 추천 코드', analysis.suggestedCode, record.language),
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
  const url = URL.createObjectURL(content)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = `${filename}.${extension}`
  anchor.click()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  return anchor.download
}
