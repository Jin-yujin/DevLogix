import assert from 'node:assert/strict'
import { test } from 'node:test'
import { diffLines } from '../src/components/troubleshooting/diffLines.js'

test('empty and identical code preserve the expected line numbers', () => {
  assert.deepEqual(diffLines('', ''), [])
  assert.deepEqual(diffLines('', 'one'), [
    { status: 'added', before: null, after: { lineNumber: 1, text: 'one' } },
  ])
  assert.deepEqual(diffLines('one\ntwo', 'one\ntwo'), [
    {
      status: 'same',
      before: { lineNumber: 1, text: 'one' },
      after: { lineNumber: 1, text: 'one' },
    },
    {
      status: 'same',
      before: { lineNumber: 2, text: 'two' },
      after: { lineNumber: 2, text: 'two' },
    },
  ])
})

test('middle insertions and deletions keep counterpart rows blank', () => {
  const inserted = diffLines('first\nlast', 'first\nmiddle\nlast')
  assert.deepEqual(
    inserted.map(({ status, before, after }) => [status, before?.lineNumber, after?.lineNumber]),
    [
      ['same', 1, 1],
      ['added', undefined, 2],
      ['same', 2, 3],
    ],
  )

  const deleted = diffLines('first\nmiddle\nlast', 'first\nlast')
  assert.deepEqual(
    deleted.map(({ status, before, after }) => [status, before?.lineNumber, after?.lineNumber]),
    [
      ['same', 1, 1],
      ['deleted', 2, undefined],
      ['same', 3, 2],
    ],
  )
})

test('contiguous deletions and additions pair as changed lines', () => {
  const rows = diffLines('start\nold one\nold two\nend', 'start\nnew one\nnew two\nend')

  assert.deepEqual(
    rows.map(({ status, before, after }) => [
      status,
      before?.lineNumber,
      before?.text,
      after?.lineNumber,
      after?.text,
    ]),
    [
      ['same', 1, 'start', 1, 'start'],
      ['changed', 2, 'old one', 2, 'new one'],
      ['changed', 3, 'old two', 3, 'new two'],
      ['same', 4, 'end', 4, 'end'],
    ],
  )
})

test('separated edits and repeated lines retain their actual alignment', () => {
  const rows = diffLines('repeat\nkeep\nrepeat\nremove\nend', 'repeat\nadded\nkeep\nrepeat\nend')

  assert.deepEqual(
    rows.map(({ status, before, after }) => [
      status,
      before?.lineNumber,
      after?.lineNumber,
    ]),
    [
      ['same', 1, 1],
      ['added', undefined, 2],
      ['same', 2, 3],
      ['same', 3, 4],
      ['deleted', 4, undefined],
      ['same', 5, 5],
    ],
  )
})

test('long code with a small insertion stays aligned without truncating lines', () => {
  const before = Array.from({ length: 4000 }, (_, index) => 'line ' + index)
  const after = [...before.slice(0, 2000), 'new line', ...before.slice(2000)]
  const rows = diffLines(before.join('\n'), after.join('\n'))

  assert.equal(rows.length, 4001)
  assert.equal(rows[2000].status, 'added')
  assert.equal(rows[2000].before, null)
  assert.deepEqual(rows[2000].after, { lineNumber: 2001, text: 'new line' })
  assert.equal(rows[2001].before.lineNumber, 2001)
  assert.equal(rows[2001].after.lineNumber, 2002)
})

test('large replacements use bounded memory and pair corresponding lines', () => {
  const before = Array.from({ length: 260 }, (_, index) => 'old line ' + index)
  const after = Array.from({ length: 260 }, (_, index) => 'new line ' + index)
  const rows = diffLines(before.join('\n'), after.join('\n'))

  assert.equal(rows.length, 260)
  assert.ok(rows.every((row) => row.status === 'changed'))
  assert.deepEqual(rows[259], {
    status: 'changed',
    before: { lineNumber: 260, text: 'old line 259' },
    after: { lineNumber: 260, text: 'new line 259' },
  })
})
