<script setup>
import { ref } from 'vue'
import AppIcon from '../AppIcon.vue'
import { setFavorite } from '../../api/troubleshooting'

const props = defineProps({ disabled: Boolean, record: { type: Object, required: true } })
const emit = defineEmits(['busy'])
const pending = ref(false)
const failure = ref('')

async function change() {
  if (pending.value) return
  pending.value = true
  failure.value = ''
  emit('busy', true)
  try {
    await setFavorite(props.record, !props.record.isFavorite)
  } catch (error) {
    failure.value = error.message
  } finally {
    pending.value = false
    emit('busy', false)
  }
}
</script>

<template>
  <div class="ts-favorite">
    <button
      type="button"
      class="icon-button"
      :aria-pressed="record.isFavorite"
      :aria-label="record.title + ' 즐겨찾기'"
      :title="record.isFavorite ? '즐겨찾기 해제' : '즐겨찾기 등록'"
      :disabled="pending || disabled"
      @click="change"
    >
      <AppIcon name="star" />
    </button>
    <small v-if="failure" role="alert">{{ failure }}</small>
  </div>
</template>
