// Bound trace memory for large replacements; remaining lines are paired as changed.
const MAX_EDIT_DISTANCE = 512

function shortestEditScript(before, after) {
  const max = before.length + after.length
  const frontier = new Map([[1, 0]])
  const trace = []

  for (let distance = 0; distance <= Math.min(max, MAX_EDIT_DISTANCE); distance++) {
    trace.push(new Map(frontier))

    for (let diagonal = -distance; diagonal <= distance; diagonal += 2) {
      let x
      if (
        diagonal === -distance ||
        (diagonal !== distance &&
          (frontier.get(diagonal - 1) ?? -Infinity) <
            (frontier.get(diagonal + 1) ?? -Infinity))
      ) {
        x = frontier.get(diagonal + 1) ?? 0
      } else {
        x = (frontier.get(diagonal - 1) ?? 0) + 1
      }

      let y = x - diagonal
      while (x < before.length && y < after.length && before[x] === after[y]) {
        x++
        y++
      }

      frontier.set(diagonal, x)
      if (x >= before.length && y >= after.length) {
        return backtrack(trace, before, after)
      }
    }
  }

  return null
}

function backtrack(trace, before, after) {
  let x = before.length
  let y = after.length
  const operations = []

  for (let distance = trace.length - 1; distance >= 0; distance--) {
    const frontier = trace[distance]
    const diagonal = x - y
    const previousDiagonal =
      diagonal === -distance ||
      (diagonal !== distance &&
        (frontier.get(diagonal - 1) ?? -Infinity) <
          (frontier.get(diagonal + 1) ?? -Infinity))
        ? diagonal + 1
        : diagonal - 1
    const previousX = frontier.get(previousDiagonal) ?? 0
    const previousY = previousX - previousDiagonal

    while (x > previousX && y > previousY) {
      operations.push({ type: 'same', line: before[x - 1] })
      x--
      y--
    }

    if (distance === 0) break

    if (x === previousX) {
      operations.push({ type: 'added', line: after[y - 1] })
      y--
    } else {
      operations.push({ type: 'deleted', line: before[x - 1] })
      x--
    }
  }

  return operations.reverse()
}

function getOperations(before, after) {
  let prefix = 0
  while (
    prefix < before.length &&
    prefix < after.length &&
    before[prefix] === after[prefix]
  ) {
    prefix++
  }

  let suffix = 0
  while (
    suffix < before.length - prefix &&
    suffix < after.length - prefix &&
    before[before.length - 1 - suffix] === after[after.length - 1 - suffix]
  ) {
    suffix++
  }

  const beforeCore = before.slice(prefix, before.length - suffix)
  const afterCore = after.slice(prefix, after.length - suffix)
  let core = shortestEditScript(beforeCore, afterCore)

  if (!core) {
    core = [
      ...beforeCore.map((line) => ({ type: 'deleted', line })),
      ...afterCore.map((line) => ({ type: 'added', line })),
    ]
  }

  return [
    ...before.slice(0, prefix).map((line) => ({ type: 'same', line })),
    ...core,
    ...before
      .slice(before.length - suffix)
      .map((line) => ({ type: 'same', line })),
  ]
}

function alignOperations(operations) {
  const rows = []
  let beforeLine = 0
  let afterLine = 0
  let index = 0

  while (index < operations.length) {
    if (operations[index].type === 'same') {
      const line = operations[index].line
      beforeLine++
      afterLine++
      rows.push({
        status: 'same',
        before: { lineNumber: beforeLine, text: line },
        after: { lineNumber: afterLine, text: line },
      })
      index++
      continue
    }

    const deleted = []
    const added = []
    while (index < operations.length && operations[index].type !== 'same') {
      const operation = operations[index]
      if (operation.type === 'deleted') deleted.push(operation.line)
      else added.push(operation.line)
      index++
    }

    const beforeStart = beforeLine
    const afterStart = afterLine
    const changed = Math.min(deleted.length, added.length)

    for (let line = 0; line < changed; line++) {
      rows.push({
        status: 'changed',
        before: { lineNumber: beforeStart + line + 1, text: deleted[line] },
        after: { lineNumber: afterStart + line + 1, text: added[line] },
      })
    }
    for (let line = changed; line < deleted.length; line++) {
      rows.push({
        status: 'deleted',
        before: { lineNumber: beforeStart + line + 1, text: deleted[line] },
        after: null,
      })
    }
    for (let line = changed; line < added.length; line++) {
      rows.push({
        status: 'added',
        before: null,
        after: { lineNumber: afterStart + line + 1, text: added[line] },
      })
    }

    beforeLine += deleted.length
    afterLine += added.length
  }

  return rows
}

function splitLines(value) {
  return value ? value.split(/\r\n|\n|\r/) : []
}

export function diffLines(beforeText = '', afterText = '') {
  return alignOperations(
    getOperations(splitLines(beforeText), splitLines(afterText)),
  )
}
