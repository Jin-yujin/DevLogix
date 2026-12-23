export function visibleSuggestedCode(value) {
  if (typeof value !== 'string' || !value.trim() || value.trim().toLowerCase() === 'null') {
    return null
  }
  return value
}
