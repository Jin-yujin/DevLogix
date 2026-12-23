export const textFields = {
  resolutionNote: '문제 해결 과정',
  originalCode: '개선 전 코드',
  improvedCode: '개선 후 코드',
  improvementReason: '개선 이유',
  improvementEffect: '개선 효과',
}

export function validateRecord(form) {
  const errors = {}
  if (!form.title?.trim()) errors.title = '제목을 입력해 주세요.'
  else if (Array.from(form.title).length > 200)
    errors.title = '제목은 200자까지 입력할 수 있습니다.'
  if (!form.improvementReason?.trim()) errors.improvementReason = '개선 이유를 입력해 주세요.'
  for (const [key, label] of Object.entries(textFields)) {
    if (form[key] && new TextEncoder().encode(form[key]).length > 65535)
      errors[key] = label + ' 항목은 UTF-8 기준 65,535바이트까지 입력할 수 있습니다.'
  }
  if (form.otherMemo && Array.from(form.otherMemo).length > 5000)
    errors.otherMemo = '기타 메모는 5,000자까지 입력할 수 있습니다.'
  return errors
}

export function dateText(value) {
  return value?.replace('T', ' ').slice(0, 16)
}

export function filterRecords(records, query, onlyFavorites, oldest) {
  const term = query.trim().toLowerCase()
  return records
    .filter(
      (item) =>
        (!onlyFavorites || item.isFavorite) &&
        [item.title, item.errorTitle, item.language, item.framework, item.improvementReason].some(
          (value) => value?.toLowerCase().includes(term),
        ),
    )
    .sort((a, b) => (oldest ? 1 : -1) * (a.createdAt.localeCompare(b.createdAt) || a.id - b.id))
}
