<script setup>
import { reactive, ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import AppBrand from '../components/AppBrand.vue'
import AppIcon from '../components/AppIcon.vue'
import AuthField from '../components/AuthField.vue'
import StackArt from '../components/StackArt.vue'

const props = defineProps({ signup: Boolean })
const router = useRouter()
const auth = useAuthStore()
const fields = reactive({ email: '', nickname: '', password: '', confirmation: '' })
const errors = ref({})
const failure = ref('')
const registered = !props.signup && router.options.history.state.registered === true
const form = ref(null)

function clearPasswordErrors() {
  errors.value.password = ''
  errors.value.confirmation = ''
}

function validate() {
  const invalid = {}
  const email = fields.email.trim()
  if (!email) invalid.email = '이메일을 입력해 주세요.'
  else if (email.length > 100) invalid.email = '이메일은 100자까지 입력할 수 있습니다.'
  else if (
    !/^[^\s@.]+(?:\.[^\s@.]+)*@[^\s@.]+(?:\.[^\s@.]+)+$/.test(email) ||
    form.value.elements.email.validity.typeMismatch
  )
    invalid.email = '올바른 이메일 형식을 입력해 주세요.'
  if (props.signup) {
    if (!fields.nickname.trim()) invalid.nickname = '닉네임을 입력해 주세요.'
    else if (fields.nickname.length > 50) invalid.nickname = '닉네임은 50자까지 입력할 수 있습니다.'
  }
  if (!fields.password.trim()) invalid.password = '비밀번호를 입력해 주세요.'
  else if (new TextEncoder().encode(fields.password).length > 72)
    invalid.password = '비밀번호는 UTF-8 기준 72바이트까지 입력할 수 있습니다.'
  if (props.signup && (!fields.confirmation || fields.confirmation !== fields.password))
    invalid.confirmation = fields.confirmation
      ? '비밀번호가 일치하지 않습니다.'
      : '비밀번호를 다시 입력해 주세요.'
  return invalid
}

async function submit() {
  if (auth.isLoading) return
  failure.value = ''
  auth.notice = ''
  errors.value = validate()
  if (Object.keys(errors.value).length) {
    await nextTick()
    form.value.querySelector('[aria-invalid="true"]')?.focus()
    return
  }
  const credentials = { email: fields.email.trim(), password: fields.password }
  try {
    if (props.signup) {
      if (await auth.signup({ ...credentials, nickname: fields.nickname.trim() }))
        await router.replace({ path: '/login', state: { registered: true } })
    } else if (await auth.login(credentials)) {
      await router.replace('/dashboard')
    }
  } catch (error) {
    if (error.status === 409) {
      errors.value.email = error.message
      form.value.elements.email.focus()
    } else failure.value = error.message
  }
}
</script>

<template>
  <main class="auth-screen">
    <section class="intro" aria-label="DevLogix 소개">
      <AppBrand />
      <div class="pitch">
        <h1>Don't just fix it.<br /><span>Understand it.</span></h1>
        <p>에러를 기록하고 AI와 함께 원인을 분석해<br />나만의 트러블슈팅 지식을 쌓아보세요.</p>
        <StackArt />
      </div>
    </section>
    <section class="form-area">
      <form ref="form" novalidate @submit.prevent="submit" :aria-busy="auth.isLoading">
        <h2>{{ signup ? '회원가입' : '로그인' }}</h2>
        <p>
          {{
            signup ? 'DevLogix에서 첫 번째 기록을 시작하세요.' : 'DevLogix에 오신 것을 환영합니다.'
          }}
        </p>
        <p v-if="failure || auth.notice" class="notice error" role="alert">
          {{ failure || auth.notice }}
        </p>
        <p v-else-if="registered" class="notice success" role="status">
          회원가입이 완료되었습니다. 로그인해 주세요.
        </p>
        <fieldset :disabled="auth.isLoading">
          <AuthField
            id="email"
            v-model="fields.email"
            label="이메일"
            type="email"
            placeholder="name@example.com"
            autocomplete="username"
            :error="errors.email"
            @input="errors.email = ''"
          />
          <AuthField
            v-if="signup"
            id="nickname"
            v-model="fields.nickname"
            label="닉네임"
            placeholder="사용할 닉네임을 입력하세요"
            autocomplete="nickname"
            :error="errors.nickname"
            @input="errors.nickname = ''"
          />
          <AuthField
            id="password"
            v-model="fields.password"
            label="비밀번호"
            type="password"
            placeholder="비밀번호를 입력하세요"
            :autocomplete="signup ? 'new-password' : 'current-password'"
            :error="errors.password"
            @input="clearPasswordErrors"
          />
          <AuthField
            v-if="signup"
            id="confirmation"
            v-model="fields.confirmation"
            label="비밀번호 확인"
            type="password"
            placeholder="비밀번호를 다시 입력하세요"
            autocomplete="new-password"
            :error="errors.confirmation"
            @input="errors.confirmation = ''"
          />
          <button class="primary" type="submit">
            {{ auth.isLoading ? '처리 중…' : signup ? '회원가입' : '로그인' }}
            <AppIcon v-if="!auth.isLoading" name="arrow" />
          </button>
        </fieldset>
        <div class="switch">
          {{ signup ? '이미 계정이 있으신가요?' : '아직 계정이 없으신가요?' }}
          <RouterLink v-if="!auth.isLoading" :to="signup ? '/login' : '/signup'">{{
            signup ? '로그인' : '회원가입'
          }}</RouterLink>
        </div>
      </form>
    </section>
  </main>
</template>
