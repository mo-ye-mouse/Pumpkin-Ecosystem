<script lang="ts" setup>
import { ref, onMounted, onBeforeUnmount } from "vue";
import { X, Eye, FileText, Loader2, Music, Video } from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { getPreviewUrl, getFileContent, getDownloadUrl } from "@/api/backend";
import { webAuth } from "@/api/backend";

const props = defineProps<{
  fileId: number;
  fileName: string;
}>();
const emit = defineEmits<{ (e: "close"): void }>();

const loading = ref(true);
const textContent = ref("");
const previewType = ref<"image" | "pdf" | "text" | "audio" | "video" | "office" | "unknown">("unknown");
const error = ref("");
const blobUrl = ref<string | null>(null);

const imageExts = ["jpg","jpeg","png","gif","bmp","svg","webp","ico","tiff","tif","avif","heic","heif","raw","psd"];
const textExts = [
  "txt","log","md","json","xml","yml","yaml","csv","ini","cfg","conf","env",
  "sh","bash","zsh","bat","cmd","ps1","psm1","py","js","ts","jsx","tsx","vue","svelte",
  "html","htm","css","scss","sass","less","styl",
  "java","kt","kts","c","cpp","cxx","h","hpp","hxx","rs","go","rb","php",
  "swift","m","mm","pl","pm","lua","r","sql","graphql","gql","gradle","tf",
  "toml","makefile","dockerfile","gitignore","editorconfig",
];
const pdfExts = ["pdf"];
const audioExts = ["mp3","wav","ogg","flac","aac","m4a","wma","opus","aiff"];
const videoExts = ["mp4","webm","ogg","avi","mkv","mov","wmv","flv","m4v","3gp"];
const officeExts = ["doc","docx","xls","xlsx","ppt","pptx","odt","ods","odp","rtf"];

onMounted(() => {
  const ext = props.fileName.split(".").pop()?.toLowerCase() || "";
  if (imageExts.includes(ext)) {
    previewType.value = "image";
    loading.value = false;
  } else if (pdfExts.includes(ext)) {
    previewType.value = "pdf";
    loadPdfAsBlob();
  } else if (textExts.includes(ext)) {
    previewType.value = "text";
    loadTextContent();
  } else if (audioExts.includes(ext)) {
    previewType.value = "audio";
    loadMediaAsBlob();
  } else if (videoExts.includes(ext)) {
    previewType.value = "video";
    loadMediaAsBlob();
  } else if (officeExts.includes(ext)) {
    previewType.value = "office";
    loading.value = false;
  } else {
    previewType.value = "unknown";
    loading.value = false;
  }
});

onBeforeUnmount(() => {
  if (blobUrl.value) URL.revokeObjectURL(blobUrl.value);
});

/** Fetch file as blob (with auth) to create a local object URL — never triggers download */
async function loadPdfAsBlob() {
  loading.value = true;
  try {
    const headers: Record<string, string> = {};
    if (webAuth?.value?.token) headers["Authorization"] = `Bearer ${webAuth.value.token}`;
    const resp = await fetch(getPreviewUrl(props.fileId), { headers });
    if (!resp.ok) throw new Error("加载失败");
    const blob = await resp.blob();
    blobUrl.value = URL.createObjectURL(blob);
  } catch (e: any) {
    error.value = e.message || "PDF 加载失败";
  } finally {
    loading.value = false;
  }
}

async function loadMediaAsBlob() {
  loading.value = true;
  try {
    const headers: Record<string, string> = {};
    if (webAuth?.value?.token) headers["Authorization"] = `Bearer ${webAuth.value.token}`;
    const resp = await fetch(getPreviewUrl(props.fileId), { headers });
    if (!resp.ok) throw new Error("加载失败");
    const blob = await resp.blob();
    blobUrl.value = URL.createObjectURL(blob);
  } catch (e: any) {
    error.value = e.message || "媒体文件加载失败";
  } finally {
    loading.value = false;
  }
}

