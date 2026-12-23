import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import {
  createUnsavedLeaveGuard,
  handleUnsavedBeforeUnload,
} from '../utils/formNavigation.js'

export function useUnsavedChanges(getValues, saving, message) {
  const baseline = ref('')
  const initialized = ref(false)
  const saved = ref(false)
  const isDirty = computed(
    () => initialized.value && JSON.stringify(getValues()) !== baseline.value,
  )

  function markClean() {
    baseline.value = JSON.stringify(getValues())
    initialized.value = true
    saved.value = false
  }

  function markSaved() {
    markClean()
    saved.value = true
  }

  const state = {
    isDirty: () => isDirty.value,
    isSaving: () => saving.value,
    isSaved: () => saved.value,
  }

  onBeforeRouteLeave(
    createUnsavedLeaveGuard({
      ...state,
      confirm: () => window.confirm(message),
    }),
  )

  function beforeUnload(event) {
    handleUnsavedBeforeUnload(event, state)
  }

  onMounted(() => window.addEventListener('beforeunload', beforeUnload))
  onBeforeUnmount(() => window.removeEventListener('beforeunload', beforeUnload))

  return { isDirty, markClean, markSaved }
}
