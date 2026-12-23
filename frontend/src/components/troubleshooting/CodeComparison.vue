<script setup>
import { computed, ref } from 'vue'
import { diffLines } from './diffLines.js'

const props = defineProps({ before: String, after: String })
const feedback = ref(['', ''])
const busy = ref([false, false])
const beforePane = ref(null)
const afterPane = ref(null)
const rows = computed(() => diffLines(props.before, props.after))
const counts = computed(() =>
  rows.value.reduce(
    (total, row) => {
      if (row.status === 'added') total.added++
      if (row.status === 'deleted') total.deleted++
      if (row.status === 'changed') total.changed++
      return total
    },
    { added: 0, changed: 0, deleted: 0 },
  ),
)

function cell(row, side) {
  return side === 0 ? row.before : row.after
}

function cellStatus(row, side) {
  if (row.status === 'changed') return 'changed'
  if (row.status === 'added') return side === 1 ? 'added' : 'empty'
  if (row.status === 'deleted') return side === 0 ? 'deleted' : 'empty'
  return 'same'
}

function marker(status) {
  return {
    added: '+',
    changed: '~',
    deleted: '-',
    same: '·',
    empty: '',
  }[status]
}

function syncVertical(side) {
  const source = side === 0 ? beforePane.value : afterPane.value
  const target = side === 0 ? afterPane.value : beforePane.value
  if (source && target && source.scrollTop !== target.scrollTop) {
    target.scrollTop = source.scrollTop
  }
}

async function copy(side) {
  if (busy.value[side]) return
  busy.value[side] = true

  try {
    await navigator.clipboard.writeText(
      (side === 0 ? props.before : props.after) || '',
    )
    feedback.value[side] = '복사 완료'
  } catch {
    feedback.value[side] = '복사 권한을 확인해 주세요.'
  } finally {
    busy.value[side] = false
  }
}
</script>

<template>
  <section class="ts-panel code-comparison">
    <div class="diff-summary">
      <div class="diff-legend" aria-label="변경 상태 범례">
        <span class="legend-added">+ 추가</span>
        <span class="legend-deleted">- 삭제</span>
        <span class="legend-changed">~ 변경</span>
        <span class="legend-same">· 변경 없음</span>
      </div>
      <div class="diff-counts" aria-label="코드 변경 개수">
        <span class="legend-added">+ {{ counts.added }}</span>
        <span class="legend-changed">~ {{ counts.changed }}</span>
        <span class="legend-deleted">- {{ counts.deleted }}</span>
      </div>
    </div>

    <div
      class="diff-scroll"
      role="group"
      aria-label="Before와 After 코드 줄 비교"
    >
      <div class="diff-headings">
        <div class="diff-heading">
          <h3>Before · 개선 전</h3>
          <button
            class="ts-btn"
            :disabled="busy[0]"
            aria-label="Before 코드 복사"
            @click="copy(0)"
          >
            복사
          </button>
          <small role="status">{{ feedback[0] }}</small>
        </div>
        <div class="diff-heading">
          <h3>After · 개선 후</h3>
          <button
            class="ts-btn"
            :disabled="busy[1]"
            aria-label="After 코드 복사"
            @click="copy(1)"
          >
            복사
          </button>
          <small role="status">{{ feedback[1] }}</small>
        </div>
      </div>
      <div v-if="rows.length" class="diff-columns">
        <div
          ref="beforePane"
          class="diff-pane"
          tabindex="0"
          role="region"
          aria-label="Before 코드"
          @scroll.passive="syncVertical(0)"
        >
          <div v-for="(row, index) in rows" :key="index" class="diff-row">
            <div class="diff-cell" :class="'diff-cell--' + cellStatus(row, 0)">
              <span class="diff-gutter">
                <span class="diff-line-number">{{ cell(row, 0)?.lineNumber || '' }}</span>
                <span class="diff-marker" aria-hidden="true">
                  {{ marker(cellStatus(row, 0)) }}
                </span>
              </span>
              <code class="diff-code">{{ cell(row, 0)?.text ?? ' ' }}</code>
            </div>
          </div>
        </div>
        <div
          ref="afterPane"
          class="diff-pane"
          tabindex="0"
          role="region"
          aria-label="After 코드"
          @scroll.passive="syncVertical(1)"
        >
          <div v-for="(row, index) in rows" :key="index" class="diff-row">
            <div class="diff-cell" :class="'diff-cell--' + cellStatus(row, 1)">
              <span class="diff-gutter">
                <span class="diff-line-number">{{ cell(row, 1)?.lineNumber || '' }}</span>
                <span class="diff-marker" aria-hidden="true">
                  {{ marker(cellStatus(row, 1)) }}
                </span>
              </span>
              <code class="diff-code">{{ cell(row, 1)?.text ?? ' ' }}</code>
            </div>
          </div>
        </div>
      </div>
      <div v-else class="diff-empty">비교할 코드가 없습니다.</div>
    </div>
  </section>
