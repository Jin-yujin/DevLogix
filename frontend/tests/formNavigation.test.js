import assert from 'node:assert/strict'
import { test } from 'node:test'
import {
  createUnsavedLeaveGuard,
  handleUnsavedBeforeUnload,
} from '../src/utils/formNavigation.js'

function makeState(overrides = {}) {
  return {
    isDirty: () => false,
    isSaving: () => false,
    isSaved: () => false,
    confirm: () => true,
    ...overrides,
  }
}

test('clean and successfully saved forms leave without confirmation', () => {
  let confirmations = 0
  const confirm = () => {
    confirmations++
    return true
  }

  assert.equal(createUnsavedLeaveGuard(makeState({ confirm }))(), true)
  assert.equal(
    createUnsavedLeaveGuard(makeState({ isSaved: () => true, confirm }))(),
    true,
  )
  assert.equal(confirmations, 0)
})

test('dirty forms require confirmation and save requests block route changes', () => {
  let confirmations = 0
  const deny = () => {
    confirmations++
    return false
  }

  assert.equal(
    createUnsavedLeaveGuard(makeState({ isDirty: () => true, confirm: deny }))(),
    false,
  )
  assert.equal(
    createUnsavedLeaveGuard(
      makeState({ isDirty: () => true, isSaving: () => true, confirm: deny }),
    )(),
    false,
  )
  assert.equal(
    createUnsavedLeaveGuard(
      makeState({ isDirty: () => true, isSaved: () => true, confirm: deny }),
    )(),
    false,
  )
  assert.equal(confirmations, 2)

  assert.equal(
    createUnsavedLeaveGuard(
      makeState({ isDirty: () => true, confirm: () => true }),
    )(),
    true,
  )
})

test('beforeunload is requested only for dirty or saving forms', () => {
  const event = {
    prevented: false,
    preventDefault() {
      this.prevented = true
    },
  }

  handleUnsavedBeforeUnload(event, makeState())
  assert.equal(event.prevented, false)

  handleUnsavedBeforeUnload(event, makeState({ isDirty: () => true }))
  assert.equal(event.prevented, true)
  assert.equal(event.returnValue, '')

  event.prevented = false
  delete event.returnValue
  handleUnsavedBeforeUnload(event, makeState({ isSaving: () => true }))
  assert.equal(event.prevented, true)
  assert.equal(event.returnValue, '')

  event.prevented = false
  delete event.returnValue
  handleUnsavedBeforeUnload(
    event,
    makeState({ isDirty: () => true, isSaved: () => true }),
  )
  assert.equal(event.prevented, true)
})
