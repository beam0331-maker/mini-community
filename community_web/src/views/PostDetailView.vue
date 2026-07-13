<script setup>
import { onMounted, ref, watch } from 'vue'
import * as api from '../mock/api'
import { formatDateTime } from '../utils/format'

const props = defineProps({ id: { type: [String, Number], required: true } })

const post = ref(null)
const loading = ref(true)
const error = ref(null)

async function load() {
  loading.value = true
  error.value = null
  post.value = null
  try {
    const res = await api.getPost(props.id)
    post.value = res.data
  } catch (e) {
    error.value = e
  } finally {
    loading.value = false
  }
}

watch(() => props.id, load)
onMounted(load)
</script>

<template>
  <section class="sub-nav-frosted">
    <div class="sub-nav-frosted__inner">
      <RouterLink to="/" class="link-btn">‹ 목록으로</RouterLink>
    </div>
  </section>

  <section class="tile tile-light">
    <div class="container" style="max-width: 720px">
      <div v-if="loading" class="state-block">
        <span class="spinner" aria-hidden="true"></span>
        <p>불러오는 중입니다…</p>
      </div>

      <div v-else-if="error" class="state-block">
        <p>{{ error.code === 'RESOURCE_NOT_FOUND' ? '게시글을 찾을 수 없습니다.' : error.message }}</p>
        <RouterLink to="/" class="btn btn-secondary-pill" style="margin-top: var(--space-lg)">
          목록으로 돌아가기
        </RouterLink>
      </div>

      <article v-else>
        <h1 class="text-display-md" style="margin-bottom: var(--space-sm)">{{ post.title }}</h1>
        <div class="meta-row" style="margin-bottom: var(--space-xl)">
          <span class="avatar-pill">{{ post.nickname.slice(0, 1) }}</span>
          <span>{{ post.nickname }}</span>
          <span>·</span>
          <span>{{ formatDateTime(post.createdAt) }}</span>
          <span v-if="post.updatedAt">(수정됨 {{ formatDateTime(post.updatedAt) }})</span>
        </div>
        <div style="white-space: pre-wrap; line-height: 1.7">{{ post.content }}</div>
      </article>
    </div>
  </section>
</template>
