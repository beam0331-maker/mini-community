<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authStore } from '../stores/auth'
import ErrorAlert from '../components/ErrorAlert.vue'

const router = useRouter()

const form = ref({ username: '', password: '', email: '', nickname: '' })
const loading = ref(false)
const error = ref(null)

const fieldErrors = computed(() => {
  const map = {}
  for (const f of error.value?.fields ?? []) map[f.field] = f.reason
  return map
})

const generalMessage = computed(() => {
  if (!error.value) return null
  if (error.value.code === 'VALIDATION_ERROR') return null
  return error.value.message
})

async function onSubmit() {
  error.value = null
  loading.value = true
  try {
    await authStore.signup({ ...form.value })
    router.push({ name: 'login', query: { signedUp: '1', username: form.value.username } })
  } catch (e) {
    error.value = e
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="sub-nav-frosted">
    <div class="sub-nav-frosted__inner">
      <h1 class="text-tagline">회원가입</h1>
    </div>
  </section>

  <section class="tile tile-light">
    <div class="container" style="max-width: 420px">
      <form class="card form-stack" @submit.prevent="onSubmit">
        <ErrorAlert v-if="generalMessage" :message="generalMessage" :retry-after-seconds="error?.retryAfterSeconds" />

        <div class="form-field">
          <label for="username">아이디</label>
          <input
            id="username"
            v-model="form.username"
            class="form-input"
            :class="{ 'is-invalid': fieldErrors.username }"
            type="text"
            autocomplete="username"
            required
          />
          <span v-if="fieldErrors.username" class="field-error">영문/숫자/밑줄 4~50자로 입력해주세요.</span>
          <span v-else class="field-hint">영문, 숫자, 밑줄(_) 4~50자</span>
        </div>

        <div class="form-field">
          <label for="password">비밀번호</label>
          <input
            id="password"
            v-model="form.password"
            class="form-input"
            :class="{ 'is-invalid': fieldErrors.password }"
            type="password"
            autocomplete="new-password"
            required
          />
          <span v-if="fieldErrors.password" class="field-error">영문+숫자 포함 8자 이상으로 입력해주세요.</span>
          <span v-else class="field-hint">영문과 숫자를 포함해 8자 이상</span>
        </div>

        <div class="form-field">
          <label for="email">이메일</label>
          <input
            id="email"
            v-model="form.email"
            class="form-input"
            :class="{ 'is-invalid': fieldErrors.email }"
            type="email"
            autocomplete="email"
            required
          />
          <span v-if="fieldErrors.email" class="field-error">올바른 이메일 형식이 아닙니다.</span>
        </div>

        <div class="form-field">
          <label for="nickname">닉네임</label>
          <input
            id="nickname"
            v-model="form.nickname"
            class="form-input"
            :class="{ 'is-invalid': fieldErrors.nickname }"
            type="text"
            autocomplete="nickname"
            required
          />
          <span v-if="fieldErrors.nickname" class="field-error">닉네임을 입력해주세요. (최대 50자)</span>
        </div>

        <button type="submit" class="btn btn-primary btn-block" :disabled="loading">
          {{ loading ? '가입 처리 중…' : '가입하기' }}
        </button>

        <p class="text-caption" style="text-align: center">
          이미 계정이 있으신가요? <RouterLink to="/login">로그인</RouterLink>
        </p>
      </form>
    </div>
  </section>
</template>
