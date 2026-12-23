
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  getError,
  deleteError,
  updateErrorStatus,
  listAnalyses,
} from '../api/errors.js'
import { recordsForError } from '../api/troubleshooting.js'
import AiAnalysisPanel from '../components/errors/AiAnalysisPanel.vue'
import { getErrorDetails } from '../components/errors/errorDetails.js'
import ImageAttachments from '../components/ImageAttachments.vue'
import { downloadRecordMarkdown } from '../utils/recordReports.js'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const id = route.params.id

const record = ref(null)
const details = computed(() => getErrorDetails(record.value))
const solutions = ref([])

const loading = ref(false)
const solutionsLoading = ref(false)
const saving = ref(false)
const analyzing = ref(false)
const exporting = ref(false)

const failure = ref('')
const actionFailure = ref('')
const solutionsFailure = ref('')

// 에러 상세 정보 조회
async function load() {
  loading.value = true
  failure.value = ''
  record.value = null

  try {
    record.value = await getError(id)
    loadSolutions()
  } catch (error) {
    failure.value = error.message
  } finally {
    loading.value = false
  }
}

// 연결된 트러블슈팅 조회
async function loadSolutions() {
  solutionsLoading.value = true
  solutionsFailure.value = ''

  try {
    solutions.value = await recordsForError(id)
  } catch (error) {
    solutionsFailure.value = error.message
  } finally {
    solutionsLoading.value = false
  }
}

// 해결 상태 변경
async function toggleStatus() {
  if (!record.value || saving.value || analyzing.value) return

  saving.value = true
  actionFailure.value = ''

  try {
    const nextStatus =
      record.value.status === 'SOLVED'
        ? 'UNSOLVED'
        : 'SOLVED'

    record.value = await updateErrorStatus(id, nextStatus)
  } catch (error) {
    actionFailure.value = error.message
  } finally {
    saving.value = false
  }
}

// 에러 기록 삭제
async function remove() {
  if (saving.value || analyzing.value) return

  const confirmed = window.confirm(
    '이 에러 기록을 휴지통으로 이동할까요?\n' +
    '연결된 기록은 함께 숨겨지며, 영구 삭제 전에는 휴지통에서 복원할 수 있습니다.'
  )

  if (!confirmed) return

  saving.value = true
  actionFailure.value = ''

  try {
    await deleteError(id)
    await router.push('/errors')
  } catch (error) {
    actionFailure.value = error.message
  } finally {
    saving.value = false
  }
}

async function exportMarkdown() {
  if (!record.value || exporting.value) return
  exporting.value = true
  actionFailure.value = ''
  try {
    const [current, analyses] = await Promise.all([getError(id), listAnalyses(id)])
    await downloadRecordMarkdown('error', current, {
      details: getErrorDetails(current),
      analysis: analyses[0] || null,
      author: auth.user?.nickname || '',
    })
  } catch (error) {
    actionFailure.value = error.message
  } finally {
    exporting.value = false
  }
}

