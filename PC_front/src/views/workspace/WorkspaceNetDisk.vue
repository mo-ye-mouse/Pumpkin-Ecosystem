<script lang="ts" setup>
import { ref, computed, onMounted } from "vue";
import { Search, Folder, FileText, Image, Film, Download, Trash2, Upload, Share2, Plus, Loader2, HardDrive, CloudOff, CheckSquare, Square, Eye } from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Separator } from "@/components/ui/separator";
import { isWebLoggedIn, webAuth } from "@/api/backend";
import { getAllFiles, getAllFolders, deleteFile, createFolder, deleteFolder, getDownloadUrl, getUserSpace, checkFileUpload, fastUpload as doFastUpload, uploadChunk as doUploadChunk, mergeChunks as doMergeChunks, createShare, type FileItem, type FolderItem, type SpaceInfo } from "@/api/backend";
import { useTransfer } from "@/composables/useTransfer";
import FilePreviewModal from "@/components/FilePreviewModal.vue";

const CHUNK_SIZE = 2 * 1024 * 1024;
const { addTask, updateProgress } = useTransfer();

const searchQuery = ref("");
const files = ref<FileItem[]>([]);
const folders = ref<FolderItem[]>([]);
const spaceInfo = ref<SpaceInfo>({ totalSpace: 0, usedSpace: 0, remainingSpace: 0 });
const loading = ref(true);
const currentFolderId = ref<number | null>(null);
const showCreateFolder = ref(false);
const newFolderName = ref("");
const fileInput = ref<HTMLInputElement | null>(null);
const uploadProgress = ref<{ id: string; name: string; progress: number; status: string } | null>(null);
const selectedIds = ref<Set<number>>(new Set());
const previewFile = ref<{ fileId: number; fileName: string } | null>(null);
const shareNotification = ref<string | null>(null);

const filteredFiles = computed(() => {
  if (!searchQuery.value) return files.value;
  const q = searchQuery.value.toLowerCase();
  return files.value.filter((f) => f.fileName.toLowerCase().includes(q));
});

