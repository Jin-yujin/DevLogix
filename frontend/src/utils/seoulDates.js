const seoulDate = new Intl.DateTimeFormat('en-CA', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  timeZone: 'Asia/Seoul',
})

export function seoulCalendarDate(value) {
  // API의 오프셋 없는 가입 일시는 한국 표준시의 LocalDateTime이다.
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}(T\d{2}:\d{2}(?::\d{2}(?:\.\d+)?)?)?$/.test(value))
    return calendarDay(value.slice(0, 10)) ? value.slice(0, 10) : ''
  if (!value) return ''
  const date = new Date(value)
  if (!Number.isFinite(date.getTime())) return ''
  const parts = Object.fromEntries(seoulDate.formatToParts(date).map(({ type, value }) => [type, value]))
  return `${parts.year}-${parts.month}-${parts.day}`
}

export function calendarDay(value) {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return null
  // 달력 날짜 계산용 표기다. 시간대 변환은 seoulCalendarDate에서 먼저 수행한다.
  const date = new Date(value + 'T00:00:00Z')
  return Number.isFinite(date.getTime()) && date.toISOString().slice(0, 10) === value ? date : null
}

export function serviceUseDays(joinedAt, now = new Date()) {
  const joined = calendarDay(seoulCalendarDate(joinedAt))
  const today = calendarDay(seoulCalendarDate(now))
  return joined && today ? Math.max(1, (today - joined) / 86_400_000 + 1) : null
}
