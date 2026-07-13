// In-browser stand-in for the MySQL `users` / `posts` tables described in
// 커뮤니티_프로젝트_개발_가이드_v9.0.md 5장. There is no real backend yet, so this
// module persists to localStorage purely so demo data survives a page reload.
// Passwords are kept in plain text here ONLY because this is a mock store —
// the real API guide (5.1) requires BCrypt hashing server-side.

const STORAGE_KEY = 'community_mock_db_v1'

const SEED_USERS = [
  { id: 1, username: 'beam0331', password: 'P@ssw0rd123', email: 'beam0331@example.com', nickname: '범준', createdAt: '2026-06-01T09:00:00' },
  { id: 2, username: 'yuna_dev', password: 'P@ssw0rd123', email: 'yuna@example.com', nickname: '유나', createdAt: '2026-06-03T10:20:00' },
  { id: 3, username: 'minsoo_k', password: 'P@ssw0rd123', email: 'minsoo@example.com', nickname: '민수', createdAt: '2026-06-05T14:10:00' },
]

const POST_SEED_TITLES = [
  '자취방 김치냉장고 추천 좀 해주세요',
  'k3s 단일 노드로 홈서버 구축 후기',
  '오늘 점심 뭐 드셨나요',
  'ipTime 공유기 포트포워딩 삽질기',
  '개발자 이직 준비 어떻게 하시나요',
  '주말에 다녀온 카페 공유합니다',
  'Vue3 composition API 적응기',
  'MySQL 백업 스케줄링 팁 공유',
  '재택근무 3년차 루틴 공유',
  '요즘 읽고 있는 책 추천',
  'Let\'s Encrypt 인증서 자동 갱신 삽질',
  '자전거 라이딩 코스 추천해주세요',
  'Spring Boot Actuator 헬스체크 설정',
  '고양이 키우시는 분 계신가요',
  '홈랩 구성 사진 공유합니다',
  'JWT 토큰 만료 시간 어떻게 설정하시나요',
  '오늘 날씨 진짜 좋네요',
  'Gateway API vs Ingress 고민중입니다',
  '자바 스터디 같이 하실 분',
  '이번 주 넷플릭스 뭐 보세요',
  '커뮤니티 사이트 사이드 프로젝트 시작했습니다',
  '개발자 키보드 추천 부탁드려요',
  'DB 이중화 없이 운영중이신가요',
  '주말 등산 다녀왔습니다',
  '프론트엔드 상태관리 뭐 쓰세요',
  'Rate Limiting 구현 경험 공유',
  '자바스크립트 비동기 처리 질문',
  '홈카페 원두 추천해주세요',
  'CI/CD 없이 운영하는 분 계신가요',
  '오늘 저녁 뭐 해먹을지 고민중',
  'Docker 이미지 용량 줄이는 팁',
  '반려식물 기르기 시작했어요',
  'REST API 에러 코드 설계 고민',
  '요즘 헬스장 다니시는 분',
  'HTTPS 인증서 갱신 자동화 후기',
  '개발 블로그 운영 노하우 공유',
  '프로젝트 회고 - MVP 출시까지',
  '주말 나들이 다녀오신 분 계신가요',
  'MySQL 인덱스 설계 질문 있습니다',
  '홈 네트워크 구성 조언 부탁드려요',
  '올해 목표 다들 세우셨나요',
  '커피 vs 차 뭐가 더 좋으세요',
]

function buildSeedPosts() {
  const base = new Date('2026-07-01T09:00:00').getTime()
  return POST_SEED_TITLES.map((title, index) => {
    const userId = SEED_USERS[index % SEED_USERS.length].id
    const createdAt = new Date(base + index * 3 * 60 * 60 * 1000).toISOString().slice(0, 19)
    return {
      id: index + 1,
      userId,
      title,
      content: `${title}\n\n내용 예시입니다. 이 게시글은 정적 프런트엔드 데모를 위한 목업 데이터입니다.`,
      createdAt,
      updatedAt: null,
    }
  })
}

function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) return JSON.parse(raw)
  } catch (e) {
    // corrupted storage — fall back to a fresh seed
  }
  return {
    users: SEED_USERS,
    posts: buildSeedPosts(),
    nextUserId: SEED_USERS.length + 1,
    nextPostId: POST_SEED_TITLES.length + 1,
  }
}

const state = loadState()

function persist() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
}

export const db = {
  findUserByUsername(username) {
    return state.users.find((u) => u.username === username)
  },
  findUserByEmail(email) {
    return state.users.find((u) => u.email === email)
  },
  findUserById(id) {
    return state.users.find((u) => u.id === id)
  },
  insertUser(user) {
    const record = { ...user, id: state.nextUserId++ }
    state.users.push(record)
    persist()
    return record
  },
  listPosts() {
    return state.posts
  },
  findPostById(id) {
    return state.posts.find((p) => p.id === id)
  },
  insertPost(post) {
    const record = { ...post, id: state.nextPostId++ }
    state.posts.unshift(record)
    persist()
    return record
  },
  reset() {
    state.users = SEED_USERS
    state.posts = buildSeedPosts()
    state.nextUserId = SEED_USERS.length + 1
    state.nextPostId = POST_SEED_TITLES.length + 1
    persist()
  },
}
