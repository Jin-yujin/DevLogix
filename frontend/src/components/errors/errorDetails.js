export const MAX_ERROR_DETAILS = 10
const MAX_FIELD_BYTES = 65535
const MAX_TOTAL_BYTES = 262144

export function newErrorDetail() {
  return { filePath: '', errorMessage: '', codeSnippet: '' }
}

export function utf8Bytes(value) {
  return new TextEncoder().encode(value).length
}

export function getErrorDetails(record) {
  if (Array.isArray(record?.details) && record.details.length) {
    return record.details.map((detail) => ({
      id: detail.id,
      filePath: detail.filePath || '',
      errorMessage: detail.errorMessage || '',
      codeSnippet: detail.codeSnippet || '',
    }))
  }

  if (record?.errorMessage) {
    return [
      {
        filePath: '',
        errorMessage: record.errorMessage,
        codeSnippet: record.codeSnippet || '',
      },
    ]
  }

  return []
}

export function validateErrorForm(form) {
  if (!form.title.trim()) return '에러 제목을 입력해 주세요.'
  if (!form.language.trim()) return '프로그래밍 언어를 입력해 주세요.'
  if (form.title.length > 200) return '제목은 200자 이내로 입력해 주세요.'
  if (form.language.length > 50) return '언어는 50자 이내로 입력해 주세요.'
  if (form.framework.length > 100) return '프레임워크는 100자 이내로 입력해 주세요.'
  if (Array.from(form.otherMemo || '').length > 5000)
    return '기타 메모는 5,000자 이내로 입력해 주세요.'
  if (!form.details.length) return '에러 상세 정보를 1개 이상 입력해 주세요.'
  if (form.details.length > MAX_ERROR_DETAILS)
    return '에러 상세 정보는 10개까지 입력할 수 있습니다.'

  let totalBytes =
    utf8Bytes(form.title + form.language + form.framework + (form.otherMemo || ''))
  for (let index = 0; index < form.details.length; index++) {
    const detail = form.details[index]
    if (!detail.errorMessage.trim())
      return `Error #${index + 1}의 에러 메시지를 입력해 주세요.`
    if (detail.filePath.length > 500)
      return `Error #${index + 1}의 파일 경로는 500자 이내로 입력해 주세요.`
    const messageBytes = utf8Bytes(detail.errorMessage)
    const codeBytes = utf8Bytes(detail.codeSnippet)
    if (messageBytes > MAX_FIELD_BYTES)
      return `Error #${index + 1}의 에러 메시지는 65,535바이트 이내로 입력해 주세요.`
    if (codeBytes > MAX_FIELD_BYTES)
      return `Error #${index + 1}의 관련 코드는 65,535바이트 이내로 입력해 주세요.`
    totalBytes += utf8Bytes(detail.filePath) + messageBytes + codeBytes
  }
  if (totalBytes > MAX_TOTAL_BYTES)
    return '전체 에러 상세 입력은 262,144바이트 이내로 입력해 주세요.'
  return ''
}

export function errorRequestBody(form) {
  const details = form.details.map((detail) => ({
    filePath: detail.filePath.trim() || null,
    errorMessage: detail.errorMessage,
    codeSnippet: detail.codeSnippet || null,
  }))
  const first = details[0]
  const body = {
    title: form.title,
    language: form.language,
    framework: form.framework || null,
    errorMessage: first.errorMessage,
    codeSnippet: first.codeSnippet,
    details,
  }
  if (form.otherMemo !== undefined) body.otherMemo = form.otherMemo || null
  return body
}