async function loadTextContent() {
  loading.value = true;
  try {
    textContent.value = await getFileContent(props.fileId);
  } catch (e: any) {
    error.value = e.message || "加载失败";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <Teleport to="body">
    <div class="fixed inset-0 z-50 flex flex-col bg-black/80" @click.self="emit('close')">
      <!-- Header -->
      <div class="flex items-center justify-between px-6 py-3 bg-card border-b border-border shrink-0">
        <div class="flex items-center gap-2 min-w-0">
          <Eye class="w-5 h-5 text-primary shrink-0" />
          <span class="text-sm font-medium truncate">{{ fileName }}</span>
        </div>
        <button @click="emit('close')" class="text-muted-foreground hover:text-foreground p-1"><X class="w-5 h-5" /></button>
      </div>

      <!-- Content -->
      <div class="flex-1 overflow-auto flex items-center justify-center p-4">
        <div v-if="loading" class="text-white flex items-center gap-2"><Loader2 class="w-5 h-5 animate-spin" />加载中...</div>
        <div v-else-if="error" class="text-destructive bg-destructive/10 rounded-lg p-4">{{ error }}</div>

        <!-- Image (direct URL works fine) -->
        <img v-else-if="previewType === 'image'"
          :src="getPreviewUrl(fileId)" :alt="fileName"
          class="max-w-full max-h-full object-contain rounded-lg shadow-2xl"
          @error="error = '图片加载失败'" />

        <!-- PDF via Blob URL — never triggers download -->
        <iframe v-else-if="previewType === 'pdf' && blobUrl"
          :src="blobUrl"
          class="w-full h-full rounded-lg bg-white"
          title="PDF 预览" />

        <!-- Text -->
        <pre v-else-if="previewType === 'text'"
          class="w-full max-w-4xl h-full overflow-auto bg-card text-foreground rounded-lg p-6 text-sm leading-relaxed whitespace-pre-wrap font-mono">{{ textContent }}</pre>

        <!-- Audio via Blob URL -->
        <div v-else-if="previewType === 'audio' && blobUrl" class="flex flex-col items-center gap-6 text-white p-8">
          <Music class="w-24 h-24 opacity-40" />
          <p class="text-lg font-medium text-center truncate max-w-full">{{ fileName }}</p>
          <audio controls class="w-full max-w-lg" :src="blobUrl">浏览器不支持音频播放</audio>
        </div>

        <!-- Video via Blob URL -->
        <div v-else-if="previewType === 'video' && blobUrl" class="flex flex-col items-center gap-4 text-white p-4 w-full max-w-5xl">
          <video controls class="w-full rounded-lg shadow-2xl" :src="blobUrl">浏览器不支持视频播放</video>
          <p class="text-sm text-white/60 truncate max-w-full">{{ fileName }}</p>
        </div>

        <!-- Office -->
        <div v-else-if="previewType === 'office'" class="flex flex-col items-center gap-4 text-white">
          <FileText class="w-20 h-20 opacity-50" />
          <p class="text-lg">Office 文档</p>
          <p class="text-sm text-white/50 mb-2">浏览器不支持直接预览</p>
          <Button as-child variant="secondary">
            <a :href="'https://docs.google.com/viewer?url=' + encodeURIComponent(getDownloadUrl(fileId))" target="_blank" rel="noopener noreferrer">在 Google Docs 中预览</a>
          </Button>
        </div>

        <!-- Unsupported -->
        <div v-else class="flex flex-col items-center text-white/50 gap-4">
          <Eye class="w-20 h-20 opacity-30" />
          <p class="text-lg">暂不支持预览此文件类型</p>
          <p class="text-sm text-white/30">.{{ fileName.split('.').pop()?.toLowerCase() }} 格式</p>
        </div>
      </div>
    </div>
  </Teleport>
</template>
