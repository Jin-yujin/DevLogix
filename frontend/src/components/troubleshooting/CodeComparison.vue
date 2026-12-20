<script setup>
import { computed, ref } from 'vue'
const props = defineProps({ before: String, after: String })
const feedback = ref(['', ''])
const busy = ref([false, false])

// 두 코드에서 한쪽에만 존재하는 줄을 강조한다. 순서나 반복 횟수는 비교하지 않는다.
const panes = computed(() => {
  const parts = [props.before, props.after].map((value) => value?.split('\n') || [])
  return parts.map((lines, index) => {
    const other = new Set(parts[1 - index])
    return {
      lines,
      changed: new Set(lines.filter((line) => other.size && line.trim() && !other.has(line))),
    }
  })
})
async function copy(index) {
  if (busy.value[index]) return
  busy.value[index] = true
  try {
    await navigator.clipboard.writeText(index ? props.after : props.before)
    feedback.value[index] = '복사 완료'
  } catch {
    feedback.value[index] = '복사 권한을 확인해 주세요.'
  } finally {
    busy.value[index] = false
  }
}
</script>

<template>
  <div class="ts-pair">
    <section v-for="(pane, index) in panes" :key="index" class="ts-panel ts-code">
      <div class="ts-row">
        <h3>{{ index ? 'After · 개선 후' : 'Before · 개선 전' }}</h3>
        <button
          v-if="pane.lines.length"
          class="ts-btn"
          :disabled="busy[index]"
          @click="copy(index)"
        >
          복사
        </button>
      </div>
      <small role="status">{{ feedback[index] }}</small>
      <pre
        v-if="pane.lines.length"
        tabindex="0"
      ><code><span v-for="(line,n) in pane.lines" :key="n" :class="{changed:pane.changed.has(line)}">{{line}}{{n === pane.lines.length-1 ? '' : '\n'}}</span></code></pre>
      <p v-else>등록된 코드가 없습니다.</p>
    </section>
  </div>
</template>
