<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AuthField from '../components/AuthField.vue'
import { changePassword } from '../api/auth.js'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const fields = reactive({ currentPassword: '', newPassword: '', confirmation: '' })
const errors = ref({})
const failure = ref('')
const saving = ref(false)

function validate() {
  const invalid = {}
  if (!fields.currentPassword.trim()) invalid.currentPassword = '현재 비밀번호를 입력해 주세요.'
  if (!fields.newPassword.trim()) invalid.newPassword = '새 비밀번호를 입력해 주세요.'
  else if (new TextEncoder().encode(fields.newPassword).length > 72) {
    invalid.newPassword = '새 비밀번호는 UTF-8 기준 72바이트까지 입력할 수 있습니다.'
  }
  if (!fields.confirmation) invalid.confirmation = '새 비밀번호를 다시 입력해 주세요.'
  else if (fields.confirmation !== fields.newPassword) {
    invalid.confirmation = '새 비밀번호가 일치하지 않습니다.'
  }
  return invalid
}

async function submit() {
  failure.value = ''
  errors.value = validate()
  if (Object.keys(errors.value).length) return

  saving.value = true
  try {
    await changePassword(fields)
    auth.logout('비밀번호가 변경되었습니다. 새 비밀번호로 다시 로그인해 주세요.')
    await router.replace('/login')
  } catch (error) {
    failure.value = error.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="password-page">
    <article class="ts-panel">
      <h2>비밀번호 변경</h2>
      <p class="muted">변경이 완료되면 다시 로그인해야 합니다.</p>
      <p v-if="failure" class="failure" role="alert">{{ failure }}</p>
      <form class="password-form" @submit.prevent="submit" :aria-busy="saving">
        <fieldset :disabled="saving">
          <AuthField
            id="current-password"
            v-model="fields.currentPassword"
            label="현재 비밀번호"
            type="password"
            placeholder="현재 비밀번호를 입력하세요"
            autocomplete="current-password"
            :error="errors.currentPassword"
            @input="errors.currentPassword = ''"
          />
          <AuthField
            id="new-password"
            v-model="fields.newPassword"
            label="새 비밀번호"
            type="password"
            placeholder="새 비밀번호를 입력하세요"
            autocomplete="new-password"
            :error="errors.newPassword"
            @input="errors.newPassword = ''"
          />
          <AuthField
            id="confirmation"
            v-model="fields.confirmation"
            label="새 비밀번호 확인"
            type="password"
            placeholder="새 비밀번호를 다시 입력하세요"
            autocomplete="new-password"
            :error="errors.confirmation"
            @input="errors.confirmation = ''"
          />
          <button class="primary" type="submit" :disabled="saving">
            {{ saving ? '변경 중…' : '비밀번호 변경' }}
          </button>
        </fieldset>
      </form>
    </article>
  </section>
</template>

<style scoped>
.password-page {
  max-width: 720px;
  margin: clamp(20px, 4vw, 48px);
}

.password-form fieldset {
  display: grid;
  gap: 18px;
  margin: 20px 0 0;
  padding: 0;
  border: 0;
}

.password-form :deep(.field) {
  margin: 0;
}

.muted {
  color: var(--muted);
}

.failure {
  color: #fca5a5;
}

@media (max-width: 480px) {
  .password-page {
    margin: 18px;
  }
}
</style>
