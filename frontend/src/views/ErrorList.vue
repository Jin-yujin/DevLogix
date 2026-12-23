
<script setup>
import { onMounted, onBeforeUnmount, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import LanguageSelect from '../components/LanguageSelect.vue'
import { listErrors } from '../api/errors.js'

const records = ref([])
const keyword = ref('')
const language = ref('')
const languageExact = ref('')
const status = ref('')
const loading = ref(false)
const failure = ref('')
const filtered = ref(false)

let version = 0

// 에러 목록 조회 및 검색, 필터링
async function load() {
  const request = ++version

  loading.value = true
  failure.value = ''
  records.value = []

  filtered.value = Boolean(
    keyword.value.trim() ||
    language.value.trim() ||
    languageExact.value ||
    status.value
  )

  try {
    const items = await listErrors({
      keyword: keyword.value,
      language: languageExact.value ? '' : language.value,
      languageExact: languageExact.value,
      status: status.value,
    })

    if (version === request) {
      records.value = items
    }
  } catch (error) {
    if (version === request) {
      failure.value = error.message
    }
  } finally {
    if (version === request) {
      loading.value = false
    }
  }
}

// 검색 조건 초기화
function resetFilters() {
  keyword.value = ''
  language.value = ''
  languageExact.value = ''
  status.value = ''
  load()
}

// 해결 상태 표시
function statusLabel(value) {
  return value === 'SOLVED' ? '해결' : '미해결'
}

// 날짜 표시
function formatDate(value) {
  if (!value) return ''
  return String(value).slice(0, 10).replaceAll('-', '.')
}

onMounted(load)

onBeforeUnmount(() => {
  version++
})
</script>

<template>
  <section class="ts error-list">

    <!-- 목록 상단 -->
    <div class="ts-row">
      <div>
        <h2>Error Records</h2>
        <p class="description">
          개발 중 발생한 에러를 기록하고 해결 과정을 관리하세요.
        </p>
      </div>

      <RouterLink class="primary" to="/errors/new">
        ＋ 새 에러 등록
      </RouterLink>
    </div>

    <!-- 검색 및 필터 -->
    <form class="ts-tools" @submit.prevent="load">
      <input
        v-model="keyword"
        type="search"
        aria-label="에러 검색"
        placeholder="제목, 에러 메시지 또는 파일 경로 검색"
      />

      <LanguageSelect
        v-model="language"
        class="language-filter"
        aria-label="프로그래밍 언어 필터"
        placeholder="언어 검색 또는 입력"
        @search="languageExact = ''"
        @select="languageExact = $event"
      />

      <select
        v-model="status"
        aria-label="해결 상태"
        @change="load"
      >
        <option value="">전체 상태</option>
        <option value="UNSOLVED">미해결</option>
        <option value="SOLVED">해결</option>
      </select>

      <button class="primary" type="submit" :disabled="loading">
        검색
      </button>

      <button
        class="ts-btn"
        type="button"
        @click="resetFilters"
      >
        초기화
      </button>
    </form>

    <!-- 로딩 상태 -->
    <p v-if="loading" role="status">
      에러 기록을 불러오는 중입니다…
    </p>

    <!-- 조회 실패 -->
    <div v-else-if="failure" class="ts-panel" role="alert">
      {{ failure }}

      <button class="ts-btn" @click="load">
        다시 시도
      </button>
    </div>

    <!-- 조회 결과 -->
    <template v-else>

      <strong>
        {{ filtered ? '검색 결과' : '전체' }}
        <span class="ts-count">{{ records.length }}</span>개
      </strong>

      <!-- 기록이 없는 경우 -->
      <div v-if="!records.length" class="ts-empty ts-panel">
        <AppIcon name="bug" />

        <h2>
          {{ filtered
            ? '검색 결과가 없습니다'
            : '아직 등록된 에러가 없습니다' }}
        </h2>

        <p v-if="filtered">
          검색어나 필터를 변경해 보세요.
        </p>

        <RouterLink v-else to="/errors/new">
          첫 번째 에러를 기록해 보세요.
        </RouterLink>
      </div>

      <!-- 에러 기록 카드 -->
      <article
        v-for="record in records"
        :key="record.id"
        class="ts-panel ts-card"
      >
        <RouterLink :to="'/errors/' + record.id">

          <div class="ts-row">
            <h3 class="error-title">{{ record.title }}</h3>

            <span
              class="status-badge"
              :class="record.status === 'SOLVED'
                ? 'solved'
                : 'unsolved'"
            >
              {{ statusLabel(record.status) }}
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

          <p class="ts-preview">
            {{ record.errorMessage }}
          </p>

          <div class="card-bottom">
            상세 보기 →
          </div>

        </RouterLink>
      </article>
    </template>
  </section>
</template>

<style scoped>
.description {
  color: var(--muted);
  margin-top: 8px;
  font-size: 14px;
}

.ts-tools .language-filter {
  flex: 0 1 180px;
}

.error-title {
  min-width: 0;
  overflow-wrap: anywhere;
}

.status-badge {
  padding: 5px 12px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.solved {
  color: #34d399;
  background: #10b98120;
}

.unsolved {
  color: #fbbf24;
  background: #f59e0b20;
}

.ts-preview {
  overflow-wrap: anywhere;
}

.card-bottom {
  display: flex;
  justify-content: flex-end;
  color: var(--accent);
  font-size: 14px;
  margin-top: 10px;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 600px) {
  .ts-tools .language-filter {
    flex: 1 1 140px;
  }
}
</style>
