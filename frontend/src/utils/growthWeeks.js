import { calendarDay, seoulCalendarDate } from './seoulDates.js'

export function shiftDays(date, days) {
  const result = new Date(date + 'T00:00:00Z')
  result.setUTCDate(result.getUTCDate() + days)
  return result.toISOString().slice(0, 10)
}

export function currentWeek(now = new Date()) {
  return weekStartForDate(seoulCalendarDate(now))
}

export function weekStartForDate(date) {
  const day = calendarDay(date)
  return day ? shiftDays(date, -((day.getUTCDay() + 6) % 7)) : null
}

export function validWeek(date, latest = currentWeek()) {
  return Boolean(date && date >= '1001-01-01' && date <= latest && weekStartForDate(date) === date)
}
