<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { getImageBlob } from '../api/attachments.js'

const props = defineProps({
  existingImages: { type: Array, default: () => [] },
  newFiles: { type: Array, default: () => [] },
  readonly: { type: Boolean, default: false },
})
const emit = defineEmits(['update:existingImages', 'update:newFiles', 'loaded', 'load-error'])

const MAX_IMAGES = 5
const MAX_BYTES = 5 * 1024 * 1024
const existingPreviews = ref([])
const filePreviews = ref([])
const failure = ref('')
const activeImage = ref(null)
let loadVersion = 0

function revoke(previews) {
  for (const preview of previews) URL.revokeObjectURL(preview.url)
}

async function loadExisting() {
  const version = ++loadVersion
  revoke(existingPreviews.value)
  existingPreviews.value = []
  failure.value = ''

  const results = await Promise.allSettled(
    props.existingImages.map(async (image) => ({
      image,
      url: URL.createObjectURL(await getImageBlob(image.id)),
    })),
  )
  const previews = results
    .filter((result) => result.status === 'fulfilled')
    .map((result) => result.value)

  if (version !== loadVersion) {
    revoke(previews)
    return
  }
  existingPreviews.value = previews
  if (results.some((result) => result.status === 'rejected')) {
    failure.value = '일부 첨부 이미지를 불러오지 못했습니다.'
    emit('load-error')
  } else {
    emit('loaded')
  }
}

function loadFiles(files) {
  revoke(filePreviews.value)
  filePreviews.value = files.map((file) => ({
    file,
    url: URL.createObjectURL(file),
  }))
}

watch(
  () => props.existingImages.map((image) => image.id).join(','),
  loadExisting,
  { immediate: true },
)
watch(() => props.newFiles, loadFiles, { immediate: true })

function addFiles(incoming) {
  if (props.readonly) return
  failure.value = ''
  const files = Array.from(incoming)
  const accepted = []

  for (const file of files) {
    const extension = file.name.split('.').pop()?.toLowerCase()
    if (!['jpg', 'jpeg', 'png', 'webp'].includes(extension)) {
      failure.value = 'JPEG, PNG 또는 WebP 이미지 파일만 첨부할 수 있습니다.'
      continue
    }
    if (file.size === 0 || file.size > MAX_BYTES) {
      failure.value = '이미지 한 장은 5MB까지 첨부할 수 있습니다.'
      continue
    }
    accepted.push(file)
  }

  const available = MAX_IMAGES - props.existingImages.length - props.newFiles.length
  if (accepted.length > available) {
    failure.value = '기록당 이미지는 최대 5장까지 첨부할 수 있습니다.'
  }
  const next = [...props.newFiles, ...accepted.slice(0, Math.max(0, available))]
  emit('update:newFiles', next)
}

function handleSelection(event) {
  addFiles(event.target.files || [])
  event.target.value = ''
}

function handleDrop(event) {
  addFiles(event.dataTransfer?.files || [])
}

function handlePaste(event) {
  if (props.readonly) return
  const files = Array.from(event.clipboardData?.items || [])
    .filter((item) => item.kind === 'file' && item.type.startsWith('image/'))
    .map((item) => item.getAsFile())
    .filter(Boolean)
  if (files.length) addFiles(files)
}

function removeExisting(id) {
  emit('update:existingImages', props.existingImages.filter((image) => image.id !== id))
}

function removeNew(file) {
  emit('update:newFiles', props.newFiles.filter((item) => item !== file))
}

function openPreview(preview) {
  activeImage.value = preview
}

function closePreview() {
  activeImage.value = null
}

onMounted(() => document.addEventListener('paste', handlePaste))
onBeforeUnmount(() => {
  document.removeEventListener('paste', handlePaste)
  revoke(existingPreviews.value)
  revoke(filePreviews.value)
})
</script>

