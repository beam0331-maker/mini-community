<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authStore } from '../stores/auth'
import ErrorAlert from '../components/ErrorAlert.vue'

const route = useRoute()
const router = useRouter()

const username = ref(typeof route.query.username === 'string' ? route.query.username : '')
const password = ref('')
const loading = ref(false)
const error = ref(null)
const signedUp = route.query.signedUp === '1'

async function onSubmit() {
  error.value = null
  loading.value = true
  try {
    await authStore.login({ username: username.value.trim(), password: password.value })
    router.push(route.query.redirect ?? { name: 'post-list' })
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
      <h1 class="text-tagline">로그인</h1>
    </div>
  </section>

  <section class="tile tile-light">
    <div class="container" style="max-width: 420px">
      <form class="card form-stack" @submit.prevent="onSubmit">
        <div v-if="signedUp && !error" class="alert" style="background-color: #eafaf1; color: var(--color-success)">
          회원가입이 완료되었습니다. 로그인해주세요.
        </div>
        <ErrorAlert v-if="error" :message="error.message" :retry-after-seconds="error.retryAfterSeconds" />

        <div class="form-field">
          <label for="username">아이디</label>
          <input id="username" v-model="username" class="form-input" type="text" autocomplete="username" required />
        </div>

        <div class="form-field">
          <label for="password">비밀번호</label>
          <input
            id="password"
            v-model="password"
            class="form-input"
            type="password"
            autocomplete="current-password"
            required
          />
        </div>

        <button type="submit" class="btn btn-primary btn-block" :disabled="loading">
          {{ loading ? '로그인 중…' : '로그인' }}
        </button>

        <p class="text-caption" style="text-align: center">
          아직 계정이 없으신가요? <RouterLink to="/signup">회원가입</RouterLink>
        </p>

        <p class="text-fine-print" style="text-align: center">
          데모 계정: beam0331 / P@ssw0rd123
        </p>
      </form>
    </div>
  </section>
</template>
