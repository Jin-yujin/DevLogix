<script setup>
import { computed, ref, watch } from 'vue'
import RecordCard from '../components/troubleshooting/RecordCard.vue'
import AppIcon from '../components/AppIcon.vue'
import { filterRecords } from '../components/troubleshooting/fields'
import { listRecords } from '../api/troubleshooting'
const props = defineProps({ favorites: Boolean })
const records = ref([])
const search = ref('')
const oldest = ref(false)
const onlyFavorites = ref(false)
const loading = ref(false)
const failure = ref('')
const current = computed(() => records.value.filter((row) => !props.favorites || row.isFavorite))
const visible = computed(() =>
  filterRecords(current.value, search.value, onlyFavorites.value, oldest.value),
)
let version = 0
async function load() {
  const request = ++version
  loading.value = true
  failure.value = ''
  records.value = []
  try {
    const items = await listRecords(props.favorites)
    if (version === request) records.value = items
  } catch (error) {
    if (version === request) failure.value = error.message
  } finally {
    if (version === request) loading.value = false
  }
}
watch(
  () => props.favorites,
  () => {
    search.value = ''
    onlyFavorites.value = false
    oldest.value = false
    load()
  },
  { immediate: true },
)
</script>

<template>
  <section class="ts">
    <div class="ts-row">
      <strong
        >전체 <span class="ts-count">{{ current.length }}</span
        >개</strong
      >
      <RouterLink class="primary" to="/troubleshootings/new">＋ 새 트러블슈팅 작성</RouterLink>
    </div>
    <div class="ts-tools">
      <input
        type="search"
        v-model="search"
        aria-label="트러블슈팅 검색"
        placeholder="제목, 에러, 기술 또는 WHY 미리보기 검색"
      />
      <select v-if="!favorites" v-model="onlyFavorites" aria-label="즐겨찾기 필터">
        <option :value="false">전체 기록</option>
        <option :value="true">즐겨찾기</option>
      </select>
      <select v-model="oldest" aria-label="작성일 정렬">
        <option :value="false">최신순</option>
        <option :value="true">오래된순</option>
      </select>
    </div>
    <p v-if="loading" role="status">기록을 불러오는 중입니다…</p>
    <div v-else-if="failure" role="alert">
      {{ failure }} <button class="ts-btn" @click="load">다시 시도</button>
    </div>
    <div v-else-if="!visible.length" class="ts-empty ts-panel">
      <AppIcon :name="favorites ? 'star' : 'code'" />
      <h2>
        {{
          current.length
            ? '검색 결과가 없습니다'
            : favorites
              ? '즐겨찾기한 기록이 없습니다'
              : '아직 트러블슈팅 기록이 없습니다'
        }}
      </h2>
      <p v-if="current.length">검색어나 필터를 변경해 보세요.</p>
      <RouterLink v-else-if="favorites" to="/troubleshootings"
        >트러블슈팅 목록에서 별표를 눌러 보세요.</RouterLink
      >
      <RouterLink v-else to="/troubleshootings/new"
        >첫 해결 과정과 개선 이유를 기록해 보세요.</RouterLink
      >
    </div>
    <RecordCard v-for="record in visible" :key="record.id" :record="record" />
  </section>
</template>