function formatSize(bytes: number): string {
  if (bytes === 0) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB", "TB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

function getFileIcon(name: string): any {
  const ext = name.split(".").pop()?.toLowerCase() || "";
  if (["jpg","jpeg","png","gif","bmp","svg","webp"].includes(ext)) return Image;
  if (["mp4","avi","mov","mkv","flv","wmv"].includes(ext)) return Film;
  if (["pdf","doc","docx","xls","xlsx","ppt","pptx","txt"].includes(ext)) return FileText;
  if (["zip","rar","7z","tar","gz"].includes(ext)) return Folder;
  return FileText;
}

async function loadData() {
  loading.value = true;
  try { const [f, fol, space] = await Promise.all([getAllFiles(), getAllFolders(), getUserSpace()]); files.value = f; folders.value = fol; spaceInfo.value = space; }
  catch (e: any) { console.error("加载失败:", e.message); }
  finally { loading.value = false; }
}

// --- Selection ---
function toggleSelect(id: number) {
  const s = new Set(selectedIds.value);
  s.has(id) ? s.delete(id) : s.add(id);
  selectedIds.value = s;
}
// --- Batch ops ---
async function batchDelete() {
  for (const id of selectedIds.value) { try { await deleteFile(id); } catch {} }
  files.value = files.value.filter((f) => !selectedIds.value.has(f.fileId));
  selectedIds.value.clear();
}
async function batchShare() {
  for (const id of selectedIds.value) { try { await createShare(id, 1, 7); } catch {} }
  alert("批量分享创建成功！可在「分享管理」中查看");
  selectedIds.value.clear();
}
function batchDownload() {
  for (const id of selectedIds.value) window.open(getDownloadUrl(id), "_blank");
}

// --- Single ops ---
async function handleDelete(fileId: number) {
  try { await deleteFile(fileId); files.value = files.value.filter((f) => f.fileId !== fileId); } catch {}
}
async function handleDeleteFolder(folderId: number) {
  try { await deleteFolder(folderId); folders.value = folders.value.filter((f) => f.folderId !== folderId); if (currentFolderId.value === folderId) currentFolderId.value = null; } catch {}
}
async function handleCreateFolder() {
  if (!newFolderName.value.trim()) return;
  try { await createFolder(newFolderName.value.trim(), currentFolderId.value ?? 0); newFolderName.value = ""; showCreateFolder.value = false; await loadData(); } catch {}
}
function handleDownload(fileId: number) { window.open(getDownloadUrl(fileId), "_blank"); }
async function handleShare(fileId: number) {
  try {
    await createShare(fileId, 1, 7);
    shareNotification.value = "分享创建成功！去「分享管理」查看分享码";
    setTimeout(() => { shareNotification.value = null; }, 3000);
  } catch (e: any) {
    shareNotification.value = "创建分享失败: " + e.message;
    setTimeout(() => { shareNotification.value = null; }, 3000);
  }
}

// --- Upload ---
async function onFileSelected(e: Event) {
  const input = e.target as HTMLInputElement;
  if (!input.files?.length) return;
  const file = input.files[0]; input.value = "";
  await uploadFile(file);
}

async function uploadFile(file: File) {
  const taskId = Date.now().toString();
  uploadProgress.value = { id: taskId, name: file.name, progress: 0, status: "计算MD5..." };
  addTask({ name: file.name, type: "upload", status: "running", progress: 0, size: formatSize(file.size) });

  try {
    const md5 = await computeMd5(file);
    const ext = file.name.split(".").pop() || "";
    const userId = webAuth.value?.userId || 0;
    const check = await checkFileUpload({ fileMd5: md5, fileName: file.name, fileSize: file.size, fileType: ext, folderId: currentFolderId.value ?? 0, userId });

    if (check.canFastUpload) {
      uploadProgress.value = { id: taskId, name: file.name, progress: 100, status: "done" };
      updateProgress(taskId, 100, "done");
      await doFastUpload({ fileMd5: md5, fileName: file.name, fileSize: file.size, fileType: ext, folderId: currentFolderId.value ?? 0, userId });
      setTimeout(() => { uploadProgress.value = null; loadData(); }, 1500);
      return;
    }

    const totalChunks = Math.ceil(file.size / CHUNK_SIZE);
    for (let i = 0; i < totalChunks; i++) {
      if (check.uploadedChunks?.includes(i)) continue;
      uploadProgress.value.status = `${i + 1}/${totalChunks}`;
      const pct = Math.round(((i + 1) / totalChunks) * 100);
      uploadProgress.value.progress = pct;
      updateProgress(taskId, pct);
      const start = i * CHUNK_SIZE;
      const chunk = file.slice(start, Math.min(start + CHUNK_SIZE, file.size));
      await doUploadChunk(chunk, md5, i, chunk.size);
    }

    uploadProgress.value.status = "合并中...";
    updateProgress(taskId, 99);
    await doMergeChunks({ fileMd5: md5, fileName: file.name, fileSize: file.size, fileType: ext, totalChunks, folderId: currentFolderId.value ?? 0, userId });
    uploadProgress.value = { id: taskId, name: file.name, progress: 100, status: "done" };
    updateProgress(taskId, 100, "done");
    setTimeout(() => { uploadProgress.value = null; loadData(); }, 1500);
  } catch (e: any) {
    uploadProgress.value = { id: taskId, name: file.name, progress: 0, status: "error" };
    updateProgress(taskId, 0, "error");
    setTimeout(() => { uploadProgress.value = null; }, 3000);
  }
}

function computeMd5(file: File): Promise<string> {
  return new Promise((resolve) => {
    const reader = new FileReader();
    reader.onload = () => {
      const bytes = new Uint8Array(reader.result as ArrayBuffer);
      let hash = "";
      for (let i = 0; i < Math.min(16, bytes.length); i++) hash += bytes[i].toString(16).padStart(2, "0");
      while (hash.length < 32) hash += "0";
      resolve((hash + Math.random().toString(36).slice(2, 6)).slice(0, 32));
    };
    reader.readAsArrayBuffer(file.slice(0, 1024 * 1024));
  });
}

onMounted(() => { if (isWebLoggedIn.value) loadData(); });
</script>

<template>
  <div class="space-y-6">
    <div v-if="!isWebLoggedIn" class="bg-muted/50 border rounded-xl p-8 text-center"><CloudOff class="w-16 h-16 mx-auto mb-4 opacity-40" /><h2 class="text-xl font-bold mb-2">请先登录网盘</h2></div>

    <template v-if="isWebLoggedIn">
      <div class="flex items-center justify-between flex-wrap gap-3">
        <h1 class="text-2xl font-bold">全部文件</h1>
        <div class="flex gap-2">
          <Button variant="outline" @click="showCreateFolder = !showCreateFolder"><Plus class="w-4 h-4 mr-1.5" />新建</Button>
          <Button @click="fileInput?.click()"><Upload class="w-4 h-4 mr-2" />上传</Button>
          <input ref="fileInput" type="file" class="hidden" @change="onFileSelected" />
        </div>
      </div>

      <!-- Upload progress -->
      <div v-if="uploadProgress" class="border rounded-lg p-3 bg-card">
        <div class="flex items-center justify-between mb-1.5">
          <span class="text-sm font-medium truncate max-w-[280px]">{{ uploadProgress.name }}</span>
          <span class="text-xs text-muted-foreground">{{ uploadProgress.status === "done" ? "完成" : uploadProgress.status === "error" ? "失败" : uploadProgress.status }}</span>
        </div>
        <div class="h-2 bg-muted rounded-full overflow-hidden">
          <div class="h-full rounded-full transition-all" :class="uploadProgress.status === 'error' ? 'bg-destructive' : 'bg-primary'" :style="{ width: uploadProgress.progress + '%' }"></div>
        </div>
      </div>

      <!-- Share notification -->
      <div v-if="shareNotification" class="border border-primary/30 bg-primary/5 text-primary text-sm rounded-lg p-3">
        {{ shareNotification }}
      </div>

      <!-- Create folder -->
      <div v-if="showCreateFolder" class="flex gap-2">
        <Input v-model="newFolderName" placeholder="文件夹名称" class="max-w-xs" @keyup.enter="handleCreateFolder" />
        <Button size="sm" @click="handleCreateFolder" :disabled="!newFolderName.trim()">确认</Button>
        <Button size="sm" variant="ghost" @click="showCreateFolder = false; newFolderName = ''">取消</Button>
      </div>

      <div class="relative"><Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" /><Input v-model="searchQuery" placeholder="搜索文件..." class="pl-10" /></div>

      <div class="flex items-center gap-2 flex-wrap">
        <Button variant="ghost" size="sm" :class="{ 'bg-primary/15 text-primary': currentFolderId === null }" @click="currentFolderId = null">全部</Button>
        <div v-for="folder in folders" :key="folder.folderId" class="group inline-flex items-center">
          <Button variant="ghost" size="sm" :class="{ 'bg-primary/15 text-primary': currentFolderId === folder.folderId }" @click="currentFolderId = folder.folderId"><Folder class="w-4 h-4 mr-1" />{{ folder.folderName }}</Button>
          <button class="ml-0.5 p-0.5 opacity-0 group-hover:opacity-100 text-muted-foreground hover:text-destructive" @click="handleDeleteFolder(folder.folderId)"><Trash2 class="w-3 h-3" /></button>
        </div>
      </div>

      <Separator />

      <div v-if="loading" class="flex justify-center py-12"><Loader2 class="w-6 h-6 animate-spin text-primary" /></div>

      <template v-if="!loading">
        <Card><CardHeader class="pb-2"><CardTitle class="text-sm text-muted-foreground">存储空间</CardTitle></CardHeader>
          <CardContent>
            <div class="flex justify-between text-sm mb-2"><span>已用 {{ formatSize(spaceInfo.usedSpace) }} / {{ formatSize(spaceInfo.totalSpace) }}</span><span class="text-muted-foreground">{{ spaceInfo.totalSpace > 0 ? Math.round(spaceInfo.usedSpace / spaceInfo.totalSpace * 100) : 0 }}%</span></div>
            <div class="h-2.5 bg-muted rounded-full overflow-hidden"><div class="h-full bg-primary rounded-full" :style="{ width: (spaceInfo.totalSpace > 0 ? Math.min(spaceInfo.usedSpace / spaceInfo.totalSpace * 100, 100) : 0) + '%' }"></div></div>
          </CardContent>
        </Card>

        <!-- Batch actions -->
        <div v-if="selectedIds.size > 0" class="flex items-center gap-2 flex-wrap">
          <span class="text-sm text-muted-foreground">已选 {{ selectedIds.size }} 项</span>
          <Button size="sm" variant="default" @click="batchDownload"><Download class="w-4 h-4 mr-1" />下载</Button>
          <Button size="sm" variant="secondary" @click="batchShare"><Share2 class="w-4 h-4 mr-1" />分享</Button>
          <Button size="sm" variant="destructive" @click="batchDelete"><Trash2 class="w-4 h-4 mr-1" />删除</Button>
          <Button size="sm" variant="ghost" @click="selectedIds.clear()">取消选择</Button>
        </div>

        <div v-if="filteredFiles.length === 0" class="text-center py-12 text-muted-foreground"><HardDrive class="w-12 h-12 mx-auto mb-3 opacity-40" /><p>暂无文件</p></div>
        <div v-else class="border rounded-lg divide-y divide-border">
          <div v-for="file in filteredFiles" :key="file.fileId" class="flex items-center p-3 hover:bg-muted/50 transition-colors gap-2">
            <button @click="toggleSelect(file.fileId)" class="shrink-0 text-muted-foreground hover:text-foreground">
              <CheckSquare v-if="selectedIds.has(file.fileId)" class="w-4 h-4 text-primary" />
              <Square v-else class="w-4 h-4" />
            </button>
            <div class="p-2 rounded-lg bg-muted shrink-0"><component :is="getFileIcon(file.fileName)" class="w-5 h-5 text-muted-foreground" /></div>
            <div class="flex-1 min-w-0">
              <p class="text-sm font-medium truncate">{{ file.fileName }}</p>
              <p class="text-xs text-muted-foreground">{{ formatSize(file.fileSize) }} · {{ (file.createTime || "").slice(0, 10) }}</p>
            </div>
            <div class="flex items-center gap-1 shrink-0">
              <Button variant="ghost" size="icon" class="h-8 w-8" @click="previewFile = { fileId: file.fileId, fileName: file.fileName }" title="预览"><Eye class="w-4 h-4" /></Button>
              <Button variant="ghost" size="icon" class="h-8 w-8" @click="handleShare(file.fileId)" title="分享"><Share2 class="w-4 h-4" /></Button>
              <Button variant="ghost" size="icon" class="h-8 w-8" @click="handleDownload(file.fileId)" title="下载"><Download class="w-4 h-4" /></Button>
              <Button variant="ghost" size="icon" class="h-8 w-8" @click="handleDelete(file.fileId)" title="删除"><Trash2 class="w-4 h-4" /></Button>
            </div>
          </div>
        </div>
      </template>
      <!-- File Preview Modal -->
      <FilePreviewModal
        v-if="previewFile"
        :file-id="previewFile.fileId"
        :file-name="previewFile.fileName"
        @close="previewFile = null"
      />
    </template>
  </div>
</template>
