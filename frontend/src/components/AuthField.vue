<script setup>
import { ref } from 'vue'
import AppIcon from './AppIcon.vue'

defineProps({
  id: { type: String, required: true },
  label: { type: String, required: true },
  placeholder: { type: String, required: true },
  autocomplete: { type: String, required: true },
  type: { type: String, default: 'text' },
  error: String,
})
const model = defineModel({ type: String, required: true })
const visible = ref(false)
</script>

<template>
  <div class="field">
    <label :for="id">{{ label }}</label>
    <div class="control" :class="{ invalid: error }">
      <AppIcon :name="type === 'password' ? 'lock' : type === 'email' ? 'mail' : 'user'" />
      <input
        :id="id"
        v-model="model"
        :name="id"
        :type="visible ? 'text' : type"
        :placeholder="placeholder"
        :autocomplete="autocomplete"
        required
        :aria-invalid="!!error"
        :aria-describedby="error ? id + '-error' : undefined"
      />
      <button
        v-if="type === 'password'"
        type="button"
        class="icon-button"
        :aria-label="label + (visible ? ' 숨기기' : ' 표시')"
        @click="visible = !visible"
      >
        <AppIcon :name="visible ? 'hidden' : 'eye'" />
      </button>
    </div>
    <small v-if="error" :id="id + '-error'" class="error">{{ error }}</small>
  </div>
</template>
