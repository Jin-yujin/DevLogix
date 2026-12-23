<script setup>
import FavoriteButton from './FavoriteButton.vue'
import { dateText } from './fields'
defineProps({ record: { type: Object, required: true } })
</script>
<template>
  <article class="ts-card ts-panel">
    <RouterLink :to="'/troubleshootings/' + record.id">
      <div class="ts-meta">
        <span class="ts-tag">{{ record.language }}</span
        ><span v-if="record.framework">{{ record.framework }}</span>
        <time :datetime="record.createdAt">{{ dateText(record.createdAt) }}</time>
      </div>
      <h2>{{ record.title }}</h2>
      <p>관련 에러 · {{ record.errorTitle }}</p>
      <div class="ts-preview"><b>WHY</b> {{ record.improvementReason }}</div>
    </RouterLink>
    <FavoriteButton :record="record" />
  </article>
</template>
