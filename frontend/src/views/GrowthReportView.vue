<script setup>
import { computed, onMounted, ref } from 'vue'
import { getGrowthReport, generateGrowthReport } from '../api/growthReports.js'
import AnalysisWarning from '../components/AnalysisWarning.vue'
import AppIcon from '../components/AppIcon.vue'
import { currentWeek, shiftDays, validWeek, weekStartForDate } from '../utils/growthWeeks.js'
import {
  downloadGrowthMarkdown, growthAnalysisFields, growthAnalysisWarning, growthStatValues, growthWeekChanges,
} from '../utils/recordReports.js'
import { dateText } from '../components/troubleshooting/fields.js'

const latest = currentWeek()
const week = ref(latest)
const report = ref(null)
const loading = ref(false)
const generating = ref(false)
const exporting = ref(false)
const failure = ref('')
const actionFailure = ref('')
const dateError = ref('')
const busy = computed(() => loading.value || generating.value || exporting.value)
const stats = computed(() => report.value?.statistics)
const analysis = computed(() => report.value?.analysisRestriction ? null : report.value?.analysis)
const warning = computed(() => report.value && growthAnalysisWarning(report.value))
const candidates = computed(() => analysis.value?.portfolioCandidates ?? report.value?.availableCandidates ?? [])
const canGoBack = computed(() => validWeek(shiftDays(week.value, -7), latest))

async function load() {
  loading.value = true
  failure.value = ''
  actionFailure.value = ''
  report.value = null
  try {
    report.value = await getGrowthReport(week.value)
  } catch (error) {
    failure.value = error.message
  } finally {
    loading.value = false
  }
}

function selectWeek(value) {
  if (busy.value) return
  dateError.value = ''
  const selectedWeek = weekStartForDate(value)
  if (!validWeek(selectedWeek, latest)) {
    dateError.value = '이번 주 또는 그 이전의 날짜를 선택해 주세요.'
    return
  }
  if (selectedWeek !== week.value) {
    week.value = selectedWeek
    load()
  }
}

function changeDate(event) {
  selectWeek(event.target.value)
  event.target.value = week.value
}

async function generate() {
  if (busy.value || !report.value || report.value.insufficientData) return
  generating.value = true
  actionFailure.value = ''
  try {
    report.value = await generateGrowthReport(week.value, Boolean(report.value.generatedAt))
  } catch (error) {
    actionFailure.value = error.message
  } finally {
    generating.value = false
  }
}

