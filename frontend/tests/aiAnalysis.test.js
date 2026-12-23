import assert from 'node:assert/strict'
import { test } from 'node:test'
import { visibleSuggestedCode } from '../src/components/errors/analysisDisplay.js'

test('missing suggested code values are hidden without altering valid source text', () => {
  for (const value of [null, undefined, 'null', ' NULL ', '', ' \n\t ']) {
    assert.equal(visibleSuggestedCode(value), null)
  }

  const source = '  const value = null;\n  return value\n'
  assert.equal(visibleSuggestedCode(source), source)
})
