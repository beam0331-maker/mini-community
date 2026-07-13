<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as api from '../mock/api'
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
    const res = await api.listMyPosts({ page: page.value, size: PAGE_SIZE })
    posts.value = res.data.content
    totalElements.value = res.data.totalElements
  } catch (e) {
    error.value = e
  } finally {
    loading.value = false
  }
}

function onPageChange(p) {
  page.value = p
  router.push({ query: { ...route.query, page: p } })
}

watch(page, load)
onMounted(load)
</script>

<template>
  <section class="sub-nav-frosted">
    <div class="sub-nav-frosted__inner">
      <h1 class="text-tagline">내가 쓴 글</h1>
      <RouterLink to="/posts/new" class="btn btn-primary">글쓰기</RouterLink>
    </div>
  </section>

  <section class="tile tile-light">
    <div class="container">
      <div v-if="loading" class="state-block">
        <span class="spinner" aria-hidden="true"></span>
      </div>

      <div v-else-if="error" class="state-block">
        <ErrorAlert :message="error.message" />
      </div>

      <div v-else-if="posts.length === 0" class="state-block">
        아직 작성한 게시글이 없습니다.
        <div style="margin-top: var(--space-lg)">
          <RouterLink to="/posts/new" class="btn btn-primary">첫 글 작성하기</RouterLink>
        </div>
      </div>

      <template v-else>
        <div class="post-table post-table--compact">
          <div class="post-table__head">
            <span class="post-table__col-title">제목</span>
            <span class="post-table__col-date">등록일</span>
          </div>
          <RouterLink
            v-for="post in posts"
            :key="post.postId"
            :to="{ name: 'post-detail', params: { id: post.postId } }"
            class="post-table__row"
          >
            <span class="post-table__col-title">{{ post.title }}</span>
            <span class="post-table__col-date">{{ formatBoardDate(post.createdAt) }}</span>
          </RouterLink>
        </div>

        <PaginationBar :page="page" :size="PAGE_SIZE" :total-elements="totalElements" @change="onPageChange" />
      </template>
    </div>
  </section>
</template>