</template>

<style scoped>
.code-comparison {
  display: grid;
  gap: 14px;
  min-width: 0;
  max-width: 100%;
}

.diff-summary,
.diff-legend,
.diff-counts,
.diff-heading {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.diff-summary {
  justify-content: space-between;
}

.diff-legend,
.diff-counts {
  font-size: 13px;
  font-weight: 600;
}

.legend-added {
  color: #34d399;
}

.legend-deleted {
  color: #f87171;
}

.legend-changed {
  color: #fbbf24;
}

.legend-same {
  color: var(--muted);
}

.diff-headings,
.diff-columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  min-width: 0;
}

.diff-headings {
  border-bottom: 1px solid var(--border);
}

.diff-heading {
  min-width: 0;
  min-height: 48px;
  padding: 6px 12px;
  background: var(--surface);
}

.diff-heading + .diff-heading {
  border-left: 1px solid var(--border);
}

.diff-heading h3 {
  margin-right: auto;
}

.diff-heading .ts-btn {
  height: 34px;
  font-size: 14px;
}

.diff-heading small {
  color: var(--muted);
}

.diff-scroll {
  max-width: 100%;
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--border);
  border-radius: 8px;
  background: var(--bg);
}

.diff-pane {
  max-height: 560px;
  min-width: 0;
  overflow: auto;
  overscroll-behavior: contain;
}

.diff-pane + .diff-pane {
  border-left: 1px solid var(--border);
}

.diff-row {
  width: max-content;
  min-width: 100%;
}

.diff-cell {
  display: flex;
  align-items: stretch;
  width: max-content;
  min-width: 100%;
  min-height: 27px;
  padding: 3px 8px;
  border-bottom: 1px solid #ffffff0a;
  font: 13px/1.6 Consolas, monospace;
}

.diff-cell--same,
.diff-cell--empty {
  background: var(--bg);
}

.diff-cell--added {
  background: #10b98124;
}

.diff-cell--deleted {
  background: #ef444424;
}

.diff-cell--changed {
  background: #f59e0b24;
}

.diff-gutter {
  position: sticky;
  left: 0;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  flex: none;
  padding-right: 8px;
  background: inherit;
}

.diff-line-number {
  width: 4ch;
  flex: none;
  color: var(--muted);
  text-align: right;
  user-select: none;
}

.diff-marker {
  width: 1ch;
  flex: none;
  color: var(--muted);
  font-weight: 700;
  user-select: none;
}

.diff-cell--added .diff-marker {
  color: #34d399;
}

.diff-cell--deleted .diff-marker {
  color: #f87171;
}

.diff-cell--changed .diff-marker {
  color: #fbbf24;
}

.diff-code {
  display: block;
  width: max-content;
  min-width: max-content;
  white-space: pre;
  color: var(--text);
}

.diff-empty {
  padding: 18px;
  color: var(--muted);
}

@media (max-width: 600px) {
  .diff-summary {
    align-items: flex-start;
  }

  .diff-legend,
  .diff-counts {
    gap: 8px;
  }
}
</style>
