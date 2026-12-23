export function visibleSuggestedCode(value) {
  if (typeof value !== 'string' || ['', 'null', 'undefined'].includes(value.trim().toLowerCase())) {
    return null
  }
  return value
}
