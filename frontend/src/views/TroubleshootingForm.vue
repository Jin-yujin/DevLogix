<script setup>
import { reactive, ref, nextTick, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { textFields, validateRecord } from '../components/troubleshooting/fields'
import {
  createRecord,
  updateRecord,
  getRecord,
  errorOptions,
  recordsForError,
  validId,
} from '../api/troubleshooting'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const selected = ref(route.query.errorId ?? '')
const options = ref([])
const form = reactive({
  title: '',
  ...Object.fromEntries(Object.keys(textFields).map((key) => [key, ''])),
})
const errors = ref({})
const loading = ref(true)
const saving = ref(false)
const failure = ref('')
const saveFailure = ref('')
const editor = ref(null)
const back = id ? '/troubleshootings/' + id : '/troubleshootings'

async function load() {
  loading.value = true
  failure.value = ''
  try {
    if (id) {
      const item = await getRecord(id)
      selected.value = item.errorRecordId
      options.value = [{ id: item.errorRecordId, title: item.errorTitle }]
      for (const key of Object.keys(form)) form[key] = item[key] ?? ''
    } else if (route.query.errorId !== undefined) {
      if (typeof selected.value !== 'string' || !validId(selected.value))
        throw new Error('연결할 에러 번호를 확인해 주세요.')
      const items = await recordsForError(selected.value)
      options.value = [
        { id: selected.value, title: items[0]?.errorTitle || '에러 기록 #' + selected.value },
      ]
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
  }
}
onMounted(load)

async function save() {
  if (saving.value || loading.value) return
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
    const saved = id ? await updateRecord(id, form) : await createRecord(selected.value, form)
    if (editor.value) await router.replace('/troubleshootings/' + saved.id)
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
      <fieldset :disabled="saving">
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
        <label class="ts-panel"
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
        <p v-if="saveFailure" role="alert">{{ saveFailure }}</p>
        <div class="ts-actions">
          <button class="ts-btn" type="button" @click="router.push(back)">취소</button>
          <button class="primary" type="submit">
            {{ saving ? '저장 중…' : id ? '수정 저장' : '기록 저장' }}
          </button>
        </div>
      </fieldset>
    </form>
  </section>
</template>
