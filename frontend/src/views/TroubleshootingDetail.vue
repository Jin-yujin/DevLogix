<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getRecord, deleteRecord } from '../api/troubleshooting'
import { dateText } from '../components/troubleshooting/fields'
import FavoriteButton from '../components/troubleshooting/FavoriteButton.vue'
import CodeComparison from '../components/troubleshooting/CodeComparison.vue'
import ImprovementAnalysisPanel from '../components/troubleshooting/ImprovementAnalysisPanel.vue'
import AppIcon from '../components/AppIcon.vue'
import ImageAttachments from '../components/ImageAttachments.vue'
import { downloadRecordMarkdown } from '../utils/recordReports.js'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const id = useRoute().params.id
const record = ref(null)
const failure = ref('')
const deleting = ref(false)
const updating = ref(false)
const exporting = ref(false)
const exportFailure = ref('')
async function load() {
  failure.value = ''
  try {
    record.value = await getRecord(id)
  } catch (error) {
    failure.value = error.message
  }
}
onMounted(load)
async function remove() {
  if (
    deleting.value ||
    updating.value ||
    !window.confirm('트러블슈팅을 휴지통으로 이동할까요? 영구 삭제 전에는 복원할 수 있습니다.')
  )
    return
  deleting.value = true
  try {
    await deleteRecord(id)
    if (router.currentRoute.value.path === '/troubleshootings/' + id)
      await router.replace('/troubleshootings')
  } catch (error) {
    failure.value = error.message
  } finally {
    deleting.value = false
  }
}

async function exportMarkdown() {
  if (!record.value || exporting.value) return
  exporting.value = true
  exportFailure.value = ''
  try {
    const current = await getRecord(id)
    await downloadRecordMarkdown('troubleshooting', current, {
      author: auth.user?.nickname || '',
    })
  } catch (error) {
    exportFailure.value = error.message
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <section class="ts">
    <RouterLink to="/troubleshootings">← 목록으로</RouterLink>
    <div v-if="failure" role="alert">
      {{ failure }} <button v-if="!record" class="ts-btn" @click="load">다시 시도</button>
    </div>
    <p v-if="!failure && !record" role="status">기록을 불러오는 중입니다…</p>
    <template v-if="record">
      <div class="ts-row">
        <h2>{{ record.title }}</h2>
        <div class="ts-actions">
          <FavoriteButton :record="record" :disabled="deleting" @busy="updating = $event" />
          <button class="ts-btn" :disabled="exporting" @click="exportMarkdown">
            {{ exporting ? 'Markdown 생성 중…' : 'Markdown 내보내기' }}
          </button>
          <a
            class="ts-btn"
            :href="router.resolve('/reports/troubleshooting/' + record.id).href"
            target="_blank"
            rel="noopener"
          >
            PDF 보고서 (인쇄 / PDF 저장)
          </a>
          <button
            class="ts-btn"
            :disabled="deleting || updating"
            @click="router.push('/troubleshootings/' + id + '/edit')"
          >
            수정
          </button>
          <button class="ts-btn danger" :disabled="deleting || updating" @click="remove">
            {{ deleting ? '삭제 중…' : '삭제' }}
          </button>
        </div>
      </div>
      <p v-if="exportFailure" role="alert">{{ exportFailure }}</p>
      <div class="ts-meta">
        <span class="ts-tag">{{ record.language }}</span
        >{{ record.framework }} · 관련 에러 {{ record.errorTitle }}
      </div>
      <p>작성 {{ dateText(record.createdAt) }} · 수정 {{ dateText(record.updatedAt) }}</p>
      <section class="ts-panel">
        <h3>문제 해결 과정</h3>
        <p class="ts-text">{{ record.resolutionNote || '등록된 해결 과정이 없습니다.' }}</p>
      </section>
      <section v-if="record.images?.length" class="ts-panel">
        <h3>첨부 이미지</h3>
        <ImageAttachments :existing-images="record.images" readonly />
      </section>
      <CodeComparison :before="record.originalCode" :after="record.improvedCode" />
      <section class="ts-panel ts-why">
        <h3><AppIcon name="why" /> WHY · 왜 이렇게 개선했나요?</h3>
        <p class="ts-text">{{ record.improvementReason }}</p>
      </section>
      <section class="ts-panel">
        <h3>개선 효과</h3>
        <p class="ts-text">{{ record.improvementEffect || '등록된 개선 효과가 없습니다.' }}</p>
      </section>
      <ImprovementAnalysisPanel v-if="record.improvementAnalysis" :analysis="record.improvementAnalysis" />
      <section v-if="record.otherMemo?.trim()" class="ts-panel">
        <h3>기타 메모</h3>
        <p class="ts-text">{{ record.otherMemo }}</p>
      </section>
    </template>
  </section>
</template>
