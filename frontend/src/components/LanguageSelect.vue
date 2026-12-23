<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  modelValue: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
  required: { type: Boolean, default: false },
  placeholder: { type: String, default: '언어 검색 또는 입력' },
  ariaLabel: { type: String, default: '프로그래밍 언어' },
})
const emit = defineEmits(['update:modelValue', 'search', 'select'])

const languages = [
  { name: 'Java', mark: 'J', color: '#f89820' },
  { name: 'Kotlin', mark: 'K', color: '#a97bff' },
  { name: 'JavaScript', mark: 'JS', color: '#e5c400' },
  { name: 'TypeScript', mark: 'TS', color: '#3178c6' },
  { name: 'Python', mark: 'Py', color: '#3776ab' },
  { name: 'C', mark: 'C', color: '#659ad2' },
  { name: 'C++', mark: 'C+', color: '#00599c' },
  { name: 'C#', mark: 'C#', color: '#68217a' },
  { name: 'Go', mark: 'Go', color: '#00add8' },
  { name: 'Rust', mark: 'Rs', color: '#ce422b' },
  { name: 'Swift', mark: 'Sw', color: '#f05138' },
  { name: 'Dart', mark: 'D', color: '#0175c2' },
  { name: 'PHP', mark: 'PHP', color: '#777bb4' },
  { name: 'Ruby', mark: 'Rb', color: '#cc342d' },
  { name: 'SQL', mark: 'DB', color: '#8b5cf6' },
  { name: 'HTML', mark: 'H', color: '#e34f26' },
  { name: 'CSS', mark: 'C', color: '#1572b6' },
  { name: 'Shell', mark: '$', color: '#10b981' },
  { name: '기타', mark: '···', color: '#9ca3af' },
]

const root = ref(null)
const input = ref(null)
const query = ref(props.modelValue)
const open = ref(false)
const activeIndex = ref(0)
const normalized = computed(() => query.value.trim().toLocaleLowerCase())
const options = computed(() => {
  const matches = languages.filter((language) =>
    language.name.toLocaleLowerCase().includes(normalized.value),
  )
  if (
    props.modelValue &&
    !languages.some((language) => language.name === props.modelValue) &&
    props.modelValue.toLocaleLowerCase().includes(normalized.value)
  ) {
    matches.unshift({ name: props.modelValue, mark: '•', color: '#9ca3af', legacy: true })
  }
  return matches
})

watch(
  () => props.modelValue,
  (value) => {
    if (value !== query.value) query.value = value
  },
)

function updateQuery(value) {
  query.value = value
  activeIndex.value = 0
  open.value = true
  emit('update:modelValue', value)
  emit('search', value)
}

function choose(language) {
  query.value = language.name
  emit('update:modelValue', language.name)
  emit('select', language.name)
  open.value = false
  activeIndex.value = 0
}

function keydown(event) {
  if (event.key === 'Escape') {
    open.value = false
    activeIndex.value = 0
    return
  }
  if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
    event.preventDefault()
    open.value = true
    if (options.value.length) {
      const direction = event.key === 'ArrowDown' ? 1 : -1
      activeIndex.value =
        (activeIndex.value + direction + options.value.length) % options.value.length
    }
    return
  }
  if (event.key === 'Enter' && open.value && options.value[activeIndex.value]) {
    event.preventDefault()
    choose(options.value[activeIndex.value])
  }
}

function closeOutside(event) {
  if (!root.value?.contains(event.target)) open.value = false
}

onMounted(() => document.addEventListener('pointerdown', closeOutside))
onBeforeUnmount(() => document.removeEventListener('pointerdown', closeOutside))
</script>

<template>
  <div ref="root" class="language-select">
    <input
      ref="input"
      :value="query"
      type="text"
      role="combobox"
      aria-autocomplete="list"
      :aria-label="ariaLabel"
      :aria-expanded="open"
      aria-controls="language-select-options"
      :placeholder="placeholder"
      :disabled="disabled"
      :required="required"
      maxlength="50"
      autocomplete="off"
      @focus="open = true"
      @input="updateQuery($event.target.value)"
      @keydown="keydown"
    />
    <div
      v-if="open && !disabled"
      id="language-select-options"
      class="language-options"
      role="listbox"
      aria-label="언어 검색 결과"
    >
      <button
        v-for="(language, index) in options"
        :key="language.name"
        type="button"
        role="option"
        :aria-selected="index === activeIndex"
        :class="{ active: index === activeIndex }"
        @mousedown.prevent
        @click="choose(language)"
      >
        <span class="language-mark" :style="{ '--language-color': language.color }">
          {{ language.mark }}
        </span>
        <span>{{ language.name }}</span>
        <small v-if="language.legacy">기존 저장값</small>
      </button>
      <p v-if="!options.length" class="language-empty" role="status">
        일치하는 언어가 없습니다. 입력한 언어를 그대로 사용할 수 있습니다.
      </p>
    </div>
  </div>
</template>

<style scoped>
.language-select {
  position: relative;
  min-width: 0;
  width: 100%;
}

.language-select input {
  width: 100%;
}

.language-options {
  position: absolute;
  z-index: 30;
  top: calc(100% + 6px);
  left: 0;
  right: 0;
  max-height: 270px;
  overflow: auto;
  padding: 6px;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: #1f2937;
  box-shadow: 0 12px 30px #03071288;
}

.language-options button {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 40px;
  padding: 6px 8px;
  color: var(--text);
  text-align: left;
  border: 0;
  border-radius: 6px;
  background: transparent;
  cursor: pointer;
}

.language-options button:hover,
.language-options button.active {
  background: #8b5cf622;
}

.language-mark {
  display: grid;
  place-items: center;
  width: 27px;
  height: 27px;
  flex: 0 0 27px;
  border-radius: 7px;
  color: var(--language-color);
  background: color-mix(in srgb, var(--language-color) 18%, transparent);
  font-size: 10px;
  font-weight: 800;
}

.language-options small {
  margin-left: auto;
  color: var(--muted);
}

.language-empty {
  margin: 0;
  padding: 10px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.5;
}

@media (max-width: 600px) {
  .language-options {
    max-height: min(45vh, 270px);
  }
}
</style>