function formatDate(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

onMounted(load)
</script>

<template>
  <section class="ts error-detail">

    <RouterLink to="/errors" class="back-link">
      ← 에러 목록
    </RouterLink>

    <!-- 로딩 -->
    <p v-if="loading" role="status">
      에러 정보를 불러오는 중입니다…
    </p>

    <!-- 조회 실패 -->
    <div v-else-if="failure" class="ts-panel" role="alert">
      <p>{{ failure }}</p>

      <button class="ts-btn" @click="load">
        다시 시도
      </button>
    </div>

    <template v-else-if="record">

      <!-- 기본 정보 -->
      <div class="ts-panel ts-fields">

        <div class="ts-row">
          <h2 class="record-title">{{ record.title }}</h2>

          <span
            class="status-badge"
            :class="record.status === 'SOLVED'
              ? 'solved'
              : 'unsolved'"
          >
            {{ record.status === 'SOLVED'
              ? '해결 완료'
              : '미해결' }}
          </span>
        </div>

        <div class="ts-meta">
          <span class="ts-tag">
            {{ record.language }}
          </span>

          <span v-if="record.framework" class="ts-tag">
            {{ record.framework }}
          </span>

          <time :datetime="record.createdAt">
            {{ formatDate(record.createdAt) }}
          </time>
        </div>

        <!-- 상태 변경 및 수정·삭제 -->
        <div class="ts-actions">

          <button
            class="primary"
            :disabled="saving || analyzing"
            @click="toggleStatus"
          >
            {{ record.status === 'SOLVED'
              ? '미해결로 변경'
              : '✓ 해결 완료 처리' }}
          </button>

          <RouterLink
            v-if="!saving && !analyzing"
            class="ts-btn"
            :to="'/errors/' + record.id + '/edit'"
          >
            수정
          </RouterLink>

          <button
            class="ts-btn danger"
            :disabled="saving || analyzing"
            @click="remove"
          >
            삭제
          </button>
          <button class="ts-btn" :disabled="exporting" @click="exportMarkdown">
            {{ exporting ? 'Markdown 생성 중…' : 'Markdown 내보내기' }}
          </button>
          <a
            class="ts-btn"
            :href="router.resolve('/reports/error/' + record.id).href"
            target="_blank"
            rel="noopener"
          >
            PDF 보고서 (인쇄 / PDF 저장)
          </a>
        </div>

        <p v-if="actionFailure" role="alert">
          {{ actionFailure }}
        </p>

      </div>

      <section class="ts-panel ts-fields">
        <h3>에러 상세 정보 ({{ details.length }})</h3>
        <article
          v-for="(detail, index) in details"
          :key="detail.id ?? index"
          class="error-detail-card"
        >
          <div class="ts-row">
            <h4>Error #{{ index + 1 }}</h4>
            <span class="ts-tag">{{ detail.filePath || '파일 경로 미지정' }}</span>
          </div>
          <h4>에러 메시지</h4>
          <pre class="error-message">{{ detail.errorMessage }}</pre>
          <h4>관련 코드</h4>
          <pre v-if="detail.codeSnippet" class="code-block">{{ detail.codeSnippet }}</pre>
          <p v-else class="ts-text muted">등록된 코드가 없습니다.</p>
        </article>
      </section>

      <section v-if="record.images?.length" class="ts-panel ts-fields">
        <h3>첨부 이미지</h3>
        <ImageAttachments :existing-images="record.images" readonly />
      </section>

      <section v-if="record.otherMemo?.trim()" class="ts-panel ts-fields">
        <h3>기타 메모</h3>
        <p class="ts-text">{{ record.otherMemo }}</p>
      </section>

      <!-- AI 분석 영역 -->
      <AiAnalysisPanel
        :error-id="id"
        :disabled="saving"
        @busy="analyzing = $event"
      />

      <!-- 연관 트러블슈팅 -->
      <div class="ts-panel ts-fields">

        <div class="ts-row">
          <h3>연결된 트러블슈팅</h3>

          <RouterLink
            class="primary"
            :to="{
              path: '/troubleshootings/new',
              query: { errorId: record.id }
            }"
          >
            ＋ 해결 과정 기록
          </RouterLink>
        </div>

        <p v-if="solutionsLoading" role="status">
          해결 기록을 불러오는 중입니다…
        </p>

        <div v-else-if="solutionsFailure" role="alert">
          {{ solutionsFailure }}

          <button class="ts-btn" @click="loadSolutions">
            다시 시도
          </button>
        </div>

        <p v-else-if="!solutions.length" class="muted">
          아직 등록된 트러블슈팅이 없습니다.
        </p>

        <RouterLink
          v-for="solution in solutions"
          :key="solution.id"
          :to="'/troubleshootings/' + solution.id"
          class="solution-link"
        >
          <strong>{{ solution.title }}</strong>
          <span>상세 보기 →</span>
        </RouterLink>

      </div>
    </template>
  </section>
</template>

<style scoped>
.back-link {
  color: var(--accent);
  font-size: 14px;
}

.record-title {
  overflow-wrap: anywhere;
  min-width: 0;
}

.status-badge {
  border-radius: 6px;
  padding: 5px 12px;
  font-size: 13px;
  font-weight: 600;
}

.solved {
  color: #34d399;
  background: #10b98120;
}

.unsolved {
  color: #fbbf24;
  background: #f59e0b20;
}

.error-message,
.code-block {
  margin-top: 16px;
  padding: 16px;
  border-radius: 8px;
  background: var(--bg);
  font-family: Consolas, monospace;
  font-size: 14px;
  line-height: 1.8;
  overflow: auto;
  max-height: 500px;
}

.error-message {
  color: #fca5a5;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.code-block {
  white-space: pre;
  color: #d1d5db;
}

.muted {
  color: var(--muted);
}

.error-detail-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 12px;
  min-width: 0;
  padding: 18px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: #11182780;
}

.error-detail-card h4 {
  color: #c4b5fd;
}

.error-detail-card .ts-tag,
.error-detail-card pre {
  min-width: 0;
  max-width: 100%;
  overflow-wrap: anywhere;
}

.solution-link {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border: 1px solid var(--border);
  border-radius: 9px;
  color: var(--text);
}

.solution-link:hover {
  border-color: var(--accent);
}

.solution-link span {
  color: var(--accent);
  font-size: 13px;
  flex-shrink: 0;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
