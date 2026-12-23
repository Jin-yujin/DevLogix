
<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import AppIcon from '../components/AppIcon.vue'
import { getDashboard } from '../api/dashboard.js'

const stats = ref(null)
const days = ref(30)
const loading = ref(false)
const failure = ref('')

let version = 0

// 대시보드 통계 조회
async function load() {
  const request = ++version

  loading.value = true
  failure.value = ''
  stats.value = null

  try {
    const result = await getDashboard(days.value)

    if (request === version) {
      stats.value = result
    }
  } catch (error) {
    if (request === version) {
      failure.value = error.message
    }
  } finally {
    if (request === version) {
      loading.value = false
    }
  }
}

// 조회 기간 변경
function changeDays(value) {
  if (days.value === value) return

  days.value = value
  load()
}

// 상단 통계 카드
const cards = computed(() => {
  if (!stats.value) return []

  return [
    {
      label: '전체 에러',
      value: stats.value.totalErrors,
      suffix: '건',
      icon: 'bug',
      color: '#a78bfa',
    },
    {
      label: '해결된 에러',
      value: stats.value.solvedErrors,
      suffix: '건',
      icon: 'check',
      color: '#34d399',
    },
    {
      label: '미해결',
      value: stats.value.unsolvedErrors,
      suffix: '건',
      icon: 'bug',
      color: '#fbbf24',
    },
    {
      label: '해결률',
      value: Number(stats.value.resolutionRate || 0).toFixed(1),
      suffix: '%',
      icon: 'check',
      color: '#34d399',
    },
    {
      label: '트러블슈팅',
      value: stats.value.totalTroubleshootings,
      suffix: '건',
      icon: 'code',
      color: '#60a5fa',
    },
    {
      label: '즐겨찾기',
      value: stats.value.favoriteCount,
      suffix: '건',
      icon: 'star',
      color: '#fbbf24',
    },
    {
      label: '트러블슈팅 작성률',
      value: Number(stats.value.troubleshootingRate || 0).toFixed(1),
      suffix: '%',
      detail: `${formatNumber(stats.value.errorsWithTroubleshooting)} / ${formatNumber(stats.value.totalErrors)} 에러`,
      icon: 'code',
      color: '#60a5fa',
    },
    {
      label: 'AI 분석 활용률',
      value: Number(stats.value.aiAnalysisRate || 0).toFixed(1),
      suffix: '%',
      detail: `${formatNumber(stats.value.errorsWithAiAnalysis)} / ${formatNumber(stats.value.totalErrors)} 에러`,
      icon: 'code',
      color: '#c4b5fd',
    },
  ]
})

// 에러 해결률
const rate = computed(() => {
  return Number(stats.value?.resolutionRate || 0)
})

// 해결률 도넛 차트
const donutStyle = computed(() => {
  if (!stats.value?.totalErrors) {
    return {
      background: '#374151',
    }
  }

  return {
    background: `conic-gradient(
      #10b981 0% ${rate.value}%,
      #f59e0b ${rate.value}% 100%
    )`,
  }
})

// 언어별 차트 최대값
const maxLanguageCount = computed(() => {
  return Math.max(
    1,
    ...(stats.value?.languageStats || [])
      .map((item) => item.count)
  )
})

const maxFrameworkCount = computed(() =>
  Math.max(1, ...(stats.value?.frameworkStats || []).map((item) => item.count)),
)

// 기간별 차트 최대값
const maxDailyCount = computed(() => {
  const max = Math.max(
    1,
    ...(stats.value?.dailyStats || []).map((item, index) =>
      Math.max(item.count, stats.value?.dailyTroubleshootingStats?.[index]?.count || 0),
    ),
  )

  return Math.max(4, Math.ceil(max / 4) * 4)
})

// 조회 기간 내 전체 에러 발생 건수
const periodTotal = computed(() => {
  return (stats.value?.dailyStats || [])
    .reduce((sum, item) => sum + item.count, 0)
})

const periodTroubleshootingTotal = computed(() =>
  (stats.value?.dailyTroubleshootingStats || []).reduce((sum, item) => sum + item.count, 0),
)

