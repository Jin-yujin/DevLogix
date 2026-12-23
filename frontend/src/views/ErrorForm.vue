
<script setup>
import { computed, reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createError, getError, updateError } from '../api/errors.js'
import { useUnsavedChanges } from '../composables/useUnsavedChanges.js'
import ImageAttachments from '../components/ImageAttachments.vue'
import LanguageSelect from '../components/LanguageSelect.vue'
import {
  MAX_ERROR_DETAILS,
  getErrorDetails,
  newErrorDetail,
  utf8Bytes,
  validateErrorForm,
} from '../components/errors/errorDetails.js'

const route = useRoute()
const router = useRouter()

const id = route.params.id
const isEdit = computed(() => Boolean(id))

const form = reactive({
  title: '',
  language: '',
  framework: '',
  otherMemo: '',
  details: [newErrorDetail()],
})

const loading = ref(false)
const saving = ref(false)
const failure = ref('')
const loadFailure = ref('')
const existingImages = ref([])
const initialImageIds = ref([])
const newImages = ref([])
const imageChanges = computed(
  () => existingImages.value.map((image) => image.id).join(',') !== initialImageIds.value.join(',')
    || newImages.value.length > 0,
)
const { markClean, markSaved } = useUnsavedChanges(
  () => ({
    ...form,
    existingImageIds: existingImages.value.map((image) => image.id),
    newImages: newImages.value.map(({ name, size, lastModified }) => ({ name, size, lastModified })),
  }),
  saving,
  '작성 중인 내용이 있습니다. 페이지를 이동하면 입력한 내용이 사라집니다. 이동할까요?',
)

// 수정 화면에서는 기존 에러 데이터 조회
async function load() {
  if (!isEdit.value) {
    existingImages.value = []
    initialImageIds.value = []
    markClean()
    return
  }

  loading.value = true
  loadFailure.value = ''

  try {
    const record = await getError(id)

    form.title = record.title
    form.language = record.language
    form.framework = record.framework || ''
    form.otherMemo = record.otherMemo || ''
    form.details = getErrorDetails(record)
    existingImages.value = record.images || []
    initialImageIds.value = existingImages.value.map((image) => image.id)
    markClean()
  } catch (error) {
    loadFailure.value = error.message
  } finally {
    loading.value = false
  }
}

function validate() {
  return validateErrorForm(form)
}

function addDetail() {
  if (saving.value || form.details.length >= MAX_ERROR_DETAILS) return
  form.details.push(newErrorDetail())
}

function removeDetail(index) {
  if (saving.value || form.details.length <= 1) return
  form.details.splice(index, 1)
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
      ? await updateError(
        id,
        payload,
        imageChanges.value
          ? {
            keepImageIds: existingImages.value.map((image) => image.id),
            newImages: newImages.value,
          }
          : null,
      )
      : await createError(payload, newImages.value)

    markSaved()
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
            :disabled="saving"
          />

          <small>{{ form.title.length }} / 200</small>
        </label>

        <!-- 언어 및 프레임워크 -->
        <div class="ts-pair">
          <label>
            <span>프로그래밍 언어 <span class="required">*</span></span>

            <LanguageSelect
              v-model="form.language"
              required
              placeholder="언어 검색 또는 입력"
              :disabled="saving"
            />
          </label>

          <label>
            <span>프레임워크</span>

            <input
              v-model="form.framework"
              maxlength="100"
              placeholder="예: Spring Boot, Vue"
              :disabled="saving"
            />
          </label>
        </div>

        <section class="error-detail-list" aria-label="파일별 에러 상세 정보">
          <article
            v-for="(detail, index) in form.details"
            :key="index"
            class="error-detail-card"
          >
            <div class="ts-row error-detail-heading">
              <h3>Error #{{ index + 1 }}</h3>
              <button
                v-if="form.details.length > 1"
                class="ts-btn danger"
                type="button"
                :disabled="saving"
                :aria-label="`Error #${index + 1} 삭제`"
                @click="removeDetail(index)"
              >
                삭제
              </button>
            </div>
            <label>
              <span>파일명 또는 파일 경로 <span class="muted">(선택)</span></span>
              <input
                v-model="detail.filePath"
                maxlength="500"
                placeholder="예: src/components/Search.vue"
                :disabled="saving"
              />
            </label>
            <label>
              <span>에러 메시지 <span class="required">*</span></span>
              <textarea
                v-model="detail.errorMessage"
                required
                rows="5"
                placeholder="해당 파일에서 발생한 에러 메시지를 입력해 주세요."
                :disabled="saving"
              />
              <small>
                {{ utf8Bytes(detail.errorMessage).toLocaleString() }}
                / 65,535 bytes
              </small>
            </label>
            <label>
              <span>관련 코드 <span class="muted">(선택)</span></span>
              <textarea
                v-model="detail.codeSnippet"
                class="code-input"
                rows="8"
                spellcheck="false"
                placeholder="이 파일의 관련 코드를 입력해 주세요."
                :disabled="saving"
              />
            </label>
          </article>
          <button
            class="ts-btn"
            type="button"
            :disabled="saving || form.details.length >= MAX_ERROR_DETAILS"
            @click="addDetail"
          >
            ＋ 에러 메시지 및 관련 코드 추가
          </button>
        </section>

          <section class="error-image-section">
            <h3>첨부 이미지 <span class="muted">(선택)</span></h3>
            <ImageAttachments
              v-model:existing-images="existingImages"
              v-model:new-files="newImages"
            />
          </section>

          <label>
            <span>기타 메모 <span class="muted">(선택)</span></span>
            <textarea
              v-model="form.otherMemo"
              rows="4"
              maxlength="5000"
              placeholder="추가로 기억해 둘 내용을 입력해 주세요."
              :disabled="saving"
            />
            <small>{{ Array.from(form.otherMemo).length }} / 5,000자</small>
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

.error-detail-list {
  display: grid;
  gap: 14px;
  min-width: 0;
}

.error-detail-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 14px;
  min-width: 0;
  padding: 18px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: #11182780;
}

.error-detail-card label,
.error-detail-card input,
.error-detail-card textarea {
  min-width: 0;
  max-width: 100%;
}

.error-detail-heading {
  margin-bottom: 2px;
}

.error-detail-heading h3 {
  color: #c4b5fd;
  font-size: 16px;
}

.error-detail-card .ts-tag,
.error-detail-card pre {
  min-width: 0;
  max-width: 100%;
  overflow-wrap: anywhere;
}

.muted {
  color: var(--muted);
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
