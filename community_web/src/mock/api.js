// Mock implementation of 커뮤니티_프로젝트_API_명세서_v3.0.md 3장.
// There is no real Spring Boot backend yet — every function here resolves
// with the same {success, data} / paginated envelope the real API will use
// (2.1, 2.4), and rejects with ApiError({status, code, message, ...}) using
// the same codes as 2.2, so views/components can be lifted onto a real
// `fetch('/api/...', { credentials: 'include' })` client later with no
// change to their error-handling branches.
import { reactive } from 'vue'
import { db } from './db'
import { ApiError } from './errors'

const SESSION_KEY = 'community_mock_session_v1'
const LOGIN_LOCK_THRESHOLD = 5
const LOGIN_LOCK_SECONDS = 300
const RATE_LIMIT_WINDOW_MS = 60_000
const RATE_LIMIT_MAX = 5
const IDEMPOTENCY_TTL_MS = 24 * 60 * 60 * 1000

// Dev-only affordance so the post-list view can demonstrate the Graceful
// Degradation fallback UI required by 개발 가이드 8.3 without a real DB outage.
export const mockFlags = reactive({
  forcePostsError: false,
})

function delay(ms = 350 + Math.random() * 250) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function readSession() {
  const raw = sessionStorage.getItem(SESSION_KEY)
  return raw ? JSON.parse(raw) : null
}

function writeSession(userId) {
  sessionStorage.setItem(SESSION_KEY, JSON.stringify({ userId }))
}

function clearSessionStorage() {
  sessionStorage.removeItem(SESSION_KEY)
}

function requireSessionUser() {
  const session = readSession()
  if (!session) throw new ApiError(401, 'UNAUTHENTICATED', '로그인이 필요합니다.')
  const user = db.findUserById(session.userId)
  if (!user) {
    clearSessionStorage()
    throw new ApiError(401, 'UNAUTHENTICATED', '로그인이 필요합니다.')
  }
  return user
}

// --- Rate limiting (9.2): IP/계정 기준을 이 데모에서는 액션 단위 롤링 윈도우로 단순화 ---
const rateBuckets = new Map()
function checkRateLimit(bucketKey) {
  const now = Date.now()
  const bucket = rateBuckets.get(bucketKey) ?? []
  const recent = bucket.filter((t) => now - t < RATE_LIMIT_WINDOW_MS)
  recent.push(now)
  rateBuckets.set(bucketKey, recent)
  if (recent.length > RATE_LIMIT_MAX) {
    throw new ApiError(429, 'TOO_MANY_REQUESTS', '요청이 너무 많습니다. 잠시 후 다시 시도해주세요.', {
      retryAfterSeconds: 60,
    })
  }
}

// --- Login failure tracking -> 423 ACCOUNT_LOCKED (9.2) ---
const loginFailures = new Map() // username -> { count, lockedUntil }

function getLoginState(username) {
  return loginFailures.get(username) ?? { count: 0, lockedUntil: null }
}

// --- Idempotency-Key handling (2.6 / 8.4) ---
const idempotencyStore = new Map() // key -> { bodyHash, response, expiresAt }

function hashBody(body) {
  return JSON.stringify(body)
}

// ---------------- Validation ----------------
function fieldError(field, reason) {
  return { field, reason }
}

function validateSignup({ username, password, email, nickname }) {
  const fields = []
  if (!username || username.trim().length < 4 || username.trim().length > 50) {
    fields.push(fieldError('username', 'must be between 4 and 50 characters'))
  } else if (!/^[a-zA-Z0-9_]+$/.test(username)) {
    fields.push(fieldError('username', 'must contain only letters, numbers, underscore'))
  }
  if (!password || password.length < 8 || !/[A-Za-z]/.test(password) || !/[0-9]/.test(password)) {
    fields.push(fieldError('password', 'must be at least 8 characters and include letters and numbers'))
  }
  if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    fields.push(fieldError('email', 'must be a valid email address'))
  }
  if (!nickname || !nickname.trim() || nickname.trim().length > 50) {
    fields.push(fieldError('nickname', 'must not be blank'))
  }
  return fields
}

function validatePost({ title, content }) {
  const fields = []
  if (!title || !title.trim()) {
    fields.push(fieldError('title', 'must not be blank'))
  } else if (title.length > 200) {
    fields.push(fieldError('title', 'must be at most 200 characters'))
  }
  if (!content || !content.trim()) {
    fields.push(fieldError('content', 'must not be blank'))
  }
  return fields
}

function paginate(items, page, size) {
  const start = page * size
  return {
    content: items.slice(start, start + size),
    page,
    size,
    totalElements: items.length,
  }
}

// ---------------- 3.1 인증 ----------------