function periodChange(change, previous, percent) {
  if (previous === 0) {
    return change === 0 ? '직전 기간 기록 없음' : `+${formatNumber(change)}건 · 직전 기간 기록 없음`
  }
  const sign = change > 0 ? '+' : ''
  return `${sign}${formatNumber(change)}건 (${percent > 0 ? '+' : ''}${percent}%)`
}

function formatNumber(value) {
  return Number(value || 0).toLocaleString('ko-KR')
}

function formatDate(value) {
  return String(value).slice(5, 10).replace('-', '/')
}

onMounted(load)

onBeforeUnmount(() => {
  version++
})
</script>

<template>
  <section class="ts dashboard">

    <!-- 대시보드 상단 -->
    <div class="ts-row">
      <div>
        <h2>개발 에러 및 해결 현황</h2>
        <p class="muted">
          에러 기록을 기반으로 개발 과정과 해결 현황을 확인하세요.
        </p>
      </div>

      <div class="ts-actions">
        <RouterLink class="ts-btn" to="/growth-report">주간 성장 리포트</RouterLink>
        <RouterLink class="primary" to="/errors/new">＋ 에러 등록</RouterLink>
      </div>
    </div>

    <!-- 로딩 -->
    <p v-if="loading" role="status">
      대시보드 데이터를 불러오는 중입니다…
    </p>

    <!-- 데이터 조회 오류 -->
    <div v-else-if="failure" class="ts-panel" role="alert">
      <p>{{ failure }}</p>

      <button class="ts-btn" @click="load">
        다시 시도
      </button>
    </div>

    <template v-else-if="stats">

      <!-- 전체 기록 통계 -->
      <div class="metrics">
        <article
          v-for="card in cards"
          :key="card.label"
          class="ts-panel metric-card"
        >
          <div class="ts-row">
            <span class="metric-label">
              {{ card.label }}
            </span>

            <span :style="{ color: card.color }">
              <AppIcon :name="card.icon" />
            </span>
          </div>

          <div
            class="metric-value"
            :style="{ color: card.color }"
          >
            {{ formatNumber(card.value) }}<small>{{ card.suffix }}</small>
          </div>
          <p v-if="card.detail" class="metric-detail">{{ card.detail }}</p>
        </article>
      </div>

      <!-- 해결률 및 언어별 통계 -->
      <div class="chart-grid">

        <!-- 해결률 도넛 차트 -->
        <article class="ts-panel">
          <h3>에러 해결률</h3>

          <p class="muted">
            전체 에러 기록 기준
          </p>

          <div class="donut-layout">

            <div
              class="donut"
              :style="donutStyle"
              role="img"
              :aria-label="
                '에러 해결률 ' + rate + '%'
              "
            >
              <div class="donut-center">
                <strong>{{ rate.toFixed(1) }}%</strong>
                <small>해결률</small>
              </div>
            </div>

            <div class="legend">
              <div>
                <span class="legend-dot green"></span>
                해결
                <strong>
                  {{ formatNumber(stats.solvedErrors) }}건
                </strong>
              </div>

              <div>
                <span class="legend-dot yellow"></span>
                미해결
                <strong>
                  {{ formatNumber(stats.unsolvedErrors) }}건
                </strong>
              </div>
            </div>

          </div>

          <p v-if="!stats.totalErrors" class="muted">
            아직 집계할 에러 기록이 없습니다.
          </p>
        </article>

        <!-- 언어별 가로 막대 차트 -->
        <article class="ts-panel">
          <h3>언어별 에러 발생 빈도</h3>

          <p class="muted">
            전체 기록 기준
          </p>

          <div
            v-if="stats.languageStats.length"
            class="language-chart"
          >
            <div
              v-for="item in stats.languageStats"
              :key="item.language"
              class="language-row"
            >
              <div class="ts-row">
                <span>{{ item.language }}</span>

                <strong>
                  {{ formatNumber(item.count) }}건
                </strong>
              </div>
              <small class="language-summary">
                해결률 {{ Number(item.resolutionRate || 0).toFixed(1) }}% · 미해결
                {{ formatNumber(item.unsolvedCount) }}건
              </small>

              <div class="bar-track">
                <div
                  class="language-bar"
                  :style="{
                    width:
                      item.count /
                      maxLanguageCount * 100 + '%'
                  }"
                ></div>
              </div>
            </div>
          </div>

          <p v-else class="empty-chart">
            등록된 언어별 에러 기록이 없습니다.
          </p>
        </article>

        <article class="ts-panel">
          <h3>프레임워크별 에러 기록</h3>
          <p class="muted">전체 부모 에러 기록 기준 · 상위 10개</p>
          <div v-if="stats.frameworkStats.length" class="language-chart">
            <div
              v-for="item in stats.frameworkStats"
              :key="item.framework"
              class="language-row"
            >
              <div class="ts-row">
                <span>{{ item.framework }}</span>
                <strong>{{ formatNumber(item.count) }}건</strong>
              </div>
              <div class="bar-track">
                <div
                  class="framework-bar"
                  :style="{ width: item.count / maxFrameworkCount * 100 + '%' }"
                ></div>
              </div>
            </div>
          </div>
          <p v-else class="empty-chart">프레임워크가 입력된 에러가 없습니다.</p>
        </article>
      </div>

      <!-- 기간별 에러 발생 추이 -->
      <article class="ts-panel ts-fields">

        <div class="ts-row">
          <div>
            <h3>기간별 에러 발생 추이</h3>

            <p class="muted">
              최근 {{ days }}일간
              에러 {{ formatNumber(periodTotal) }}건 · 트러블슈팅
              {{ formatNumber(periodTroubleshootingTotal) }}건
            </p>
          </div>

          <div class="period-buttons">
            <button
              v-for="value in [7, 30, 90]"
              :key="value"
              class="ts-btn"
              :class="{ active: days === value }"
              :aria-pressed="days === value"
              @click="changeDays(value)"
            >
              {{ value }}일
            </button>
          </div>
        </div>

        <div class="period-comparison" aria-label="동일 길이 직전 기간과 비교">
          <div>
            <span>에러 기록 변화</span>
            <strong>{{ periodChange(
              stats.periodChanges.errorCountChange,
              stats.periodChanges.previousErrorCount,
              stats.periodChanges.errorChangePercent,
            ) }}</strong>
            <small>
              {{ stats.periodChanges.currentErrorCount }}건 / 직전 {{ stats.periodChanges.previousErrorCount }}건
            </small>
          </div>
          <div>
            <span>트러블슈팅 변화</span>
            <strong>{{ periodChange(
              stats.periodChanges.troubleshootingCountChange,
              stats.periodChanges.previousTroubleshootingCount,
              stats.periodChanges.troubleshootingChangePercent,
            ) }}</strong>
            <small>
              {{ stats.periodChanges.currentTroubleshootingCount }}건 / 직전
              {{ stats.periodChanges.previousTroubleshootingCount }}건
            </small>
          </div>
        </div>

        <div class="trend-legend">
          <span><i class="legend-dot purple"></i> 에러 등록</span>
          <span><i class="legend-dot blue"></i> 트러블슈팅 작성</span>
          <small>{{ stats.periodStart }} ~ {{ stats.periodEnd }}</small>
        </div>

        <div class="trend-layout">

          <!-- Y축 -->
          <div class="y-axis">
            <span>{{ maxDailyCount }}</span>
            <span>{{ maxDailyCount * 0.75 }}</span>
            <span>{{ maxDailyCount * 0.5 }}</span>
            <span>{{ maxDailyCount * 0.25 }}</span>
            <span>0</span>
          </div>

          <!-- 날짜별 막대 -->
          <div class="chart-scroll">
            <div
              class="trend-chart"
              :style="{
                gridTemplateColumns:
                  `repeat(${stats.dailyStats.length}, minmax(12px, 1fr))`
              }"
            >
              <div
                v-for="(item, index) in stats.dailyStats"
                :key="item.date"
                class="trend-column"
              >
                <div class="trend-bar-area" role="img" :aria-label="item.date + ' 에러 ' + item.count + '건, 트러블슈팅 ' + (stats.dailyTroubleshootingStats[index]?.count || 0) + '건'">
                  <div class="trend-bar-pair">
                    <div
                      class="trend-bar error-trend-bar"
                      :style="{ height: item.count / maxDailyCount * 100 + '%' }"
                      :title="item.date + ' 에러: ' + item.count + '건'"
                    ></div>
                    <div
                      class="trend-bar troubleshooting-trend-bar"
                      :style="{ height: (stats.dailyTroubleshootingStats[index]?.count || 0) / maxDailyCount * 100 + '%' }"
                      :title="item.date + ' 트러블슈팅: ' + (stats.dailyTroubleshootingStats[index]?.count || 0) + '건'"
                    ></div>
                  </div>
                </div>

                <span class="date-label">
                  {{
                    index % (
                      days === 7 ? 1 : days === 30 ? 5 : 10
                    ) === 0 ||
                    index === stats.dailyStats.length - 1
                      ? formatDate(item.date)
                      : ''
                  }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <p v-if="periodTotal === 0" class="muted">
          선택한 기간에 발생한 에러가 없습니다.
        </p>

        <!-- 상세 수치 확인 -->
        <details class="data-details">
          <summary>일별 집계 데이터 보기</summary>

          <table>
            <thead>
              <tr>
                <th>날짜</th>
                <th>에러 기록</th>
                <th>트러블슈팅</th>
              </tr>
            </thead>

            <tbody>
              <tr
                v-for="(item, index) in stats.dailyStats"
                :key="item.date"
              >
                <td>{{ item.date }}</td>
                <td>{{ formatNumber(item.count) }}건</td>
                <td>{{ formatNumber(stats.dailyTroubleshootingStats[index]?.count || 0) }}건</td>
              </tr>
            </tbody>
          </table>
        </details>

      </article>

      <div class="dashboard-two-column">
        <article class="ts-panel ts-fields">
          <div class="ts-row">
            <div>
              <h3>해결이 필요한 에러</h3>
              <p class="muted">에러 기록 기준 · 미해결 {{ formatNumber(stats.unsolvedErrors) }}건</p>
            </div>
            <RouterLink class="text-link" to="/errors">전체 보기 →</RouterLink>
          </div>
          <div class="unresolved-columns">
            <section>
              <h4>오래된 미해결</h4>
              <RouterLink
                v-for="item in stats.oldestUnresolvedErrors"
                :key="'old-' + item.id"
                :to="'/errors/' + item.id"
                class="dashboard-list-item"
              >
                <strong>{{ item.title }}</strong>
                <span>{{ item.language }} · {{ formatDate(item.createdAt) }} · {{ item.ageDays }}일 경과</span>
              </RouterLink>
              <p v-if="!stats.oldestUnresolvedErrors.length" class="muted">미해결 에러가 없습니다.</p>
            </section>
            <section>
              <h4>최근 등록된 미해결</h4>
              <RouterLink
                v-for="item in stats.recentUnresolvedErrors"
                :key="'recent-' + item.id"
                :to="'/errors/' + item.id"
                class="dashboard-list-item"
              >
                <strong>{{ item.title }}</strong>
                <span>{{ item.language }} · {{ formatDate(item.createdAt) }} · {{ item.ageDays }}일 경과</span>
              </RouterLink>
              <p v-if="!stats.recentUnresolvedErrors.length" class="muted">미해결 에러가 없습니다.</p>
            </section>
          </div>
        </article>

        <article class="ts-panel ts-fields">
          <h3>개발 지식 축적 현황</h3>
          <p class="muted">
            작성률은 트러블슈팅이 하나 이상 연결된 부모 에러 / 전체 부모 에러 기준입니다.
            AI 활용률도 AI 분석이 하나 이상 있는 부모 에러 / 전체 부모 에러 기준입니다.
          </p>
          <ul v-if="stats.recommendations.length" class="recommendations">
            <li v-for="item in stats.recommendations" :key="item">{{ item }}</li>
          </ul>
          <p v-else class="muted">
            현재 기록에서 추가로 정리할 항목이 없습니다.
          </p>
          <small class="muted">
            AI 분석 후 트러블슈팅이 없는 에러: {{ formatNumber(stats.aiWithoutTroubleshooting) }}건
          </small>
        </article>
      </div>

      <div class="activity-grid">
        <article class="ts-panel ts-fields">
          <h3>최근 에러 기록</h3>
          <RouterLink
            v-for="item in stats.recentErrors"
            :key="item.id"
            :to="'/errors/' + item.id"
            class="dashboard-list-item"
          >
            <strong>{{ item.title }}</strong>
            <span>{{ item.language }} · {{ item.status === 'SOLVED' ? '해결' : '미해결' }} · {{ formatDate(item.createdAt) }}</span>
          </RouterLink>
          <p v-if="!stats.recentErrors.length" class="muted">최근 에러 기록이 없습니다.</p>
        </article>

        <article class="ts-panel ts-fields">
          <h3>최근 트러블슈팅</h3>
          <RouterLink
            v-for="item in stats.recentTroubleshootings"
            :key="item.id"
            :to="'/troubleshootings/' + item.id"
            class="dashboard-list-item"
          >
            <strong>{{ item.title }}</strong>
            <span>에러: {{ item.errorTitle }} · {{ formatDate(item.createdAt) }}</span>
          </RouterLink>
          <p v-if="!stats.recentTroubleshootings.length" class="muted">최근 트러블슈팅이 없습니다.</p>
        </article>

        <article class="ts-panel ts-fields">
          <h3>최근 AI 분석</h3>
          <RouterLink
            v-for="item in stats.recentAiAnalyses"
            :key="item.id"
            :to="'/errors/' + item.errorRecordId"
            class="dashboard-list-item"
          >
            <strong>{{ item.errorTitle }}</strong>
            <span>에러 #{{ item.errorRecordId }} · {{ formatDate(item.createdAt) }}</span>
          </RouterLink>
          <p v-if="!stats.recentAiAnalyses.length" class="muted">저장된 AI 분석이 없습니다.</p>
        </article>
      </div>

      <article class="ts-panel ts-fields">
        <div class="ts-row">
          <div>
            <h3>즐겨찾기 트러블슈팅</h3>
            <p class="muted">바로 열어 다시 활용할 수 있습니다.</p>
          </div>
          <RouterLink class="text-link" to="/favorites">즐겨찾기 전체 보기 →</RouterLink>
        </div>
        <div v-if="stats.favoriteTroubleshootings.length" class="favorite-shortcuts">
          <RouterLink
            v-for="item in stats.favoriteTroubleshootings"
            :key="item.id"
            :to="'/troubleshootings/' + item.id"
            class="ts-btn"
          >
            {{ item.title }} <small>· {{ item.errorTitle }}</small>
          </RouterLink>
        </div>
        <p v-else class="muted">즐겨찾기한 트러블슈팅이 없습니다.</p>
      </article>

      <!-- 에러 기록 이동 -->
      <div class="ts-actions">
        <RouterLink class="ts-btn" to="/errors">
          전체 에러 기록 보기 →
        </RouterLink>
      </div>

    </template>
  </section>
</template>

<style scoped>
.muted {
  color: var(--muted);
  font-size: 14px;
  margin-top: 8px;
  line-height: 1.6;
}

.metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  display: grid;
  gap: 20px;
}

