const API_BASE = "http://localhost:8081/api/schedule";

export interface LoginRequest {
  username: string;
  password: string;
  service?: string;
  loginType?: string;
  id?: string;
  code?: string;
}

export interface LoginResult {
  success: boolean;
  tgt: string;
  st: string;
}

export interface ScheduleCourse {
  timeSlot: string;
  courses: { day: string; content: string }[];
}

export interface ScrapeResult {
  schedule: ScheduleCourse[];
  rawHtml: string;
}

/**
 * 登录CAS获取Ticket
 * 返回完整响应，由调用方判断是否成功并决定后续操作
 */
export async function loginToCas(data: LoginRequest): Promise<{ code: number; message: string; data: LoginResult | null }> {
  let response: Response;
  try {
    response = await fetch(`${API_BASE}/login`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });
  } catch (e: any) {
    // 网络不通 / 后端未启动时 fetch 会抛 TypeError
    throw new Error("无法连接到登录服务，请确保 CAS 代理服务器 (cas-server.mjs) 已在 8081 端口启动");
  }
  return await response.json();
}

/**
 * 爬取课表
 */
export async function scrapeSchedule(st: string): Promise<ScheduleCourse[]> {
  const response = await fetch(`${API_BASE}/scrape`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ st }),
  });
  const result = await response.json();
  if (result.code !== 200) {
    throw new Error(result.msg || "爬取课表失败");
  }
  return result.data?.schedule || [];
}

// 本地存储管理
const STORAGE_KEY = "campus_workspace_auth";

export interface StoredAuth {
  username: string;
  password: string;
  tgt: string;
  st: string;
  schedule: ScheduleCourse[];
  savedAt: string;
}

export function saveAuth(data: StoredAuth) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
}

export function getAuth(): StoredAuth | null {
  const raw = localStorage.getItem(STORAGE_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function clearAuth() {
  localStorage.removeItem(STORAGE_KEY);
}

export function isLoggedIn(): boolean {
  const auth = getAuth();
  return auth !== null && !!auth.st;
}
