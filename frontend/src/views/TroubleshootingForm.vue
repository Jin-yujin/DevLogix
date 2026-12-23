<script setup>
import { computed, reactive, ref, nextTick, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import ImageAttachments from '../components/ImageAttachments.vue'
import ImprovementAnalysisPanel from '../components/troubleshooting/ImprovementAnalysisPanel.vue'
import { useUnsavedChanges } from '../composables/useUnsavedChanges.js'
import { textFields, validateRecord } from '../components/troubleshooting/fields'
import {
  createRecord,
  updateRecord,
  analyzeImprovement,
  getRecord,
  errorOptions,
  validId,
} from '../api/troubleshooting'
import { getError, updateErrorStatus } from '../api/errors.js'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const selected = ref(route.query.errorId ?? '')
const options = ref([])
const solveRelatedError = ref(false)
const createdRecord = ref(null)
const statusFailure = ref('')
const form = reactive({
  title: '',
  ...Object.fromEntries(Object.keys(textFields).map((key) => [key, ''])),
  otherMemo: '',
})
const errors = ref({})
const loading = ref(true)
const saving = ref(false)
const failure = ref('')
const saveFailure = ref('')
const analysisLoading = ref(false)
const analysisError = ref('')
const analysisResult = ref(null)
const storedAnalysis = ref(null)
const hasNewAnalysis = ref(false)
const analysisSnapshot = ref('')
const analysisNotice = ref('')
const editor = ref(null)
const existingImages = ref([])
const initialImageIds = ref([])
const newImages = ref([])
const imageChanges = computed(
  () => existingImages.value.map((image) => image.id).join(',') !== initialImageIds.value.join(',')
    || newImages.value.length > 0,
)
const back = id ? '/troubleshootings/' + id : '/troubleshootings'
const selectedError = computed(
  () => options.value.find((item) => String(item.id) === String(selected.value)),
)
const { markClean, markSaved } = useUnsavedChanges(
  () => ({
    errorId: selected.value,
    ...form,
    analysisProof: hasNewAnalysis.value ? analysisResult.value?.analysisProof : null,
    existingImageIds: existingImages.value.map((image) => image.id),
    newImages: newImages.value.map(({ name, size, lastModified }) => ({ name, size, lastModified })),
  }),
  saving,
  '작성 중인 내용이 있습니다. 페이지를 이동하면 입력한 내용이 사라집니다. 이동할까요?',
)
const analysisInput = () => ({
  errorId: String(selected.value),
  originalCode: form.originalCode,
  improvedCode: form.improvedCode,
  resolutionNote: form.resolutionNote,
  improvementReason: form.improvementReason,
})
const analysisStale = computed(
  () => Boolean(analysisResult.value) &&
    (analysisResult.value.stale || JSON.stringify(analysisInput()) !== analysisSnapshot.value),
)
const effectAlreadyApplied = computed(
  () =>
    Boolean(analysisResult.value?.suggestedEffect) &&
    form.improvementEffect.includes(analysisResult.value.suggestedEffect.trim()),
)
function showStoredAnalysis() {
  hasNewAnalysis.value = false
  analysisResult.value = storedAnalysis.value
  const snapshot = storedAnalysis.value?.inputSnapshot
  analysisSnapshot.value = snapshot ? JSON.stringify({
    errorId: String(snapshot.errorId),
    originalCode: snapshot.originalCode,
    improvedCode: snapshot.improvedCode,
    resolutionNote: snapshot.resolutionNote,
    improvementReason: snapshot.improvementReason,
  }) : ''
  analysisNotice.value = ''
}

async function load() {
  loading.value = true
  failure.value = ''
  try {
    if (id) {
      const item = await getRecord(id)
      selected.value = item.errorRecordId
      options.value = [{ id: item.errorRecordId, title: item.errorTitle }]
      for (const key of Object.keys(form)) form[key] = item[key] ?? ''
      storedAnalysis.value = item.improvementAnalysis ?? null
      showStoredAnalysis()
      existingImages.value = item.images || []
      initialImageIds.value = existingImages.value.map((image) => image.id)
    } else if (route.query.errorId !== undefined) {
      if (typeof selected.value !== 'string' || !validId(selected.value))
        throw new Error('연결할 에러 번호를 확인해 주세요.')
      const item = await getError(selected.value)
      options.value = [{ id: item.id, title: item.title, status: item.status }]
    } else {
      options.value = await errorOptions()
    }
  } catch (error) {
    failure.value =
      !id && route.query.errorId === undefined && [404, 405].includes(error.status)
        ? '에러 목록 API가 아직 구현되지 않아 기록을 선택할 수 없습니다. 연동 후 다시 시도해 주세요.'
        : error.message
  } finally {
    loading.value = false
    if (!failure.value) markClean()
  }
}

async function analyzeEffect() {
  if (analysisLoading.value || saving.value || loading.value) return
  analysisError.value = ''
  analysisNotice.value = ''

  if (!validId(selected.value)) {
    analysisError.value = '연결할 에러 기록을 먼저 선택해 주세요.'
    return
  }
  if (!form.originalCode.trim() || !form.improvedCode.trim()) {
    analysisError.value = 'Before와 After 코드를 모두 입력해 주세요.'
    return
  }
  if (form.originalCode === form.improvedCode) {
    analysisError.value = 'Before와 After 코드가 동일해 분석할 변경 사항이 없습니다.'
    return
  }

  const submittedInput = analysisInput()
  analysisLoading.value = true
  try {
    analysisResult.value = await analyzeImprovement(submittedInput.errorId, submittedInput)
    analysisSnapshot.value = JSON.stringify(submittedInput)
    hasNewAnalysis.value = true
  } catch (error) {
    analysisError.value = error.message
  } finally {
    analysisLoading.value = false
  }
}

function applySuggestedEffect() {
  if (!analysisResult.value?.suggestedEffect?.trim() || analysisStale.value || effectAlreadyApplied.value) return
  const suggestion = analysisResult.value.suggestedEffect.trim()
  const existing = form.improvementEffect.trimEnd()
  form.improvementEffect = existing ? existing + '\n\n' + suggestion : suggestion
  analysisNotice.value = '추천 문장을 개선 효과에 추가했습니다. 내용을 확인하고 직접 수정할 수 있습니다.'
}

onMounted(load)

async function save() {
  if (saving.value || loading.value || analysisLoading.value || createdRecord.value) return
  saveFailure.value = ''
  errors.value = validateRecord(form)
  if (!validId(selected.value)) errors.value.errorId = '연결할 에러를 선택해 주세요.'
  if (Object.keys(errors.value).length) {
    await nextTick()
    editor.value.querySelector('[aria-invalid="true"]')?.focus()
    return
  }
  saving.value = true
  try {
    const payload = { ...form }
    if (hasNewAnalysis.value && !analysisStale.value) payload.improvementAnalysis = analysisResult.value
    const saved = id
      ? await updateRecord(
        id,
        payload,
        imageChanges.value
          ? {
            keepImageIds: existingImages.value.map((image) => image.id),
            newImages: newImages.value,
          }
          : null,
      )
      : await createRecord(selected.value, payload, newImages.value)
    if (id && editor.value) {
      markSaved()
      await router.replace('/troubleshootings/' + saved.id)
    } else {
      createdRecord.value = saved
      markSaved()
      await finishCreate()
    }
  } catch (error) {
    saveFailure.value = error.message
  } finally {
    saving.value = false
  }
}

async function finishCreate() {
  statusFailure.value = ''
  if (solveRelatedError.value) {
    const relatedError = selectedError.value
    if (!relatedError) {
      statusFailure.value =
        '트러블슈팅은 저장됐지만 관련 에러를 찾지 못해 해결 상태를 변경하지 못했습니다.'
      return
    }
    if (relatedError.status !== 'SOLVED') {
      try {
        const updated = await updateErrorStatus(relatedError.id, 'SOLVED')
        relatedError.status = updated.status
      } catch (error) {
        statusFailure.value =
          `트러블슈팅 #${createdRecord.value.id}은 저장됐지만 에러 해결 상태 변경에 실패했습니다. ` +
          `${error.message} 저장된 트러블슈팅은 다시 생성되지 않습니다.`
        return
      }
    }
  }
  await router.replace('/troubleshootings/' + createdRecord.value.id)
}

async function retryStatusChange() {
  if (!createdRecord.value || saving.value) return
  saving.value = true
  try {
    await finishCreate()
  } catch (error) {
    saveFailure.value = error.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="ts">
    <RouterLink :to="back">← {{ id ? '상세로' : '목록으로' }}</RouterLink>
    <p v-if="loading" role="status">기록을 불러오는 중입니다…</p>
    <div v-else-if="failure" role="alert">
      {{ failure }} <button class="ts-btn" @click="load">다시 시도</button>
    </div>
    <div v-else-if="!options.length" class="ts-empty ts-panel">
      <h2>연결할 에러 기록이 없습니다</h2>
      <RouterLink to="/errors">에러 기록에서 먼저 에러를 등록해 주세요.</RouterLink>
    </div>
    <form ref="editor" v-else @submit.prevent="save" novalidate>
      <fieldset :disabled="saving || Boolean(createdRecord)">
        <div class="ts-panel ts-fields">
          <label
            >연결할 에러 기록 *
            <select
              v-model="selected"
              :disabled="!!id || $route.query.errorId !== undefined"
              required
              :aria-invalid="!!errors.errorId"
              @change="errors.errorId = ''"
            >
              <option disabled value="">에러 기록을 선택하세요</option>
              <option v-for="item in options" :key="item.id" :value="item.id">
                {{ item.title }}
              </option>
            </select>
            <small v-if="errors.errorId" role="alert">{{ errors.errorId }}</small>
          </label>
          <label v-if="!id" class="solve-related-error">
            <input v-model="solveRelatedError" type="checkbox" />
            <span>관련 에러를 해결 완료 상태로 변경</span>
          </label>
          <label
            >트러블슈팅 제목 *
            <input
              v-model="form.title"
              required
              placeholder="어떤 문제를 해결했나요?"
              :aria-invalid="!!errors.title"
              @input="errors.title = ''"
            />
            <small v-if="errors.title" role="alert">{{ errors.title }}</small>
          </label>
          <label
            >문제 해결 과정
            <textarea
              v-model="form.resolutionNote"
              rows="4"
              placeholder="문제를 재현하고 원인을 찾은 과정을 남겨 보세요."
              :aria-invalid="!!errors.resolutionNote"
              @input="errors.resolutionNote = ''"
            ></textarea>
            <small v-if="errors.resolutionNote" role="alert">{{ errors.resolutionNote }}</small>
          </label>
        </div>
        <div class="ts-pair">
          <label
            v-for="key in ['originalCode', 'improvedCode']"
            :key="key"
            class="ts-panel ts-code"
          >
            <span>{{ key === 'originalCode' ? 'Before' : 'After' }} · {{ textFields[key] }}</span>
            <textarea
              v-model="form[key]"
              rows="9"
              wrap="off"
              spellcheck="false"
              placeholder="실제 코드를 붙여넣으세요"
              :aria-invalid="!!errors[key]"
              @input="errors[key] = ''"
            ></textarea>
            <small v-if="errors[key]" role="alert">{{ errors[key] }}</small>
          </label>
        </div>
        <label class="ts-panel ts-why">
          <span><AppIcon name="why" /> WHY · 왜 이렇게 개선했나요? *</span>
          <textarea
            v-model="form.improvementReason"
            required
            rows="4"
            placeholder="기존 방식의 한계와 이 방법을 선택한 이유를 적어 보세요."
            :aria-invalid="!!errors.improvementReason"
            @input="errors.improvementReason = ''"
          ></textarea>
          <small v-if="errors.improvementReason" role="alert">{{ errors.improvementReason }}</small>
        </label>
        <section class="ts-panel ts-fields improvement-effect">
          <label
            >개선 효과
            <textarea
              v-model="form.improvementEffect"
              rows="3"
              placeholder="변경 후 달라진 점이나 확인한 결과를 적어 보세요."
              :aria-invalid="!!errors.improvementEffect"
              @input="errors.improvementEffect = ''"
            ></textarea>
            <small v-if="errors.improvementEffect" role="alert">{{ errors.improvementEffect }}</small>
          </label>
          <button
            class="primary analysis-button"
            type="button"
            :disabled="analysisLoading || saving || loading || !validId(selected)"
            @click="analyzeEffect"
          >
            {{ analysisLoading ? 'AI 분석 중…' : 'AI 개선 효과 분석' }}
          </button>
          <p v-if="analysisLoading" role="status" aria-live="polite">
            연결된 에러와 코드 변경을 분석하고 있습니다. 잠시만 기다려 주세요.
          </p>
          <p v-if="analysisError" role="alert">{{ analysisError }}</p>
          <p v-if="analysisNotice" role="status">{{ analysisNotice }}</p>
          <ImprovementAnalysisPanel
            v-if="analysisResult"
            :analysis="analysisResult"
            :preview="hasNewAnalysis"
            :stale="analysisStale"
          >
            <p v-if="hasNewAnalysis && analysisStale">기록을 저장해도 이 분석 결과는 추가되지 않습니다.</p>
            <button
              v-if="analysisResult.suggestedEffect?.trim()"
              class="ts-btn"
              type="button"
              :disabled="analysisStale || effectAlreadyApplied"
              @click="applySuggestedEffect"
            >
              {{ effectAlreadyApplied ? '이미 반영됨' : '개선 효과에 반영하기' }}
            </button>
            <button v-if="hasNewAnalysis" class="ts-btn" type="button" @click="showStoredAnalysis">
              이번 분석 제외
            </button>
          </ImprovementAnalysisPanel>
          <section class="ts-panel ts-fields">
            <h3>첨부 이미지 <span class="muted">(선택)</span></h3>
            <ImageAttachments
              v-model:existing-images="existingImages"
              v-model:new-files="newImages"
            />
          </section>
          <label class="ts-panel ts-fields">
            기타 메모 <span class="muted">(선택)</span>
            <textarea
              v-model="form.otherMemo"
              rows="4"
              maxlength="5000"
              placeholder="문제 해결 기록에 덧붙일 내용을 입력해 주세요."
              :aria-invalid="!!errors.otherMemo"
              @input="errors.otherMemo = ''"
            ></textarea>
            <small>{{ Array.from(form.otherMemo).length }} / 5,000자</small>
            <small v-if="errors.otherMemo" role="alert">{{ errors.otherMemo }}</small>
          </label>
        </section>
        <p v-if="saveFailure" role="alert">{{ saveFailure }}</p>
        <div class="ts-actions">
          <button class="ts-btn" type="button" @click="router.push(back)">취소</button>
          <button class="primary" type="submit" :disabled="saving || analysisLoading">
            {{ saving ? '저장 중…' : id ? '수정 저장' : '기록 저장' }}
          </button>
        </div>
      </fieldset>
      <p v-if="createdRecord" role="status">
        트러블슈팅 #{{ createdRecord.id }}이 저장되었습니다.
        <RouterLink :to="'/troubleshootings/' + createdRecord.id">저장된 기록 보기</RouterLink>
      </p>
      <div v-if="statusFailure" role="alert">
        {{ statusFailure }}
        <button class="ts-btn" type="button" :disabled="saving" @click="retryStatusChange">
          해결 상태 변경 다시 시도
        </button>
      </div>
    </form>
  </section>
</template>