.metric-label {
  color: var(--muted);
  font-size: 14px;
}

.metric-value {
  font-size: clamp(26px, 3vw, 36px);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}

.metric-value small {
  color: var(--muted);
  font-size: 14px;
  font-weight: 400;
}

.metric-detail {
  margin: -12px 0 0;
  color: var(--muted);
  font-size: 12px;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.donut-layout {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 24px;
  padding: 28px 0;
}

.donut {
  width: 180px;
  height: 180px;
  border-radius: 50%;
  display: grid;
  place-items: center;
}

.donut-center {
  width: 145px;
  height: 145px;
  border-radius: 50%;
  background: var(--surface);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.donut-center strong {
  font-size: 30px;
  color: var(--text);
}

.donut-center small {
  color: var(--muted);
}

.legend {
  display: grid;
  gap: 16px;
}

.legend > div {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 14px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.green {
  background: #10b981;
}

.yellow {
  background: #f59e0b;
}

.purple {
  background: #8b5cf6;
}

.blue {
  background: #3b82f6;
}

.period-comparison {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.period-comparison > div {
  display: grid;
  gap: 5px;
  padding: 14px;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: #11182780;
}

.period-comparison span,
.period-comparison small,
.trend-legend small {
  color: var(--muted);
  font-size: 12px;
}

.period-comparison strong {
  color: #c4b5fd;
  overflow-wrap: anywhere;
}

.trend-legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
}

.trend-legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}

.trend-legend small {
  margin-left: auto;
}

.language-chart {
  display: grid;
  gap: 18px;
  margin-top: 24px;
  max-height: 320px;
  overflow-y: auto;
}

.language-row {
  display: grid;
  gap: 8px;
  font-size: 14px;
  overflow-wrap: anywhere;
}

.language-summary {
  color: var(--muted);
  font-size: 12px;
}

.bar-track {
  height: 12px;
  background: #374151;
  border-radius: 6px;
  overflow: hidden;
}

.language-bar {
  background: linear-gradient(
    90deg,
    #7c3aed,
    #a78bfa
  );
  height: 100%;
  border-radius: 6px;
}

.framework-bar {
  height: 100%;
  border-radius: 6px;
  background: linear-gradient(90deg, #2563eb, #60a5fa);
}

.empty-chart {
  color: var(--muted);
  text-align: center;
  padding: 60px 0;
}

.period-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.period-buttons .active {
  background: #8b5cf626;
  border-color: #8b5cf6;
  color: #c4b5fd;
}

.trend-layout {
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr);
  gap: 12px;
  margin: 12px 0;
}

.y-axis {
  height: 200px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  color: var(--muted);
  font-size: 12px;
  text-align: right;
}

.chart-scroll {
  overflow-x: auto;
  padding-bottom: 8px;
}

.trend-chart {
  display: grid;
  align-items: end;
  min-width: 100%;
  gap: 4px;
  background: repeating-linear-gradient(
    to bottom,
    var(--border) 0px,
    var(--border) 1px,
    transparent 1px,
    transparent 50px
  );
  background-size: 100% 200px;
  background-repeat: no-repeat;
}

.trend-column {
  min-width: 0;
}

.trend-bar-area {
  height: 200px;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.trend-bar-pair {
  display: flex;
  align-items: flex-end;
  justify-content: center;
  gap: 2px;
  width: 100%;
  height: 100%;
}

.trend-bar {
  width: 44%;
  max-width: 38px;
  border-radius: 5px 5px 0 0;
}

.error-trend-bar {
  background: linear-gradient(to top, #7c3aed, #a78bfa);
}

.troubleshooting-trend-bar {
  background: linear-gradient(to top, #1d4ed8, #60a5fa);
}

.trend-bar:hover {
  background: #c4b5fd;
}

.date-label {
  display: block;
  height: 24px;
  padding-top: 8px;
  text-align: center;
  white-space: nowrap;
  font-size: 10px;
  color: var(--muted);
}

.data-details summary {
  color: var(--accent);
  cursor: pointer;
  font-size: 14px;
}

.data-details table {
  width: 100%;
  margin-top: 16px;
  border-collapse: collapse;
  font-size: 14px;
}

.data-details th,
.data-details td {
  padding: 10px;
  text-align: left;
  border-bottom: 1px solid var(--border);
}

.dashboard-two-column,
.activity-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.activity-grid {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.unresolved-columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.unresolved-columns h4 {
  margin: 8px 0;
  color: #c4b5fd;
}

.dashboard-list-item {
  display: grid;
  gap: 5px;
  padding: 12px 0;
  border-bottom: 1px solid var(--border);
  color: var(--text);
}

.dashboard-list-item:hover,
.text-link {
  color: #c4b5fd;
}

.dashboard-list-item strong {
  overflow-wrap: anywhere;
}

.dashboard-list-item span,
.favorite-shortcuts small {
  color: var(--muted);
  font-size: 12px;
  line-height: 1.5;
}

.recommendations {
  display: grid;
  gap: 10px;
  margin: 16px 0;
  padding-left: 20px;
  line-height: 1.6;
}

.favorite-shortcuts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

@media (max-width: 1200px) {
  .metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .activity-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .chart-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .dashboard-two-column,
  .activity-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 480px) {
  .metrics {
    gap: 10px;
  }

  .metric-card {
    gap: 14px;
  }

  .metric-value {
    font-size: 26px;
  }

  .unresolved-columns,
  .period-comparison {
    grid-template-columns: minmax(0, 1fr);
  }

  .trend-legend small {
    width: 100%;
    margin-left: 0;
  }
}
</style>
