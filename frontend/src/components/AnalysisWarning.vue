<script setup>
import AppIcon from './AppIcon.vue'
</script>

<template>
  <div class="analysis-warning" role="status">
    <AppIcon name="warning" />
    <p><slot /></p>
  </div>
</template>

<style scoped>
.analysis-warning {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 12px;
  color: #fde68a;
  background: #382814;
  border: 1px solid #a57124;
  border-radius: 8px;
  line-height: 1.55;
}

.analysis-warning svg {
  flex: none;
  margin-top: 2px;
}

.analysis-warning p {
  min-width: 0;
  margin: 0;
  overflow-wrap: anywhere;
}
</style>
