<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as api from '../mock/api'
import { mockFlags } from '../mock/api'
import { authStore } from '../stores/auth'
import PaginationBar from '../components/PaginationBar.vue'
import ErrorAlert from '../components/ErrorAlert.vue'
import { formatBoardDate } from '../utils/format'

const route = useRoute()
const router = useRouter()

const PAGE_SIZE = 10

const posts = ref([])
const page = ref(Number(route.query.page ?? 0))
const totalElements = ref(0)
const loading = ref(true)
const error = ref(null)

async function load() {
  loading.value = true
  error.value = null
  try {
    const res = await api.listPosts({ page: page.value, size: PAGE_SIZE })
    posts.value = res.data.content
    totalElements.value = res.data.totalElements
  } catch (e) {
    error.value = e
    posts.value = []
  } finally {
    loading.value = false
  }
}

function onPageChange(p) {
  page.value = p
  router.push({ query: { ...route.query, page: p } })
}

watch(page, load)
watch(
  () => mockFlags.forcePostsError,
  () => load(),
)
onMounted(load)
</script>

<template>
  <section class="sub-nav-frosted">
    <div class="sub-nav-frosted__inner">
      <h1 class="text-tagline">게시글</h1>
      <RouterLink v-if="authStore.state.user" to="/posts/new" class="btn btn-primary">글쓰기</RouterLink>
      <RouterLink v-else to="/login" class="btn btn-primary">로그인하고 글쓰기</RouterLink>
    </div>
  </section>

  <section class="tile tile-light">
    <div class="container">
      <div v-if="loading" class="state-block">
        <span class="spinner" aria-hidden="true"></span>
        <p>게시글을 불러오는 중입니다…</p>
      </div>

      <div v-else-if="error" class="state-block">
        <ErrorAlert
          :message="error.code === 'SERVICE_UNAVAILABLE'
            ? '일시적으로 게시글을 불러올 수 없습니다. 잠시 후 다시 시도해주세요.'
            : error.message"
        />
        <button type="button" class="btn btn-secondary-pill" style="margin-top: var(--space-lg)" @click="load">
          다시 시도
        </button>
      </div>

      <div v-else-if="posts.length === 0" class="state-block">
        아직 작성된 게시글이 없습니다.
      </div>

      <template v-else>
        <div class="post-table">
          <div class="post-table__head">
            <span class="post-table__col-title">제목</span>
            <span class="post-table__col-author">글쓴이</span>
            <span class="post-table__col-date">등록일</span>
          </div>
          <RouterLink
            v-for="post in posts"
            :key="post.postId"
            :to="{ name: 'post-detail', params: { id: post.postId } }"
            class="post-table__row"
          >
            <span class="post-table__col-title">{{ post.title }}</span>
            <span class="post-table__col-author">{{ post.nickname }}</span>
            <span class="post-table__col-date">{{ formatBoardDate(post.createdAt) }}</span>
          </RouterLink>
        </div>

        <PaginationBar :page="page" :size="PAGE_SIZE" :total-elements="totalElements" @change="onPageChange" />
      </template>

      <label class="dev-toggle" style="margin-top: var(--space-xxl); justify-content: center">
        <input type="checkbox" v-model="mockFlags.forcePostsError" />
        [Dev] 게시글 조회 장애(503) 시뮬레이션 — Graceful Degradation 데모
      </label>
    </div>
  </section>
</template>
