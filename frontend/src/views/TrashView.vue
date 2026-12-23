<script setup>
import { computed, onMounted, ref } from 'vue'
import { deleteTrash, listTrash, restoreTrash } from '../api/trash.js'

const labels = { ERROR: '에러 기록', TROUBLESHOOTING: '트러블슈팅' }
const entries = ref([])
const filter = ref('')
const search = ref('')
const loading = ref(true)
const busy = ref(false)
const failure = ref('')
const actionFailure = ref('')
const notice = ref('')
const dialog = ref(null)
const selected = ref(null)
const visible = computed(() => {
  const term = search.value.trim().toLocaleLowerCase()
  const matches = (title) => title.toLocaleLowerCase().includes(term)
  return entries.value.flatMap((entry) => {
    const linked = entry.linkedTroubleshootings ?? []
    const parentMatches = matches(entry.title)
    const matchesLinked = linked.filter((child) => parentMatches || matches(child.title))
    if (filter.value === 'TROUBLESHOOTING' && entry.recordType === 'ERROR')
      return matchesLinked.map((child) => ({
        ...child, recordType: 'TROUBLESHOOTING', parentTitle: entry.title,
      }))
    if ((!filter.value || filter.value === entry.recordType) && (parentMatches || matchesLinked.length))
      return [{ ...entry, linkedCount: linked.length, matchedChildren: matchesLinked }]
    return []
  })
})

function localDate(value) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

async function load() {
  loading.value = true
  failure.value = ''
  try {
    entries.value = await listTrash()
  } catch (error) {
    failure.value = error.message
  } finally {
    loading.value = false
  }
}

async function change(entry, permanent) {
  if (!entry || entry.parentTitle || busy.value) return
  busy.value = true
  actionFailure.value = ''
  notice.value = ''
  try {
    await (permanent ? deleteTrash(entry) : restoreTrash(entry))
    notice.value = permanent ? '기록을 영구 삭제했습니다.' : '기록을 복원했습니다.'
  } catch (error) {
    actionFailure.value = error.message
  } finally {
    await load()
    busy.value = false
  }
}

function confirmDeletion(entry) {
  selected.value = entry
  dialog.value.showModal()
}

function deleteSelected() {
  dialog.value.close()
  return change(selected.value, true)
}

onMounted(load)
</script>

<template>
  <section class="ts">
    <div class="ts-row">
      <div>
        <h2>휴지통</h2>
        <p>삭제한 기록은 7일이 지난 뒤 자동으로 영구 삭제됩니다. 시간은 한국 표준시 기준입니다.</p>
      </div>
      <RouterLink class="ts-btn" to="/mypage">마이페이지</RouterLink>
    </div>
    <div class="filters">
      <label class="filter">
        기록 유형
        <select v-model="filter">
          <option value="">전체</option>
          <option v-for="(label, type) in labels" :key="type" :value="type">{{ label }}</option>
        </select>
      </label>
      <label class="filter">
        검색
        <input v-model="search" type="search" placeholder="기록 제목 검색" />
      </label>
    </div>
    <p v-if="notice" class="page-message success" role="status">{{ notice }}</p>
    <p v-if="actionFailure" class="page-message error" role="alert">{{ actionFailure }}</p>
    <p v-if="loading" role="status">휴지통을 불러오는 중입니다…</p>
    <div v-else-if="failure" class="ts-panel" role="alert">
      <p>{{ failure }}</p>
      <button class="ts-btn" type="button" @click="load">다시 시도</button>
    </div>
    <p v-else-if="!visible.length" class="ts-panel">{{ entries.length ? '조건에 맞는 기록이 없습니다.' : '삭제된 기록이 없습니다.' }}</p>
    <article v-for="entry in loading || failure ? [] : visible" :key="entry.recordType + entry.id" class="ts-panel">
      <div class="ts-row">
        <div class="entry">
          <span class="ts-tag">{{ labels[entry.recordType] }}</span>
          <h3>{{ entry.title }}</h3>
          <p v-if="entry.parentTitle" class="trash-context">
            {{ entry.individuallyDeleted ? '개별 삭제 · 상위 에러도 삭제됨' : '상위 에러 삭제로 이동' }}
            <br />상위 에러 ‘{{ entry.parentTitle }}’를 먼저 복원해 주세요.
          </p>
          <p v-else-if="entry.recordType === 'TROUBLESHOOTING'" class="trash-context">개별 삭제</p>
          <dl>
            <div><dt>삭제일</dt><dd>{{ localDate(entry.deletedAt) }}</dd></div>
            <div><dt>영구 삭제 예정일</dt><dd>{{ localDate(entry.expiresAt) }}</dd></div>
            <div><dt>남은 보관 기간</dt><dd>{{ entry.remainingDays }}일</dd></div>
          </dl>
        </div>
        <div v-if="!entry.parentTitle" class="ts-actions">
          <button class="ts-btn" type="button" :disabled="busy" @click="change(entry, false)">복원</button>
          <button class="ts-btn danger" type="button" :disabled="busy" @click="confirmDeletion(entry)">영구 삭제</button>
        </div>
      </div>
      <div v-if="entry.linkedCount" class="linked-records">
        <h4>연결된 트러블슈팅 {{ entry.linkedCount }}건</h4>
        <p>상위 에러를 복원하면 함께 숨겨진 트러블슈팅이 복원됩니다. 개별 삭제된 기록은 휴지통에 남습니다.</p>
        <ul>
          <li v-for="child in entry.matchedChildren" :key="child.id">
            <strong>{{ child.title }}</strong>
            <span>{{ child.individuallyDeleted ? '개별 삭제 · 상위 에러도 삭제됨' : '상위 에러 삭제로 이동' }}</span>
          </li>
        </ul>
      </div>
    </article>

    <dialog ref="dialog" class="ts-panel" aria-labelledby="trash-delete-title" aria-describedby="trash-delete-note">
      <h3 id="trash-delete-title">기록을 영구 삭제할까요?</h3>
      <p id="trash-delete-note">‘{{ selected?.title }}’ 및 연결된 데이터가 영구 삭제되며 복구할 수 없습니다.</p>
      <form method="dialog" class="ts-actions">
        <button class="ts-btn" autofocus>취소</button>
        <button class="ts-btn danger" type="button" @click="deleteSelected">영구 삭제</button>
      </form>
    </dialog>
  </section>
</template>

<style scoped>
.filters, .filter { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
.filter select { width: auto; }
.filter input { flex: 1; min-width: 10ch; width: min(15rem, 60vw); }
.entry { min-width: 0; overflow-wrap: anywhere; }
.entry h3 { margin: 8px 0; }
dl { display: flex; flex-wrap: wrap; gap: 8px 24px; margin: 0; }
dt { color: var(--muted); font-size: .85rem; }
dd { margin: 0; }
.trash-context { margin: 0 0 8px; color: #fde68a; }
.linked-records { margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--border); }
.linked-records h4, .linked-records p { margin: 0 0 8px; }
.linked-records p, .linked-records span { color: var(--muted); }
.linked-records ul { display: grid; gap: 6px; margin: 0; padding: 0; list-style: none; }
.linked-records li { display: flex; flex-wrap: wrap; gap: 4px 12px; overflow-wrap: anywhere; }
dialog { color: inherit; max-width: min(440px, calc(100% - 32px)); overflow-wrap: anywhere; }
dialog::backdrop { background: rgb(0 0 0 / 65%); }
</style>
