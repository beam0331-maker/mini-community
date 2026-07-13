<script setup>
import { useRouter } from 'vue-router'
import { authStore } from '../stores/auth'

const router = useRouter()

async function handleLogout() {
  await authStore.logout()
  router.push({ name: 'post-list' })
}
</script>

<template>
  <header class="global-nav">
    <div class="global-nav__inner">
      <RouterLink to="/" class="global-nav__brand">커뮤니티</RouterLink>
      <nav class="global-nav__links">
        <RouterLink to="/">게시글</RouterLink>
        <template v-if="authStore.state.user">
          <RouterLink to="/posts/new">글쓰기</RouterLink>
          <RouterLink to="/my/posts">내가 쓴 글</RouterLink>
          <span>{{ authStore.state.user.nickname }}님</span>
          <button type="button" class="link-btn" @click="handleLogout">로그아웃</button>
        </template>
        <template v-else>
          <RouterLink to="/login">로그인</RouterLink>
          <RouterLink to="/signup">회원가입</RouterLink>
        </template>
      </nav>
    </div>
  </header>
</template>
