
<script setup>
import { ref } from 'vue'
import api from '@/api/axios'

const result = ref(null)
const loading = ref(false)
const isError = ref(false)

async function testApi(path) {
  loading.value = true
  isError.value = false
  result.value = null

  try {
    const response = await api.get(path)
    result.value = response.data
  } catch (error) {
    isError.value = true
    result.value = error.response?.data || {
      success: false,
      message: '서버 연결 실패',
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="container">
    <h1>DevLogix</h1>
    <p class="subtitle">Don't just fix it. Understand it.</p>

    <span class="version">DEVELOPMENT ENVIRONMENT</span>

    <div class="buttons">
      <button
        :disabled="loading"
        @click="testApi('/test/response')"
      >
        성공 응답 테스트
      </button>

      <button
        class="error-button"
        :disabled="loading"
        @click="testApi('/test/exception')"
      >
        예외 처리 테스트
      </button>
    </div>

    <p v-if="loading">요청 처리 중...</p>

    <pre
      v-if="result !== null"
      :class="{ error: isError }"
    >{{ JSON.stringify(result, null, 2) }}</pre>
  </main>
</template>

<style scoped>
.container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #111827;
  color: #f9fafb;
  font-family: Arial, sans-serif;
  padding: 24px;
}

h1 {
  font-size: 48px;
  color: #8b5cf6;
  margin: 0 0 12px;
}

.subtitle {
  color: #d1d5db;
}

.version {
  font-size: 11px;
  letter-spacing: 2px;
  color: #9ca3af;
  margin-top: 16px;
}

.buttons {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 12px;
  margin-top: 32px;
}

button {
  background: #8b5cf6;
  color: white;
  border: none;
  border-radius: 8px;
  padding: 14px 20px;
  cursor: pointer;
  font-weight: bold;
}

button:disabled {
  opacity: 0.5;
  cursor: wait;
}

.error-button {
  background: #dc2626;
}

pre {
  background: #1f2937;
  color: #34d399;
  padding: 24px;
  border-radius: 12px;
  margin-top: 24px;
  width: min(450px, 100%);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

pre.error {
  color: #f87171;
}
</style>
