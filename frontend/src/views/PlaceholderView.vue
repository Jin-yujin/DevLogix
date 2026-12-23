<script setup>
import AppIcon from '../components/AppIcon.vue'
</script>

<template>
  <section class="placeholder">
    <AppIcon :name="$route.meta.icon" />
    <h2>{{ $route.meta.label }}</h2>
    <p>{{ $route.meta.description }}</p>
  </section>
</template>
