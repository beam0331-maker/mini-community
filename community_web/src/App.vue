<script setup>
import AppHeader from './components/AppHeader.vue'
</script>

<template>
  <AppHeader />
  <main>
    <RouterView />
  </main>
  <footer class="tile tile-parchment" style="padding: var(--space-xl) 0">
    <div class="container text-fine-print">
      커뮤니티 서비스 MVP 데모 · 정적 프런트엔드(Vue.js) · 모든 데이터는 브라우저에 저장되는 목업입니다.
    </div>
  </footer>
</template>