export async function signup({ username, password, email, nickname }) {
  await delay()
  checkRateLimit('signup')

  const fields = validateSignup({ username, password, email, nickname })
  if (fields.length > 0) {
    throw new ApiError(400, 'VALIDATION_ERROR', '입력값이 올바르지 않습니다.', { fields })
  }
  if (db.findUserByUsername(username)) {
    throw new ApiError(409, 'DUPLICATE', '이미 사용 중인 아이디입니다.')
  }
  if (db.findUserByEmail(email)) {
    throw new ApiError(409, 'DUPLICATE', '이미 사용 중인 이메일입니다.')
  }

  const user = db.insertUser({ username, password, email, nickname, createdAt: new Date().toISOString() })
  return { success: true, data: { userId: user.id, username: user.username, nickname: user.nickname } }
}

export async function login({ username, password }) {
  await delay()
  checkRateLimit('login')

  const loginState = getLoginState(username)
  if (loginState.lockedUntil && loginState.lockedUntil > Date.now()) {
    const retryAfterSeconds = Math.ceil((loginState.lockedUntil - Date.now()) / 1000)
    throw new ApiError(423, 'ACCOUNT_LOCKED', '로그인 실패 횟수를 초과하여 계정이 잠겼습니다.', {
      retryAfterSeconds,
    })
  }

  const user = db.findUserByUsername(username)
  if (!user || user.password !== password) {
    const nextCount = loginState.count + 1
    if (nextCount >= LOGIN_LOCK_THRESHOLD) {
      loginFailures.set(username, { count: 0, lockedUntil: Date.now() + LOGIN_LOCK_SECONDS * 1000 })
      throw new ApiError(423, 'ACCOUNT_LOCKED', '로그인 실패 횟수를 초과하여 계정이 잠겼습니다.', {
        retryAfterSeconds: LOGIN_LOCK_SECONDS,
      })
    }
    loginFailures.set(username, { count: nextCount, lockedUntil: null })
    throw new ApiError(401, 'INVALID_CREDENTIALS', '아이디 또는 비밀번호가 일치하지 않습니다.')
  }

  loginFailures.delete(username)
  writeSession(user.id)
  return { success: true, data: { userId: user.id, nickname: user.nickname } }
}

export async function logout() {
  await delay(150)
  clearSessionStorage()
}

export async function me() {
  await delay(150)
  const user = requireSessionUser()
  return { success: true, data: { userId: user.id, username: user.username, nickname: user.nickname } }
}

// ---------------- 3.2 게시판 ----------------

export async function listPosts({ page = 0, size = 20 } = {}) {
  await delay()
  if (mockFlags.forcePostsError) {
    throw new ApiError(503, 'SERVICE_UNAVAILABLE', '일시적으로 게시글을 불러올 수 없습니다.')
  }
  const sorted = [...db.listPosts()].sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
  const withAuthor = sorted.map((p) => ({
    postId: p.id,
    title: p.title,
    nickname: db.findUserById(p.userId)?.nickname ?? '알 수 없음',
    createdAt: p.createdAt,
  }))
  return { success: true, data: paginate(withAuthor, page, size) }
}

export async function getPost(postId) {
  await delay()
  const post = db.findPostById(Number(postId))
  if (!post) {
    throw new ApiError(404, 'RESOURCE_NOT_FOUND', '게시글을 찾을 수 없습니다.')
  }
  const author = db.findUserById(post.userId)
  return {
    success: true,
    data: {
      postId: post.id,
      title: post.title,
      content: post.content,
      nickname: author?.nickname ?? '알 수 없음',
      createdAt: post.createdAt,
      updatedAt: post.updatedAt,
    },
  }
}

export async function createPost({ title, content }, idempotencyKey) {
  await delay()
  const user = requireSessionUser()

  if (!idempotencyKey) {
    throw new ApiError(400, 'VALIDATION_ERROR', 'Idempotency-Key 헤더가 필요합니다.')
  }

  const bodyHash = hashBody({ title, content })
  const existing = idempotencyStore.get(idempotencyKey)
  if (existing && existing.expiresAt > Date.now()) {
    if (existing.bodyHash === bodyHash) {
      return existing.response
    }
    throw new ApiError(409, 'DUPLICATE_REQUEST', '동일한 Idempotency-Key로 다른 요청 본문이 재사용되었습니다.')
  }

  const fields = validatePost({ title, content })
  if (fields.length > 0) {
    throw new ApiError(400, 'VALIDATION_ERROR', '입력값이 올바르지 않습니다.', { fields })
  }

  const post = db.insertPost({
    userId: user.id,
    title: title.trim(),
    content,
    createdAt: new Date().toISOString(),
    updatedAt: null,
  })

  const response = { success: true, data: { postId: post.id } }
  idempotencyStore.set(idempotencyKey, { bodyHash, response, expiresAt: Date.now() + IDEMPOTENCY_TTL_MS })
  return response
}

export async function listMyPosts({ page = 0, size = 20 } = {}) {
  await delay()
  const user = requireSessionUser()
  const mine = db
    .listPosts()
    .filter((p) => p.userId === user.id)
    .sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
    .map((p) => ({ postId: p.id, title: p.title, createdAt: p.createdAt }))
  return { success: true, data: paginate(mine, page, size) }
}

export function hasSession() {
  return readSession() !== null
}