async function exportMarkdown() {
  if (busy.value || !report.value) return
  exporting.value = true
  actionFailure.value = ''
  try {
    report.value = await getGrowthReport(week.value)
    downloadGrowthMarkdown(report.value)
  } catch (error) {
    actionFailure.value = error.message
  } finally {
    exporting.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="ts growth">
    <div class="ts-row growth-heading">
      <div>
        <h2>주간 성장 리포트</h2>
        <p class="week-range" aria-live="polite"><time :datetime="week">{{ week }}</time> ~
          <time :datetime="shiftDays(week, 6)">{{ shiftDays(week, 6) }}</time> <span>· 한국 표준시</span></p>
      </div>
      <div class="week-controls" role="group" aria-label="조회 주차 선택">
        <button type="button" class="ts-btn" aria-label="이전 주" :disabled="busy || !canGoBack" @click="selectWeek(shiftDays(week, -7))">
          <AppIcon name="chevron-left" /><span>이전 주</span>
        </button>
        <input class="date-control" type="date" aria-label="날짜 선택" :value="week"
          min="1001-01-01" :max="shiftDays(latest, 6)" :disabled="busy" @change="changeDate" />
        <button type="button" class="ts-btn" aria-label="다음 주" :disabled="busy || week >= latest" @click="selectWeek(shiftDays(week, 7))">
          <span>다음 주</span><AppIcon name="chevron-right" />
        </button>
      </div>
    </div>
    <p v-if="dateError" role="alert" class="page-message error">{{ dateError }}</p>
    <p v-if="loading" role="status">주간 데이터를 불러오는 중입니다…</p>
    <div v-else-if="failure" class="ts-panel" role="alert">
      <p>{{ failure }}</p>
      <button type="button" class="ts-btn" @click="load">다시 시도</button>
    </div>
    <template v-else-if="stats">
      <section aria-label="주간 핵심 활동" class="stat-grid">
        <article v-for="[label, value, suffix] in growthStatValues(stats)" :key="label" class="ts-panel stat">
          <h3>{{ label }}</h3><strong>{{ value }}{{ suffix }}</strong>
        </article>
      </section>
      <p class="muted">{{ stats.definitions }}</p>
      <div class="pair">
        <section class="ts-panel">
          <h3>직전 주 대비</h3>
          <p v-if="!stats.comparison.hasActivity" class="muted">직전 주 활동 기록이 부족합니다.</p>
          <dl class="metrics">
            <div v-for="[label, value] in growthWeekChanges(stats.comparison)" :key="label"><dt>{{ label }}</dt><dd>{{ value }}</dd></div>
          </dl>
        </section>
        <section class="ts-panel">
          <h3>주요 기술 스택</h3>
          <h4>언어</h4>
          <p v-if="!stats.languages.length" class="muted">기록 없음</p>
          <ul v-else class="stack">
            <li v-for="item in stats.languages" :key="item.name" class="ts-tag">{{ item.name }} · {{ item.count }}건</li>
          </ul>
          <h4>프레임워크</h4>
          <p v-if="!stats.frameworks.length" class="muted">기록 없음</p>
          <ul v-else class="stack">
            <li v-for="item in stats.frameworks" :key="item.name" class="ts-tag">{{ item.name }} · {{ item.count }}건</li>
          </ul>
        </section>
      </div>
      <section class="ts-panel">
        <div class="ts-row">
          <h3>AI 성장 분석</h3>
          <div class="ts-actions">
            <button type="button" class="primary" :disabled="busy || report.insufficientData" @click="generate">
              {{ generating ? '분석 중…' : report.generatedAt ? 'AI 리포트 재생성' : 'AI 리포트 생성' }}
            </button>
            <button type="button" class="ts-btn" :disabled="busy" @click="exportMarkdown">Markdown 내보내기</button>
            <RouterLink class="ts-btn" :to="'/reports/growth/' + week" target="_blank" rel="noopener">PDF 저장</RouterLink>
          </div>
        </div>
        <p v-if="report.generatedAt" class="ts-meta">{{ dateText(report.generatedAt) }} · {{ report.modelName }}</p>
        <p v-if="actionFailure" class="page-message error" role="alert">{{ actionFailure }}</p>
        <p v-if="generating" role="status">이번 주 기록을 분석하고 있습니다…</p>
        <AnalysisWarning v-if="warning">{{ warning }}</AnalysisWarning>
        <p v-if="report.insufficientData">분석에는 사용할 수 있는 에러 또는 트러블슈팅 기록이 2건 이상 필요합니다. 현재 {{ report.evidenceRecordCount }}건입니다.</p>
        <p v-else-if="!analysis && !report.stale && !generating">리포트를 생성하면 이번 주 기록을 바탕으로 분석합니다.</p>
        <template v-if="analysis">
          <p class="ts-text">{{ analysis.activitySummary }}</p>
          <article v-for="[key, label] in growthAnalysisFields" :key="key" class="insight">
            <h4>{{ label }}</h4>
            <ul v-if="analysis[key].length">
              <li v-for="(item, index) in analysis[key]" :key="index" class="ts-text">{{ item }}</li>
            </ul>
            <p v-else class="muted">확인할 수 있는 근거가 없습니다.</p>
          </article>
        </template>
          <article v-if="analysis || candidates.length" class="insight">
            <h4>{{ report.analysisRestriction ? '현재 확인할 수 있는 추천 기록' : '포트폴리오 추천 기록' }}</h4>
            <p v-if="!candidates.length" class="muted">추천할 기록이 없습니다.</p>
            <ul v-else>
              <li v-for="candidate in candidates" :key="candidate.troubleshootingId">
                <RouterLink :to="'/troubleshootings/' + candidate.troubleshootingId">{{ candidate.title }}</RouterLink>
                <p v-if="candidate.reason" class="ts-text">{{ candidate.reason }}</p>
              </li>
            </ul>
          </article>
      </section>
    </template>
  </section>
</template>

<style scoped>
.stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(155px, 1fr)); gap: 12px; }
.pair { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(270px, 100%), 1fr)); gap: 12px; }
.stat h3 { margin: 0 0 8px; color: var(--muted); font-size: .9rem; }
.stat strong { font-size: 1.4rem; }
.growth-heading { align-items: center; }
.week-range { margin: 6px 0 0; font-weight: 650; }
.week-range span { color: var(--muted); font-weight: 400; white-space: nowrap; }
.week-controls {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 8px;
  min-width: 0;
  max-width: 100%;
}
.week-controls .ts-btn, .date-control { height: 44px; margin: 0; }
.week-controls .ts-btn { display: flex; align-items: center; justify-content: center; gap: 5px; white-space: nowrap; }
.week-controls svg { width: 16px; height: 16px; flex: none; }
.date-control { min-width: 0; width: 100%; color-scheme: dark; padding-inline: 10px; cursor: pointer; }
@media (max-width: 600px) {
  .week-controls { width: 100%; }
  .week-controls .ts-btn { width: 44px; padding: 0; }
  .week-controls .ts-btn span { display: none; }
}
.growth h4 { margin-bottom: 8px; }
.metrics div { display: flex; justify-content: space-between; gap: 12px; padding-block: 4px; }
.metrics dd { margin: 0; }
.stack { display: flex; flex-wrap: wrap; gap: 6px; padding: 0; list-style: none; }
.insight { border-top: 1px solid rgb(148 163 184 / 20%); margin-top: 16px; }
</style>
