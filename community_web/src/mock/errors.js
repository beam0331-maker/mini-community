// Mirrors the {success:false, error:{code,message,...}} envelope from
// 커뮤니티_프로젝트_API_명세서_v3.0.md 2.1/2.2 so components can branch on `code`
// exactly like they would against the real backend.
export class ApiError extends Error {
  constructor(status, code, message, extra = {}) {
    super(message)
    this.status = status
    this.code = code
    this.fields = extra.fields
    this.retryAfterSeconds = extra.retryAfterSeconds
  }
}
