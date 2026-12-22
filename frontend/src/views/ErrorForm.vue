
<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createError, getError, updateError } from '../api/errors.js'

const route = useRoute()
const router = useRouter()

const id = route.params.id
const isEdit = computed(() => Boolean(id))

const form = reactive({
  title: '',
  language: '',
  framework: '',
  errorMessage: '',
  codeSnippet: '',
})

const loading = ref(false)
const saving = ref(false)
const failure = ref('')
const loadFailure = ref('')

// 수정 화면에서는 기존 에러 데이터 조회
async function load() {
  if (!isEdit.value) return

  loading.value = true
  loadFailure.value = ''

  try {
    const record = await getError(id)

    form.title = record.title
    form.language = record.language
    form.framework = record.framework || ''
    form.errorMessage = record.errorMessage
    form.codeSnippet = record.codeSnippet || ''
  } catch (error) {
    loadFailure.value = error.message
  } finally {
    loading.value = false
  }
}

// UTF-8 바이트 길이 계산
function byteLength(value) {
  return new TextEncoder().encode(value).length
}

// 입력값 검증
function validate() {
  if (!form.title.trim()) {
    return '에러 제목을 입력해 주세요.'
  }

  if (!form.language.trim()) {
    return '프로그래밍 언어를 입력해 주세요.'
  }

  if (!form.errorMessage.trim()) {
    return '에러 메시지를 입력해 주세요.'
  }

  if (form.title.length > 200) {
    return '제목은 200자 이내로 입력해 주세요.'
  }

  if (form.language.length > 50) {
    return '언어는 50자 이내로 입력해 주세요.'
  }

  if (form.framework.length > 100) {
    return '프레임워크는 100자 이내로 입력해 주세요.'
  }

  if (byteLength(form.errorMessage) > 65535) {
    return '에러 메시지는 65,535바이트 이내로 입력해 주세요.'
  }

  if (byteLength(form.codeSnippet) > 65535) {
    return '코드는 65,535바이트 이내로 입력해 주세요.'
  }

  return ''
}

// 에러 등록 또는 수정
async function save() {
  if (saving.value || loading.value || loadFailure.value) return

  failure.value = validate()

  if (failure.value) return

  saving.value = true

  try {
    const payload = {
      ...form,
      title: form.title.trim(),
      language: form.language.trim(),
      framework: form.framework.trim(),
    }

    const record = isEdit.value
      ? await updateError(id, payload)
      : await createError(payload)

    await router.push('/errors/' + record.id)
  } catch (error) {
    failure.value = error.message
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="ts error-form">

    <RouterLink
      :to="isEdit ? '/errors/' + id : '/errors'"
      class="back-link"
    >
      ← {{ isEdit ? '에러 상세' : '에러 목록' }}
    </RouterLink>

    <!-- 로딩 상태 -->
    <p v-if="loading" role="status">
      에러 정보를 불러오는 중입니다…
    </p>

    <!-- 기존 데이터 조회 실패 -->
    <div v-else-if="loadFailure" class="ts-panel" role="alert">
      <p>{{ loadFailure }}</p>
      <button class="ts-btn" @click="load">
        다시 시도
      </button>
    </div>

    <!-- 에러 등록 및 수정 폼 -->
    <form v-else class="ts-fields" @submit.prevent="save">

      <div class="ts-panel ts-fields">
        <h2>{{ isEdit ? '에러 기록 수정' : '새 에러 등록' }}</h2>

        <p class="description">
          에러 메시지와 관련 코드를 기록해 두면
          AI 분석 및 트러블슈팅에 활용할 수 있어요.
        </p>

        <!-- 제목 -->
        <label>
          <span>에러 제목 <span class="required">*</span></span>

          <input
            v-model="form.title"
            required
            maxlength="200"
            placeholder="예: NullPointerException"
          />

          <small>{{ form.title.length }} / 200</small>
        </label>

        <!-- 언어 및 프레임워크 -->
        <div class="ts-pair">
          <label>
            <span>프로그래밍 언어 <span class="required">*</span></span>

            <input
              v-model="form.language"
              list="languages"
              required
              maxlength="50"
              placeholder="예: Java"
            />

            <datalist id="languages">
              <option value="Java" />
              <option value="JavaScript" />
              <option value="Python" />
              <option value="SQL" />
              <option value="TypeScript" />
              <option value="C" />
              <option value="C++" />
              <option value="Kotlin" />
              <option value="HTML" />
              <option value="CSS" />
            </datalist>
          </label>

          <label>
            <span>프레임워크</span>

            <input
              v-model="form.framework"
              maxlength="100"
              placeholder="예: Spring Boot, Vue"
            />
          </label>
        </div>

        <!-- 에러 메시지 -->
        <label>
          <span>에러 메시지 <span class="required">*</span></span>

          <textarea
            v-model="form.errorMessage"
            required
            rows="6"
            placeholder="발생한 에러 메시지를 입력해 주세요."
          />

          <small>
            {{ byteLength(form.errorMessage).toLocaleString() }}
            / 65,535 bytes
          </small>
        </label>

        <!-- 에러 발생 코드 -->
        <label>
          <span>관련 코드</span>

          <textarea
            v-model="form.codeSnippet"
            class="code-input"
            rows="10"
            spellcheck="false"
            placeholder="에러가 발생한 코드를 입력해 주세요."
          />

          <small>
            {{ byteLength(form.codeSnippet).toLocaleString() }}
            / 65,535 bytes
          </small>
        </label>

        <!-- 보안 안내 -->
        <div class="security-notice">
          <strong>민감정보 입력 주의</strong>

          <p>
            API Key, 비밀번호, JWT 토큰, 개인정보 등
            외부에 노출되면 안 되는 정보는 제거한 뒤 등록해 주세요.
          </p>
        </div>
      </div>

      <!-- 저장 실패 -->
      <p v-if="failure" role="alert">
        {{ failure }}
      </p>

      <!-- 하단 버튼 -->
      <div class="ts-actions">
        <RouterLink
          v-if="!saving"
          class="ts-btn"
          :to="isEdit ? '/errors/' + id : '/errors'"
        >
          취소
        </RouterLink>

        <button
          class="primary"
          type="submit"
          :disabled="saving"
        >
          {{ saving
            ? '저장 중…'
            : isEdit
              ? '수정 완료'
              : '에러 등록' }}
        </button>
      </div>

    </form>
  </section>
</template>

<style scoped>
.back-link {
  color: var(--accent);
  font-size: 14px;
}

.description,
small {
  color: var(--muted);
  font-weight: 400;
}

.required {
  color: var(--error);
}

.code-input {
  font-family: Consolas, monospace;
  line-height: 1.7;
  tab-size: 4;
}

.security-notice {
  padding: 16px;
  border: 1px solid #f59e0b40;
  background: #f59e0b0d;
  border-radius: 9px;
}

.security-notice strong {
  color: #fbbf24;
  font-size: 14px;
}

.security-notice p {
  color: #d1d5db;
  font-size: 14px;
  line-height: 1.7;
  margin-top: 6px;
}

button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
