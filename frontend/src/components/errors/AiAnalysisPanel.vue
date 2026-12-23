
<script setup>
import { computed, onMounted, ref } from 'vue'
import AppIcon from '../AppIcon.vue'
import { visibleSuggestedCode } from './analysisDisplay.js'
import { analyzeError, listAnalyses } from '../../api/errors.js'

const props = defineProps({
  errorId: {
    type: [String, Number],
    required: true,
  },
  disabled: Boolean,
})

const emit = defineEmits(['busy'])

const analyses = ref([])
const loading = ref(false)
const analyzing = ref(false)
const failure = ref('')
const historyFailure = ref('')

const latest = computed(() => analyses.value[0] || null)
const latestSuggestedCode = computed(() =>
  visibleSuggestedCode(latest.value?.suggestedCode),
)

// 저장된 분석 이력 조회
async function loadHistory() {
  loading.value = true
  historyFailure.value = ''

  try {
    analyses.value = await listAnalyses(props.errorId)
  } catch (error) {
    historyFailure.value = error.message
  } finally {
    loading.value = false
  }
}

// 실제 AI 분석 및 재분석 요청
async function analyze() {
  if (
    analyzing.value ||
    loading.value ||
    props.disabled ||
    historyFailure.value
  ) return

  const confirmed = window.confirm(
    '저장된 에러 메시지와 관련 코드가 외부 AI 서비스(GMS)에 전송됩니다.\n' +
    '개인정보, API Key, 비밀번호 등 민감정보를 제거했는지 확인해 주세요.\n' +
    'AI 분석 시 크레딧이 차감될 수 있습니다.\n\n' +
    '분석을 진행하시겠습니까?'
  )

  if (!confirmed) return

  analyzing.value = true
  failure.value = ''
  emit('busy', true)

  try {
    const result = await analyzeError(props.errorId)

    analyses.value = [
      result,
      ...analyses.value.filter((item) => item.id !== result.id),
    ]

    await loadHistory()
  } catch (error) {
    failure.value =
      error.status === 502
        ? 'AI 분석에 실패했습니다. GMS 설정 및 서비스 상태를 확인해 주세요.'
        : error.message

    // 요청 시간이 초과되었더라도
    // 서버에 분석 결과가 저장되었을 가능성이 있으므로
    // 자동 재분석 대신 기존 이력을 먼저 확인한다.
    await loadHistory()
  } finally {
    analyzing.value = false
    emit('busy', false)
  }
}

