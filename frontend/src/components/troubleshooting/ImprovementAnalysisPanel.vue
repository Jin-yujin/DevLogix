<script setup>
import { dateText } from './fields.js'
import { improvementFields } from './improvementAnalysis.js'
import AnalysisWarning from '../AnalysisWarning.vue'

defineProps({
  analysis: { type: Object, required: true },
  preview: { type: Boolean, default: false },
  stale: { type: Boolean, default: false },
})
</script>

<template>
  <section class="ts-panel analysis-result">
    <div>
      <h3>{{ preview ? 'AI 개선 효과 분석 미리보기' : '저장된 AI 개선 효과 분석' }}</h3>
      <p v-if="analysis.analyzedAt || analysis.modelName || preview" class="analysis-meta">
        <span v-if="analysis.analyzedAt">분석 {{ dateText(analysis.analyzedAt) }}</span>
        <span v-if="analysis.modelName">모델 {{ analysis.modelName }}</span>
        <span v-if="preview">저장 전</span>
      </p>
    </div>
    <AnalysisWarning v-if="stale || analysis.stale">
      분석 이후 입력 내용이 변경되었습니다. 최신 분석을 확인하려면 다시 분석해 주세요.
    </AnalysisWarning>
    <dl class="analysis-fields">
      <div v-for="[key, label] in improvementFields" :key="key" :class="{ 'analysis-suggestion': key === 'suggestedEffect' }">
        <dt>{{ label }}</dt>
        <dd>{{ analysis[key] || (key === 'suggestedEffect' ? '추천할 개선 효과가 없습니다.' : '평가할 근거가 부족합니다.') }}</dd>
      </div>
    </dl>
    <div v-if="$slots.default" class="analysis-actions"><slot /></div>
  </section>
</template>

<style scoped>
.analysis-result { display: grid; gap: 12px; min-width: 0; }
.analysis-result h3 { margin: 0; }
.analysis-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  margin: 6px 0 0;
  color: var(--muted);
  font-size: .82rem;
  overflow-wrap: anywhere;
}
.analysis-fields { margin: 0; }
.analysis-fields > div { padding: 10px 0; border-top: 1px solid var(--border); }
.analysis-fields dt { color: #ddd6fe; font-weight: 650; }
.analysis-fields dd {
  margin: 4px 0 0;
  color: var(--text);
  line-height: 1.65;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.analysis-fields > .analysis-suggestion {
  margin-top: 6px;
  padding: 10px 12px;
  background: rgb(139 92 246 / 13%);
  border: 1px solid rgb(167 139 250 / 36%);
  border-radius: 8px;
}
.analysis-actions { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
</style>
