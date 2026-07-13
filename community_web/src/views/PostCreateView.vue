<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as api from '../mock/api'
import ErrorAlert from '../components/ErrorAlert.vue'

const router = useRouter()

const title = ref('')
const content = ref('')
const loading = ref(false)
const error = ref(null)

// 2.6 Idempotency-Key: 클라이언트가 요청 1건당 UUID v4를 1회 생성해 전달한다.
// 이 화면에 진입한 뒤 재시도(네트워크 실패, 중복 클릭)에서는 같은 키를 재사용해
// 서버가 중복 게시글 생성을 막을 수 있도록 한다(8.4 멱등성).
const idempotencyKey = crypto.randomUUID()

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
  if (loading.value) return // 클라이언트 측 중복 클릭 방지
  error.value = null
  loading.value = true
  try {
    const res = await api.createPost({ title: title.value, content: content.value }, idempotencyKey)
    router.push({ name: 'post-detail', params: { id: res.data.postId } })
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
      <h1 class="text-tagline">글쓰기</h1>
    </div>
  </section>

  <section class="tile tile-light">
    <div class="container" style="max-width: 720px">
      <form class="card form-stack" @submit.prevent="onSubmit">
        <ErrorAlert v-if="generalMessage" :message="generalMessage" />

        <div class="form-field">
          <label for="title">제목</label>
          <input
            id="title"
            v-model="title"
            class="form-input"
            :class="{ 'is-invalid': fieldErrors.title }"
            type="text"
            maxlength="200"
            required
          />
          <span v-if="fieldErrors.title" class="field-error">제목을 입력해주세요. (최대 200자)</span>
        </div>

        <div class="form-field">
          <label for="content">내용</label>
          <textarea
            id="content"
            v-model="content"
            class="form-input"
            :class="{ 'is-invalid': fieldErrors.content }"
            required
          ></textarea>
          <span v-if="fieldErrors.content" class="field-error">내용을 입력해주세요.</span>
        </div>

        <div style="display: flex; gap: var(--space-sm); justify-content: flex-end">
          <RouterLink to="/" class="btn btn-secondary-pill">취소</RouterLink>
          <button type="submit" class="btn btn-primary" :disabled="loading">
            {{ loading ? '등록 중…' : '등록' }}
          </button>
        </div>
      </form>
    </div>
  </section>
</template>
