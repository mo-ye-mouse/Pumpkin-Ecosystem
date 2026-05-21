import { ref, computed } from "vue";

const API_BASE = "http://localhost:8080";

export { API_BASE };

// ---- Auth State ----

const WEB_STORAGE_KEY = "campus_web_auth";

export interface WebAuth {
  token: string;
  userId: number;
  username: string;
  email: string;
}

export interface StoredWebAuth extends WebAuth {
  savedAt: string;
}

function loadWebAuth(): StoredWebAuth | null {
  try {
    const raw = localStorage.getItem(WEB_STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

const _webAuth = ref<StoredWebAuth | null>(loadWebAuth());

export const webAuth = computed(() => _webAuth.value);

export const isWebLoggedIn = computed(() => !!_webAuth.value?.token);

export function saveWebAuth(data: WebAuth) {
  const stored: StoredWebAuth = { ...data, savedAt: new Date().toISOString() };
  localStorage.setItem(WEB_STORAGE_KEY, JSON.stringify(stored));
  _webAuth.value = stored;
}

export function clearWebAuth() {
  localStorage.removeItem(WEB_STORAGE_KEY);
  _webAuth.value = null;
}

// ---- API Helpers ----

function getAuthHeaders(): Record<string, string> {
  const headers: Record<string, string> = { "Content-Type": "application/json" };
  if (_webAuth.value?.token) {
    headers["Authorization"] = `Bearer ${_webAuth.value.token}`;
  }
  return headers;
}

async function apiCall<T>(
  method: string,
  path: string,
  body?: any,
  isFormData = false
): Promise<{ code: number; message: string; data: T }> {
  const url = `${API_BASE}${path}`;
  const options: RequestInit = {
    method,
    headers: isFormData ? { Authorization: getAuthHeaders()["Authorization"] || "" } : getAuthHeaders(),
  };
  if (body && !isFormData) {
    options.body = JSON.stringify(body);
  } else if (body && isFormData) {
    options.body = body;
  }
  // Remove empty Authorization header
  if (!options.headers || (options.headers as Record<string, string>)["Authorization"] === "") {
    const h = options.headers as Record<string, string>;
    delete h?.Authorization;
  }
  const resp = await fetch(url, options);
  return resp.json();
}

// ---- Auth APIs ----

export async function webLogin(username: string, password: string): Promise<{ token: string; userId: number; username: string }> {
  const result = await apiCall<any>("POST", "/api/user/login", { username, password });
  if (result.code !== 200) {
    throw new Error(result.message || "登录失败");
  }
  // Backend returns data as a JSON string — parse it
  let parsed: any;
  try {
    parsed = typeof result.data === "string" ? JSON.parse(result.data) : result.data;
  } catch {
    throw new Error(result.message || "登录响应解析失败");
  }
  if (parsed?.status === "error") {
    throw new Error(parsed.message || "账号或密码错误");
  }
  return {
    token: parsed.token,
    userId: parsed.userId,
    username: parsed.username || username,
  };
}

export async function sendVerificationCode(email: string): Promise<void> {
  const result = await apiCall("POST", "/api/user/register/send", { email });
  if (result.code !== 200) {
    throw new Error(result.message || "发送验证码失败");
  }
}

export async function registerUser(email: string, password: string, code: string, nickName: string): Promise<void> {
  const result = await apiCall("POST", "/api/user/register/verify", { email, password, code, nickName });
  if (result.code !== 200) {
    throw new Error(result.message || "注册失败");
  }
}

// ---- File APIs ----

export interface FileItem {
  fileId: number;
  userId: number;
  folderId: number;
  fileName: string;
  fileSize: number;
  fileMd5: string;
  filePath: string;
  fileType: string;
  status: number;
  createTime: string;
  updateTime: string;
}

export interface FolderItem {
  folderId: number;
  folderName: string;
  parentId: number;
  userId: number;
  createTime: string;
}

export interface SpaceInfo {
  totalSpace: number;
  usedSpace: number;
  remainingSpace: number;
}

export async function getAllFiles(): Promise<FileItem[]> {
  const result = await apiCall<FileItem[]>("GET", "/api/files/all");
  if (result.code !== 200) throw new Error(result.message || "获取文件列表失败");
  return result.data || [];
}

export async function getFilesByFolder(folderId: number): Promise<FileItem[]> {
  const result = await apiCall<FileItem[]>("GET", `/api/files/folder/${folderId}`);
  if (result.code !== 200) throw new Error(result.message || "获取文件列表失败");
  return result.data || [];
}

export async function deleteFile(fileId: number): Promise<void> {
  const result = await apiCall("DELETE", `/api/files/delete/${fileId}`);
  if (result.code !== 200) throw new Error(result.message || "删除文件失败");
}

export async function getAllFolders(): Promise<FolderItem[]> {
  const result = await apiCall<FolderItem[]>("GET", "/api/folders/all");
  if (result.code !== 200) throw new Error(result.message || "获取文件夹失败");
  return result.data || [];
}

export async function createFolder(folderName: string, parentId = 0): Promise<void> {
  const result = await apiCall("POST", "/api/folders/create", { folderName, parentId });
  if (result.code !== 201 && result.code !== 200) throw new Error(result.message || "创建文件夹失败");
}

export async function deleteFolder(folderId: number): Promise<void> {
  const result = await apiCall("DELETE", `/api/folders/delete/${folderId}`);
  if (result.code !== 200) throw new Error(result.message || "删除文件夹失败");
}

export async function getUserSpace(): Promise<SpaceInfo> {
  const result = await apiCall<SpaceInfo>("GET", "/api/user/space");
  if (result.code !== 200) throw new Error(result.message || "获取空间信息失败");
  return result.data || { totalSpace: 0, usedSpace: 0, remainingSpace: 0 };
}

export async function getUserInfo(): Promise<{ email: string; nickName: string; avatar: string }> {
  const result = await apiCall<any>("GET", "/api/user/info");
  if (result.code !== 200) throw new Error(result.message || "获取用户信息失败");
  return result.data;
}

export function getDownloadUrl(fileId: number): string {
  return `${API_BASE}/api/files/${fileId}/download`;
}

export function getPreviewUrl(fileId: number): string {
  return `${API_BASE}/api/files/${fileId}/preview`;
}

export async function getFileContent(fileId: number): Promise<string> {
  const token = _webAuth.value?.token;
  const headers: Record<string, string> = {};
  if (token) headers["Authorization"] = `Bearer ${token}`;
  const resp = await fetch(getPreviewUrl(fileId), { headers });
  if (!resp.ok) throw new Error("获取文件内容失败");
  return resp.text();
}

// ---- Share APIs ----

export interface ShareItem {
  shareId: number;
  shareCode: string;
  fileId: number;
  shareType: number;
  userId: number;
  expireTime: string;
  createTime: string;
  fileName?: string;
  fileSize?: number;
}

export async function createShare(shareId: number, shareType: number = 1, expireDays: number | null = null): Promise<void> {
  const body: any = { shareId, shareType };
  if (expireDays) body.expireDays = expireDays;
  const result = await apiCall("POST", "/api/shares/create", body);
  if (result.code !== 200) throw new Error(result.message || "创建分享失败");
}

export async function getUserShares(): Promise<ShareItem[]> {
  const result = await apiCall<ShareItem[]>("GET", "/api/shares/my");
  if (result.code !== 200) throw new Error(result.message || "获取分享列表失败");
  return result.data || [];
}

export async function cancelShare(shareId: number): Promise<void> {
  const result = await apiCall("POST", `/api/shares/cancel/${shareId}`);
  if (result.code !== 200) throw new Error(result.message || "取消分享失败");
}

export async function getShareByCode(shareCode: string): Promise<any> {
  const result = await apiCall<any>("GET", `/api/shares/code/${shareCode}`);
  if (result.code !== 200) throw new Error(result.message || "查询分享失败");
  return result.data;
}

export async function saveShareToDisk(shareCode: string, folderId?: number): Promise<void> {
  const result = await apiCall("POST", `/api/shares/save/${shareCode}`, folderId ? { folderId } : {});
  if (result.code !== 200) throw new Error(result.message || "保存失败");
}

// ---- Recycle APIs ----

export interface RecycleItem {
  fileId: number;
  fileName: string;
  fileSize: number;
  fileType: string;
  deleteTime: string;
}

export async function getRecycleList(): Promise<RecycleItem[]> {
  const result = await apiCall<RecycleItem[]>("GET", "/api/recycle/list");
  if (result.code !== 200) throw new Error(result.message || "获取回收站列表失败");
  return result.data || [];
}

export async function restoreFile(fileId: number): Promise<void> {
  const result = await apiCall("POST", `/api/recycle/restore/${fileId}`);
  if (result.code !== 200) throw new Error(result.message || "恢复文件失败");
}

export async function deleteFromRecycle(fileId: number): Promise<void> {
  const result = await apiCall("DELETE", `/api/recycle/delete/${fileId}`);
  if (result.code !== 200) throw new Error(result.message || "彻底删除失败");
}

// ---- Upload APIs ----

export interface UploadCheckResult {
  canUpload: boolean;
  canFastUpload: boolean;
  uploadedChunks: number[];
  fileInfo?: FileItem;
}

export async function checkFileUpload(params: { fileMd5: string; fileName: string; fileSize: number; fileType: string; folderId: number; userId: number }): Promise<UploadCheckResult> {
  const result = await apiCall<UploadCheckResult>("POST", "/api/files/check", params);
  if (result.code !== 200) throw new Error(result.message || "检查文件失败");
  return result.data || { canUpload: true, canFastUpload: false, uploadedChunks: [] };
}

export async function fastUpload(params: any): Promise<void> {
  const result = await apiCall("POST", "/api/files/fast-upload", params);
  if (result.code !== 200) throw new Error(result.message || "秒传失败");
}

export async function uploadChunk(chunk: Blob, fileMd5: string, chunkIndex: number, chunkSize: number): Promise<void> {
  const formData = new FormData();
  formData.append("file", chunk);
  formData.append("fileMd5", fileMd5);
  formData.append("chunkIndex", String(chunkIndex));
  formData.append("chunkSize", String(chunkSize));
  const url = `${API_BASE}/api/files/upload-chunk`;
  const headers: Record<string, string> = {};
  if (_webAuth.value?.token) {
    headers["Authorization"] = `Bearer ${_webAuth.value.token}`;
  }
  const resp = await fetch(url, { method: "POST", headers, body: formData });
  const result = await resp.json();
  if (result.code !== 200) throw new Error(result.message || "上传分片失败");
}

export async function mergeChunks(params: { fileMd5: string; fileName: string; fileSize: number; fileType: string; totalChunks: number; folderId: number; userId: number }): Promise<void> {
  const result = await apiCall("POST", "/api/files/merge-chunks", params);
  if (result.code !== 200) throw new Error(result.message || "合并文件失败");
}

export async function cancelUpload(fileMd5: string): Promise<void> {
  const result = await apiCall("POST", `/api/files/cancel-upload?fileMd5=${fileMd5}`);
  if (result.code !== 200) throw new Error(result.message || "取消上传失败");
}

// ---- TTTD Dedup Upload API ----

export async function dedupUpload(file: File, folderId: number): Promise<any> {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("folderId", String(folderId));
  const url = `${API_BASE}/api/dedup/upload`;
  const headers: Record<string, string> = {};
  if (_webAuth.value?.token) headers["Authorization"] = `Bearer ${_webAuth.value.token}`;
  const resp = await fetch(url, { method: "POST", headers, body: formData });
  const result = await resp.json();
  if (result.code !== 200) throw new Error(result.message || "去重上传失败");
  return result.data;
}

export async function getDedupStats(): Promise<any> {
  const result = await apiCall("GET", "/api/dedup/stats");
  if (result.code !== 200) throw new Error(result.message || "获取去重统计失败");
  return result.data;
}
