<template>
  <RouterView v-slot="{ Component, route }">
    <component :is="Component" v-if="Component" :key="route.meta.guest ? route.path : 'service'" />
    <main v-else class="center" role="status">로그인 상태를 확인하고 있습니다…</main>
  </RouterView>
</template>
