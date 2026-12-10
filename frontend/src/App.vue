<script setup>
import { ref } from 'vue'
import api from '@/api/axios'

const result = ref('아직 연결 테스트를 하지 않았습니다.')
const loading = ref(false)

const testConnection = async () => {
  loading.value = true

  try {
    const response = await api.get('/test')
    result.value = response.data
  } catch (error) {
    result.value = '연결 실패: ' + error.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="container">
    <h1>DevLogix</h1>
    <p>Don't just fix it. Understand it.</p>

    <button @click="testConnection" :disabled="loading">
      {{ loading ? '연결 중...' : '서버 연결 테스트' }}
    </button>

    <div class="result">
      {{ result }}
    </div>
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
  color: #ffffff;
}

h1 {
  font-size: 48px;
  color: #8b5cf6;
  margin-bottom: 10px;
}

button {
  margin-top: 30px;
  padding: 12px 24px;
  background: #8b5cf6;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
}

.result {
  margin-top: 24px;
  padding: 20px;
  background: #1f2937;
  border-radius: 8px;
}
</style>