function formatDate(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

// 상세 화면에 처음 접근할 때는
// 저장된 분석 이력만 불러온다.
onMounted(loadHistory)
</script>

<template>
  <section class="ts-panel ts-fields ai-panel">

    <!-- AI 분석 헤더 -->
    <div class="ts-row">
      <div class="ai-heading">
        <AppIcon name="code" />
        <div>
          <h2>AI 에러 분석</h2>
          <p class="muted">
            에러의 원인과 해결 방법을 확인해 보세요.
          </p>
        </div>
      </div>

      <button
        class="primary"
        :disabled="
          analyzing ||
          loading ||
          disabled ||
          Boolean(historyFailure)
        "
        @click="analyze"
      >
        {{ analyzing
          ? 'AI 분석 중…'
          : latest
            ? '다시 분석하기'
            : 'AI 분석하기' }}
      </button>
    </div>

    <!-- 분석 진행 상태 -->
    <div
      v-if="analyzing"
      class="analysis-loading"
      role="status"
      aria-live="polite"
    >
      <span class="spinner"></span>

      <div>
        <strong>AI가 에러를 분석하고 있습니다.</strong>
        <p>
          분석 결과를 생성하고 저장하는 중입니다.
          잠시만 기다려 주세요.
        </p>
      </div>
    </div>

    <!-- 분석 실패 -->
    <div v-if="failure" class="analysis-error" role="alert">
      <p>{{ failure }}</p>
      <p>
        재분석하기 전에 아래 분석 이력에
        새로운 결과가 저장되었는지 확인해 주세요.
      </p>
    </div>

    <!-- 이력 조회 실패 -->
    <div v-if="historyFailure" role="alert">
      <p>{{ historyFailure }}</p>

      <button
        class="ts-btn"
        :disabled="analyzing"
        @click="loadHistory"
      >
        이력 다시 조회
      </button>
    </div>

    <p v-else-if="loading" role="status">
      분석 이력을 불러오는 중입니다…
    </p>

    <!-- 분석 결과가 없는 경우 -->
    <div
      v-else-if="!latest && !analyzing"
      class="empty-analysis"
    >
      <AppIcon name="bug" />

      <h3>아직 AI 분석 결과가 없습니다.</h3>

      <p>
        AI 분석하기 버튼을 눌러
        에러의 원인과 해결 방법을 확인해 보세요.
      </p>
    </div>

    <!-- 최신 AI 분석 결과 -->
    <div v-if="latest" class="ts-fields">

      <div class="ts-row">
        <span class="analysis-tag">
          최신 분석 결과
        </span>

        <span class="muted">
          {{ latest.modelName || 'AI 모델' }}
          · {{ formatDate(latest.createdAt) }}
        </span>
      </div>

      <!-- 발생 원인 -->
      <article class="analysis-item cause">
        <h3>발생 원인</h3>
        <p>{{ latest.rootCause }}</p>
      </article>

      <!-- 상세 설명 -->
      <article class="analysis-item">
        <h3>상세 설명</h3>
        <p>{{ latest.explanation }}</p>
      </article>

      <!-- 해결 방법 -->
      <article class="analysis-item solution">
        <h3>해결 방법</h3>
        <p>{{ latest.solution }}</p>
      </article>

      <!-- 추천 코드 -->
      <article class="analysis-item">
        <h3>AI 추천 코드</h3>

        <pre v-if="latestSuggestedCode">{{ latestSuggestedCode }}</pre>

        <p v-else class="muted">
          제공된 정보만으로 구체적인 수정 코드를 제안하기 어렵습니다.
        </p>
      </article>

      <p class="ai-notice">
        AI 분석 결과는 실제 오류 원인과 다를 수 있습니다.
        추천 코드는 직접 검토하고 테스트한 뒤 적용해 주세요.
      </p>
    </div>

    <!-- 이전 분석 이력 -->
    <div v-if="analyses.length > 1" class="ts-fields">

      <h3>
        이전 분석 이력 ({{ analyses.length - 1 }}건)
      </h3>

      <details
        v-for="analysis in analyses.slice(1)"
        :key="analysis.id"
        class="history-card"
      >
        <summary>
          {{ formatDate(analysis.createdAt) }}
          · {{ analysis.modelName || 'AI 모델' }}
        </summary>

        <div class="history-content">
          <h3>발생 원인</h3>
          <p>{{ analysis.rootCause }}</p>

          <h3>상세 설명</h3>
          <p>{{ analysis.explanation }}</p>

          <h3>해결 방법</h3>
          <p>{{ analysis.solution }}</p>

          <template v-if="visibleSuggestedCode(analysis.suggestedCode)">
            <h3>추천 코드</h3>
            <pre>{{ visibleSuggestedCode(analysis.suggestedCode) }}</pre>
          </template>
        </div>
      </details>
    </div>

  </section>
</template>

<style scoped>
.ai-panel {
  border-color: #7954d7;
  background: linear-gradient(
    145deg,
    #231f40,
    var(--surface)
  );
}

.ai-heading {
  display: flex;
  align-items: center;
  gap: 14px;
}

.ai-heading svg {
  color: #a78bfa;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
}

.muted {
  color: var(--muted);
  font-size: 13px;
  margin-top: 6px;
}

.analysis-tag {
  color: #c4b5fd;
  background: #8b5cf626;
  padding: 5px 12px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
}

.analysis-item {
  padding: 18px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 10px;
  min-width: 0;
}

.analysis-item h3 {
  color: #c4b5fd;
}

.analysis-item p,
.history-content p {
  margin-top: 12px;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  color: #d1d5db;
  line-height: 1.8;
}

.cause {
  border-left: 3px solid #f59e0b;
}

.solution {
  border-left: 3px solid #10b981;
}

.solution h3 {
  color: #34d399;
}

pre {
  background: var(--bg);
  border-radius: 8px;
  padding: 16px;
  color: #d1d5db;
  font: 14px/1.8 Consolas, monospace;
  white-space: pre;
  overflow: auto;
  max-height: 500px;
  margin-top: 12px;
}

.empty-analysis {
  text-align: center;
  padding: 36px 12px;
  color: var(--muted);
}

.empty-analysis svg {
  width: 32px;
  height: 32px;
  color: #a78bfa;
  margin-bottom: 12px;
}

.empty-analysis p {
  margin-top: 8px;
}

.analysis-loading {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px;
  background: #8b5cf615;
  border-radius: 10px;
}

.analysis-loading p {
  color: var(--muted);
  margin-top: 6px;
  font-size: 14px;
}

.spinner {
  width: 28px;
  height: 28px;
  border: 3px solid #8b5cf640;
  border-top-color: #a78bfa;
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
  flex-shrink: 0;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (prefers-reduced-motion: reduce) {
  .spinner {
    animation: none;
  }
}

.analysis-error {
  background: #ef444415;
  border: 1px solid #ef444440;
  border-radius: 8px;
  padding: 14px;
}

.ai-notice {
  font-size: 13px;
  color: var(--muted);
  line-height: 1.7;
}

.history-card {
  padding: 16px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: var(--surface);
}

.history-card summary {
  cursor: pointer;
  font-size: 14px;
  color: #c4b5fd;
}

.history-content {
  display: grid;
  gap: 12px;
  margin-top: 18px;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
