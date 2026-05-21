<script lang="ts" setup>
import { ref, onMounted } from "vue";
import { Trash2, RotateCcw, AlertTriangle, FileText, Image, Film, Loader2 } from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { isWebLoggedIn } from "@/api/backend";
import { getRecycleList, restoreFile, deleteFromRecycle, type RecycleItem } from "@/api/backend";

const items = ref<RecycleItem[]>([]);
const loading = ref(true);

async function loadRecycle() {
  loading.value = true;
  try {
    items.value = await getRecycleList();
  } catch (e: any) {
    console.error("加载回收站失败:", e.message);
  } finally {
    loading.value = false;
  }
}

async function handleRestore(fileId: number) {
  try {
    await restoreFile(fileId);
    items.value = items.value.filter((i) => i.fileId !== fileId);
  } catch (e: any) {
    console.error("恢复失败:", e.message);
  }
}

async function handleDelete(fileId: number) {
  if (!confirm("确定要彻底删除此文件吗？此操作不可恢复！")) return;
  try {
    await deleteFromRecycle(fileId);
    items.value = items.value.filter((i) => i.fileId !== fileId);
  } catch (e: any) {
    console.error("彻底删除失败:", e.message);
  }
}

function formatFileSize(bytes: number): string {
  if (!bytes) return "0 B";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

function getFileIcon(type: string): any {
  if (["jpg","jpeg","png","gif","bmp","svg"].includes(type)) return Image;
  if (["mp4","avi","mov","mkv","flv"].includes(type)) return Film;
  return FileText;
}

onMounted(() => {
  if (isWebLoggedIn.value) loadRecycle();
});
</script>

<template>
  <div class="space-y-6">
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold">回收站</h1>
        <p class="text-sm text-muted-foreground mt-1">已删除的文件可在此恢复或彻底删除</p>
      </div>
    </div>

    <Separator />

    <div v-if="!isWebLoggedIn" class="text-center py-12 text-muted-foreground">
      <Trash2 class="w-12 h-12 mx-auto mb-3 opacity-40" />
      <p>请先登录网盘账号</p>
    </div>

    <div v-else-if="loading" class="flex items-center justify-center py-12">
      <Loader2 class="w-6 h-6 animate-spin text-primary" />
      <span class="ml-2 text-muted-foreground">加载中...</span>
    </div>

    <div v-else-if="items.length === 0" class="text-center py-12 text-muted-foreground">
      <Trash2 class="w-12 h-12 mx-auto mb-3 opacity-40" />
      <p>回收站为空</p>
    </div>

    <div v-else class="border border-border rounded-lg divide-y divide-border">
      <div v-for="item in items" :key="item.fileId" class="flex items-center justify-between p-4 hover:bg-muted/50 transition-colors">
        <div class="flex items-center gap-3 min-w-0">
          <div class="p-2 rounded-lg bg-muted shrink-0">
            <component :is="getFileIcon(item.fileType || '')" class="w-5 h-5 text-muted-foreground" />
          </div>
          <div class="min-w-0">
            <p class="text-sm font-medium truncate">{{ item.fileName }}</p>
            <p class="text-xs text-muted-foreground">
              {{ formatFileSize(item.fileSize) }}
              <span v-if="item.deleteTime"> · 删除于 {{ item.deleteTime.slice(0, 10) }}</span>
            </p>
          </div>
        </div>
        <div class="flex items-center gap-1 shrink-0">
          <Button variant="ghost" size="icon" class="h-8 w-8" @click="handleRestore(item.fileId)" title="恢复">
            <RotateCcw class="w-4 h-4" />
          </Button>
          <Button variant="ghost" size="icon" class="h-8 w-8 text-destructive" @click="handleDelete(item.fileId)" title="彻底删除">
            <AlertTriangle class="w-4 h-4" />
          </Button>
        </div>
      </div>
    </div>
  </div>
</template>
