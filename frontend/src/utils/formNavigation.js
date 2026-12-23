export function createUnsavedLeaveGuard({ isDirty, isSaving, isSaved, confirm }) {
  return () => {
    if (isDirty()) {
      if (isSaving()) return false
      return confirm()
    }

    return isSaved() || !isSaving()
  }
}

export function handleUnsavedBeforeUnload(event, { isDirty, isSaving, isSaved }) {
  if (!isDirty() && (isSaved() || !isSaving())) return

  event.preventDefault()
  event.returnValue = ''
}
