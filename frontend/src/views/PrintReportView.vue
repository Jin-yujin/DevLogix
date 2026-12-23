<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getError, listAnalyses } from '../api/errors.js'
import { getRecord } from '../api/troubleshooting.js'
import { getGrowthReport } from '../api/growthReports.js'
import { getErrorDetails } from '../components/errors/errorDetails.js'
import ImageAttachments from '../components/ImageAttachments.vue'
import AnalysisWarning from '../components/AnalysisWarning.vue'
import { useAuthStore } from '../stores/auth'
import { buildGrowthReport, buildRecordReport } from '../utils/recordReports.js'
import { validWeek } from '../utils/growthWeeks.js'

const route = useRoute()
const auth = useAuthStore()
const record = ref(null)
const details = ref([])
const analysis = ref(null)
const loading = ref(true)
const imagesReady = ref(true)
const imageFailure = ref(false)
const failure = ref('')
const kind = computed(() => route.params.kind)
const report = computed(() => {
  if (!record.value) return null
  if (kind.value === 'growth') return buildGrowthReport(record.value)
  return buildRecordReport(kind.value, record.value, {
    details: details.value,
    analysis: analysis.value,
    author: auth.user?.nickname || '',
  })
})

async function load() {
  loading.value = true
  failure.value = ''
  try {
    if (kind.value === 'error') {
      record.value = await getError(route.params.id)
      imagesReady.value = !(record.value.images?.length)
      details.value = getErrorDetails(record.value)
      const analyses = await listAnalyses(route.params.id)
      analysis.value = analyses[0] || null
    } else if (kind.value === 'troubleshooting') {
      record.value = await getRecord(route.params.id)
      imagesReady.value = !(record.value.images?.length)
    } else if (kind.value === 'growth' && validWeek(route.params.id)) {
      record.value = await getGrowthReport(route.params.id)
    } else {
      throw new Error('보고서 종류가 올바르지 않습니다.')
    }
  } catch (error) {
    failure.value = error.message
  } finally {
    loading.value = false
  }
}

function printReport() {
  window.print()
}

onMounted(load)
</script>

<template>
  <section class="print-report-page">
    <p v-if="loading" role="status">보고서 데이터를 불러오는 중입니다…</p>
    <div v-else-if="failure" class="ts-panel" role="alert">
      <p>{{ failure }}</p>
      <button class="ts-btn" type="button" @click="load">다시 시도</button>
    </div>
    <template v-else-if="report">
      <div class="print-actions">
        <p>
          브라우저 인쇄 기능을 사용합니다. 인쇄 대화상자에서
          <strong>PDF로 저장</strong>을 선택하세요. PDF 파일을 직접 다운로드하는 기능은 아닙니다.
        </p>
        <button
          class="primary"
          type="button"
          :disabled="!imagesReady || imageFailure"
          @click="printReport"
        >
          {{ imageFailure ? '이미지를 확인해 주세요' : imagesReady ? '인쇄 / PDF로 저장' : '이미지 불러오는 중…' }}
        </button>
      </div>

      <article class="print-report">
        <header class="report-brand">
          <strong>DevLogix</strong>
          <span>{{ kind === 'growth' ? report.kind : report.kind + ' 기술 보고서' }}</span>
        </header>
        <h1>{{ report.title }}</h1>

        <dl class="report-metadata">
          <div v-for="[label, value] in report.metadata" :key="label">
            <dt>{{ label }}</dt>
            <dd>{{ value }}</dd>
          </div>
        </dl>

        <section v-for="section in report.sections" :key="section.title" class="report-section">
          <h2>{{ section.title }}</h2>
          <article v-for="item in section.blocks" :key="item.label" class="report-block">
            <h3>{{ item.label }}</h3>
            <pre v-if="item.type === 'code'">{{ item.value }}</pre>
            <AnalysisWarning v-else-if="item.type === 'warning'">{{ item.value }}</AnalysisWarning>
            <p v-else>{{ item.value }}</p>
          </article>
        </section>

        <section v-if="record.images?.length" class="report-section">
          <h2>첨부 이미지</h2>
          <p v-if="imageFailure" role="alert">일부 이미지를 불러오지 못했습니다. 다시 불러온 뒤 인쇄하세요.</p>
          <ImageAttachments
            :existing-images="record.images"
            readonly
            @loaded="imagesReady = true; imageFailure = false"
            @load-error="imagesReady = false; imageFailure = true"
          />
        </section>

        <footer>DevLogix · 개발 문제 해결 기록</footer>
      </article>
    </template>
  </section>
