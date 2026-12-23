<script setup>
import { computed, onMounted, ref } from 'vue'
import { getDashboard } from '../api/dashboard.js'
import { useAuthStore } from '../stores/auth'
import { seoulCalendarDate, serviceUseDays } from '../utils/seoulDates.js'

const auth = useAuthStore()
const profile = ref(null)
const stats = ref(null)
const loading = ref(true)
const saving = ref(false)
const failure = ref('')
const notice = ref('')
const nickname = ref('')

const joinedDate = computed(() => seoulCalendarDate(profile.value?.createdAt) || '—')
const serviceDays = computed(() => serviceUseDays(profile.value?.createdAt))

async function load() {
  loading.value = true
  failure.value = ''
  try {
    const [, dashboard] = await Promise.all([auth.fetchUser(), getDashboard(90)])
    profile.value = auth.user
    nickname.value = auth.user?.nickname || ''
    stats.value = dashboard
  } catch (error) {
    failure.value = error.message
  } finally {
    loading.value = false
  }
}

async function saveNickname() {
  failure.value = ''
  notice.value = ''
  const value = nickname.value.trim()
  if (!value || value.length > 50) {
    failure.value = '닉네임은 공백이 아닌 1~50자로 입력해 주세요.'
    return
  }

  saving.value = true
  try {
    profile.value = await auth.updateNickname(value)
    nickname.value = profile.value.nickname
    notice.value = '닉네임을 변경했습니다.'
  } catch (error) {
    failure.value = error.message
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="mypage">
    <div class="page-heading">
      <div>
        <h2>마이페이지</h2>
        <p class="muted">회원 정보와 DevLogix에 쌓인 기록을 확인하세요.</p>
      </div>
      <RouterLink class="ts-btn" to="/trash">휴지통</RouterLink>
    </div>

    <p v-if="loading" role="status">회원 정보를 불러오는 중입니다…</p>
    <div v-else-if="failure && !profile" class="ts-panel" role="alert">
      <p>{{ failure }}</p>
      <button class="ts-btn" type="button" @click="load">다시 시도</button>
    </div>

    <template v-else-if="profile && stats">
      <p v-if="failure" class="page-message error" role="alert">{{ failure }}</p>
      <p v-if="notice" class="page-message success" role="status">{{ notice }}</p>

      <div class="profile-grid">
        <article class="ts-panel profile-summary">
          <span class="profile-avatar">{{ Array.from(profile.nickname || '')[0] }}</span>
          <div>
            <h3>{{ profile.nickname }}</h3>
            <p>{{ profile.email }}</p>
          </div>
          <dl>
            <div><dt>가입일</dt><dd>{{ joinedDate }}</dd></div>
            <div><dt>서비스 이용</dt><dd>{{ serviceDays === null ? '—' : serviceDays + '일' }}</dd></div>
          </dl>
        </article>

        <article class="ts-panel">
          <h3>닉네임 변경</h3>
          <form class="nickname-form" @submit.prevent="saveNickname">
            <label for="profile-nickname">닉네임</label>
            <input
              id="profile-nickname"
              v-model="nickname"
              maxlength="50"
              autocomplete="nickname"
              :disabled="saving"
            />
            <button class="primary" type="submit" :disabled="saving">
              {{ saving ? '저장 중…' : '변경 사항 저장' }}
            </button>
          </form>
          <div class="readonly-field">
            <span>이메일</span>
            <strong>{{ profile.email }}</strong>
            <small>이메일은 로그인 식별자이므로 변경할 수 없습니다.</small>
          </div>
        </article>
      </div>

      <section class="profile-stats" aria-label="전체 기록 통계">
        <article class="ts-panel">
          <span>전체 에러 기록</span><strong>{{ stats.totalErrors }}건</strong>
        </article>
        <article class="ts-panel">
          <span>해결 완료</span><strong>{{ stats.solvedErrors }}건</strong>
        </article>
        <article class="ts-panel">
          <span>트러블슈팅</span><strong>{{ stats.totalTroubleshootings }}건</strong>
        </article>
        <article class="ts-panel">
          <span>즐겨찾기</span><strong>{{ stats.favoriteCount }}건</strong>
        </article>
      </section>
    </template>
  </section>
</template>

<style scoped>
.mypage {
  display: grid;
  gap: 20px;
  margin: clamp(20px, 4vw, 48px);
}

.page-heading,
.profile-summary {
  display: flex;
  align-items: center;
  gap: 16px;
}

.page-heading {
  justify-content: space-between;
}

.page-heading h2,
.profile-summary h3 {
  margin: 0;
}

.muted,
.readonly-field small {
  color: var(--muted);
}

.profile-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.profile-summary {
  flex-wrap: wrap;
}

.profile-summary > div {
  min-width: 0;
}

.profile-summary p {
  margin: 6px 0 0;
  color: var(--muted);
  overflow-wrap: anywhere;
}

.profile-avatar {
  width: 58px;
  height: 58px;
  flex: none;
  display: grid;
  place-items: center;
  border-radius: 50%;
  color: #e1d8ff;
  background: #483677;
  font-size: 24px;
  font-weight: 700;
}

.profile-summary dl {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  width: 100%;
  margin: 12px 0 0;
}

.profile-summary dl > div,
.readonly-field {
  display: grid;
  gap: 6px;
}

.profile-summary dt,
.readonly-field span,
.nickname-form label,
.profile-stats span {
  color: var(--muted);
  font-size: 13px;
}

.profile-summary dd {
  margin: 0;
  font-weight: 600;
}

.nickname-form {
  display: grid;
  gap: 10px;
  margin: 18px 0 24px;
}

.nickname-form input {
  width: 100%;
  min-height: 44px;
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: 8px;
  color: var(--text);
  background: #111827;
}

.nickname-form .primary {
  justify-self: start;
  min-height: 44px;
  height: auto;
  padding: 10px 18px;
  font-size: .95rem;
  line-height: 1.4;
  white-space: nowrap;
}

.readonly-field strong {
  overflow-wrap: anywhere;
}

.profile-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.profile-stats article {
  display: grid;
  gap: 12px;
}

.profile-stats strong {
  color: #c4b5fd;
  font-size: 24px;
}

.page-message {
  margin: 0;
}

.error {
  color: #fca5a5;
}

.success {
  color: #6ee7b7;
}

@media (max-width: 850px) {
  .profile-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .profile-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 480px) {
  .mypage {
    margin: 18px;
  }

  .profile-stats {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
