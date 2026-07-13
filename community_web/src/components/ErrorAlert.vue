<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'

// Renders the 2.1 실패 envelope + the 2.5 재시도 안내(retryAfterSeconds)
// convention: 429/423 responses carry a countdown so the UI can disable the
// retry button until it's meaningful to try again.
const props = defineProps({
  message: { type: String, required: true },
  retryAfterSeconds: { type: Number, default: null },
})

const remaining = ref(props.retryAfterSeconds)
let timer = null

function startCountdown() {
  clearInterval(timer)
  if (!remaining.value) return
  timer = setInterval(() => {
    remaining.value = Math.max(0, remaining.value - 1)
    if (remaining.value === 0) clearInterval(timer)
  }, 1000)
}

watch(
  () => props.retryAfterSeconds,
  (val) => {
    remaining.value = val
    startCountdown()
  },
  { immediate: true },
)

onBeforeUnmount(() => clearInterval(timer))

const formatted = computed(() => {
  const s = remaining.value
  if (!s) return null
  const m = Math.floor(s / 60)
  const sec = s % 60
  return m > 0 ? `${m}분 ${sec}초` : `${sec}초`
})

defineExpose({ isWaiting: computed(() => (remaining.value ?? 0) > 0) })
</script>

<template>
  <div class="alert alert-error" role="alert">
    <div>{{ message }}</div>
    <div v-if="formatted" class="alert-error__retry">{{ formatted }} 후 다시 시도할 수 있습니다.</div>
  </div>
</template>
