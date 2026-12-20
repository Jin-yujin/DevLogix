<script setup>
import { useAuthStore } from '../stores/auth'
const auth = useAuthStore()
</script>

<template>
  <main class="center">
    <strong>404</strong>
    <h1>페이지를 찾을 수 없습니다</h1>
    <RouterLink to="/">{{ auth.isAuthenticated ? '대시보드' : '로그인' }}로 돌아가기</RouterLink>
  </main>
</template>
