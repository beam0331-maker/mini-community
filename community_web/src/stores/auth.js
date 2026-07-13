// Thin reactive wrapper around src/mock/api.js's auth endpoints, standing in
// for the real "check GET /api/auth/me on boot" flow described in
// API 명세서 v3.0 2.3 (로그인 상태 확인은 GET /api/auth/me 호출로 판단한다).
import { reactive, readonly } from 'vue'
import * as api from '../mock/api'

const state = reactive({
  user: null, // { userId, username, nickname } | null
  ready: false,
})

let initPromise = null

function init() {
  if (initPromise) return initPromise
  initPromise = (async () => {
    if (api.hasSession()) {
      try {
        const res = await api.me()
        state.user = res.data
      } catch (e) {
        state.user = null
      }
    }
    state.ready = true
  })()
  return initPromise
}

async function login(payload) {
  await api.login(payload)
  const res = await api.me()
  state.user = res.data
}

async function signup(payload) {
  return api.signup(payload)
}

async function logout() {
  await api.logout()
  state.user = null
}

export const authStore = {
  state: readonly(state),
  init,
  login,
  signup,
  logout,
}
