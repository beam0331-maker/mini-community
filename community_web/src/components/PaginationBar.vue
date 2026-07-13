<script setup>
import { computed } from 'vue'

// offset 방식 페이지네이션 (API 명세서 2.4): 0-based page, size, totalElements
const props = defineProps({
  page: { type: Number, required: true },
  size: { type: Number, required: true },
  totalElements: { type: Number, required: true },
})
const emit = defineEmits(['change'])

const totalPages = computed(() => Math.max(1, Math.ceil(props.totalElements / props.size)))

const pageWindow = computed(() => {
  const total = totalPages.value
  const current = props.page
  const start = Math.max(0, Math.min(current - 2, total - 5))
  const end = Math.min(total, start + 5)
  return Array.from({ length: end - start }, (_, i) => start + i)
})

function go(p) {
  if (p < 0 || p >= totalPages.value || p === props.page) return
  emit('change', p)
}
</script>

<template>
  <nav v-if="totalElements > 0" class="pagination" aria-label="페이지네이션">
    <button type="button" :disabled="page === 0" @click="go(page - 1)" aria-label="이전 페이지">‹</button>
    <button
      v-for="p in pageWindow"
      :key="p"
      type="button"
      :aria-current="p === page"
      @click="go(p)"
    >
      {{ p + 1 }}
    </button>
    <button type="button" :disabled="page >= totalPages - 1" @click="go(page + 1)" aria-label="다음 페이지">›</button>
  </nav>
</template>