</template>

<style>
.print-report-page {
  padding: clamp(18px, 4vw, 48px);
}

.print-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 20px;
  padding: 14px 18px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: var(--surface);
}

.print-actions p {
  margin: 0;
  color: var(--muted);
  line-height: 1.6;
}

.print-report {
  max-width: 900px;
  margin: 0 auto;
  padding: 48px;
  color: #172033;
  background: #fff;
  box-shadow: 0 12px 32px #0003;
  font-family: Arial, "Malgun Gothic", sans-serif;
  line-height: 1.65;
}

.report-brand {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding-bottom: 14px;
  border-bottom: 2px solid #8b5cf6;
  color: #5b21b6;
}

.report-brand strong {
  font-size: 20px;
}

.report-brand span {
  font-size: 13px;
}

.print-report h1 {
  margin: 28px 0;
  font-size: 30px;
  overflow-wrap: anywhere;
}

.report-metadata {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 24px;
  margin: 0 0 32px;
  padding: 18px;
  border-radius: 8px;
  background: #f5f3ff;
}

.report-metadata > div {
  min-width: 0;
}

.report-metadata dt {
  color: #6b7280;
  font-size: 12px;
}

.report-metadata dd {
  margin: 2px 0 0;
  overflow-wrap: anywhere;
  font-weight: 600;
}

.report-section {
  margin: 28px 0;
  break-inside: auto;
}

.report-section > h2 {
  padding-bottom: 7px;
  border-bottom: 1px solid #ddd6fe;
  color: #5b21b6;
}

.report-block {
  margin: 18px 0;
  break-inside: auto;
}

.report-block h3 {
  margin-bottom: 8px;
  font-size: 15px;
}

.report-block p,
.report-block pre {
  margin: 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  word-break: break-word;
}

.report-block pre {
  padding: 14px;
  border-radius: 7px;
  color: #111827;
  background: #f3f4f6;
  font: 11px/1.5 Consolas, "Malgun Gothic", monospace;
}

.print-report footer {
  margin-top: 40px;
  padding-top: 12px;
  border-top: 1px solid #e5e7eb;
  color: #6b7280;
  font-size: 11px;
}

@page {
  size: A4 portrait;
  margin: 16mm;
}

@media print {
  .workspace aside,
  .workspace main > header,
  .print-actions,
  .image-card-actions {
    display: none !important;
  }

  .workspace,
  .workspace main {
    display: block !important;
    min-height: 0 !important;
    background: #fff !important;
  }

  .print-report-page {
    padding: 0 !important;
  }

  .print-report {
    max-width: none;
    margin: 0;
    padding: 0;
    box-shadow: none;
  }

  .report-metadata {
    print-color-adjust: exact;
    -webkit-print-color-adjust: exact;
  }

  .report-block pre {
    print-color-adjust: exact;
    -webkit-print-color-adjust: exact;
  }

  .image-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }

  .image-preview {
    height: auto !important;
    background: #fff !important;
  }

  .image-preview img {
    max-height: 240px;
    object-fit: contain;
  }
}

@media (max-width: 600px) {
  .print-actions {
    align-items: stretch;
    flex-direction: column;
  }

  .print-report {
    padding: 24px;
  }

  .report-metadata {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