<template>
  <section class="image-attachments">
    <div v-if="!readonly" class="image-dropzone" @dragover.prevent @drop.prevent="handleDrop">
      <label class="image-picker">
        <span>이미지 선택</span>
        <input
          type="file"
          accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
          multiple
          @change="handleSelection"
        />
      </label>
      <p>이미지를 여기에 끌어놓거나, 입력 중 Ctrl+V로 붙여넣을 수 있습니다. JPEG, PNG, WebP · 장당 5MB · 최대 5장</p>
    </div>

    <p v-if="failure" class="image-failure" role="alert">{{ failure }}</p>
    <button v-if="failure && existingImages.length" class="image-retry" type="button" @click="loadExisting">
      첨부 이미지 다시 불러오기
    </button>
    <div v-if="existingPreviews.length || filePreviews.length" class="image-grid">
      <article
        v-for="preview in existingPreviews"
        :key="'saved-' + preview.image.id"
        class="image-card"
      >
        <button class="image-preview" type="button" @click="openPreview(preview)">
          <img :src="preview.url" :alt="preview.image.fileName || '첨부 이미지'" />
        </button>
        <div class="image-card-actions">
          <span>{{ (preview.image.sizeBytes / 1024).toFixed(0) }} KB</span>
          <button v-if="!readonly" type="button" @click="removeExisting(preview.image.id)">제거</button>
        </div>
      </article>
      <article v-for="(preview, index) in filePreviews" :key="preview.file.name + preview.file.lastModified + index" class="image-card">
        <button class="image-preview" type="button" @click="openPreview(preview)">
          <img :src="preview.url" :alt="preview.file.name" />
        </button>
        <div class="image-card-actions">
          <span>{{ (preview.file.size / 1024).toFixed(0) }} KB</span>
          <button v-if="!readonly" type="button" @click="removeNew(preview.file)">제거</button>
        </div>
      </article>
    </div>

    <div v-if="activeImage" class="image-lightbox" role="dialog" aria-modal="true" aria-label="첨부 이미지 확대 보기" @click.self="closePreview">
      <button type="button" class="image-lightbox-close" @click="closePreview">닫기</button>
      <img :src="activeImage.url" alt="첨부 이미지 확대 보기" />
    </div>
  </section>
</template>

<style scoped>
.image-attachments {
  display: grid;
  gap: 12px;
  min-width: 0;
}

.image-dropzone {
  display: grid;
  justify-items: start;
  gap: 8px;
  padding: 14px;
  border: 1px dashed var(--border);
  border-radius: 9px;
  color: var(--muted);
}

.image-picker {
  position: relative;
  display: inline-flex;
  padding: 8px 12px;
  border-radius: 7px;
  color: white;
  background: var(--primary, #8b5cf6);
  cursor: pointer;
}

.image-picker input {
  position: absolute;
  inset: 0;
  width: 100%;
  opacity: 0;
  cursor: pointer;
}

.image-dropzone p {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
}

.image-failure {
  margin: 0;
  color: #fca5a5;
}

.image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
  min-width: 0;
}

.image-card {
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: var(--surface, #1f2937);
}

.image-preview {
  display: grid;
  place-items: center;
  width: 100%;
  height: 130px;
  padding: 0;
  border: 0;
  background: #111827;
  cursor: zoom-in;
}

.image-preview img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.image-card-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px;
  color: var(--muted);
  font-size: 12px;
}

.image-card-actions button,
.image-lightbox-close,
.image-retry {
  color: #c4b5fd;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.image-lightbox {
  position: fixed;
  z-index: 1000;
  inset: 0;
  display: grid;
  place-items: center;
  padding: 48px 20px 20px;
  background: #030712ed;
}

.image-lightbox img {
  max-width: min(100%, 1200px);
  max-height: 100%;
  object-fit: contain;
}

.image-lightbox-close {
  position: absolute;
  top: 16px;
  right: 20px;
  color: white;
  font-size: 16px;
}

@media (max-width: 480px) {
  .image-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
