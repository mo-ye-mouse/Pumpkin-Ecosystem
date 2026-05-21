<script lang="ts" setup>
import { ref, computed, onMounted } from "vue";
import { Share2, Download, Copy, X, Search, Clock, Loader2, CheckSquare, Square, Trash2, ChevronDown, ChevronUp, Check } from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import { Separator } from "@/components/ui/separator";
import { isWebLoggedIn } from "@/api/backend";
import { getUserShares, cancelShare, type ShareItem } from "@/api/backend";
import SearchShareModal from "@/components/SearchShareModal.vue";

const shares = ref<ShareItem[]>([]);
const loading = ref(true);
const searchQuery = ref("");
const selectedIds = ref<Set<number>>(new Set());
const selectAll = ref(false);
const expandedId = ref<number | null>(null);
const copiedId = ref<number | null>(null);
const showSearchModal = ref(false);

const filteredShares = computed(() => {
  if (!searchQuery.value) return shares.value;
  const q = searchQuery.value.toLowerCase();
  return shares.value.filter((s) =>
    (s.fileName || "").toLowerCase().includes(q) || s.shareCode.toLowerCase().includes(q)
  );
});

async function loadShares() {
  loading.value = true;
  try { shares.value = await getUserShares(); }
  catch (e: any) { console.error("加载失败:", e.message); }
  finally { loading.value = false; }
}

async function handleCancel(shareId: number) {
  try { await cancelShare(shareId); shares.value = shares.value.filter((s) => s.shareId !== shareId); selectedIds.value.delete(shareId); }
  catch (e: any) { console.error("取消失败:", e.message); }
}

async function handleBatchCancel() {
  for (const id of selectedIds.value) await handleCancel(id);
  selectedIds.value.clear(); selectAll.value = false;
}

function toggleSelect(id: number) {
  const s = new Set(selectedIds.value);
  s.has(id) ? s.delete(id) : s.add(id);
  selectedIds.value = s;
}

function toggleExpand(id: number) {
  expandedId.value = expandedId.value === id ? null : id;
}

async function copyCode(code: string, shareId: number) {
  try {
    await navigator.clipboard.writeText(code);
    copiedId.value = shareId;
    setTimeout(() => { copiedId.value = null; }, 2000);
  } catch { alert("请手动复制: " + code); }
}

function formatSize(bytes: number): string {
  if (!bytes) return "未知";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}

onMounted(() => { if (isWebLoggedIn.value) loadShares(); });
</script>

<template>
  <div class="space-y-6">
    <div class="flex items-center justify-between flex-wrap gap-3">
      <div>
        <h1 class="text-2xl font-bold">分享管理</h1>
        <p class="text-sm text-muted-foreground mt-1">管理你分享的文件 · 点击可查看分享码</p>
      </div>
      <Button @click="showSearchModal = true">
        <Download class="w-4 h-4 mr-2" />提取分享
      </Button>
    </div>

    <div class="relative">
      <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" />
      <Input v-model="searchQuery" placeholder="搜索文件名或分享码..." class="pl-10" />
    </div>

    <Separator />

    <div v-if="!isWebLoggedIn" class="text-center py-12 text-muted-foreground"><Share2 class="w-12 h-12 mx-auto mb-3 opacity-40" /><p>请先登录网盘账号</p></div>
    <div v-else-if="loading" class="flex items-center justify-center py-12"><Loader2 class="w-6 h-6 animate-spin text-primary" /><span class="ml-2">加载中...</span></div>

    <template v-else>
      <div v-if="selectedIds.size > 0" class="flex items-center gap-2">
        <span class="text-sm text-muted-foreground">已选 {{ selectedIds.size }} 项</span>
        <Button size="sm" variant="destructive" @click="handleBatchCancel"><Trash2 class="w-4 h-4 mr-1" />取消分享</Button>
      </div>

      <div v-if="filteredShares.length === 0" class="text-center py-12 text-muted-foreground">
        <Share2 class="w-12 h-12 mx-auto mb-3 opacity-40" />
        <p>{{ searchQuery ? "未找到匹配的分享" : "暂无分享，在全部文件中点击分享按钮创建" }}</p>
      </div>

      <div v-else class="border border-border rounded-lg overflow-hidden">
        <div v-for="share in filteredShares" :key="share.shareId" class="border-b border-border last:border-b-0">
          <!-- Row -->
          <div class="flex items-center p-3 hover:bg-muted/50 transition-colors gap-2">
            <button @click="toggleSelect(share.shareId)" class="shrink-0 text-muted-foreground hover:text-foreground">
              <CheckSquare v-if="selectedIds.has(share.shareId)" class="w-4 h-4 text-primary" />
              <Square v-else class="w-4 h-4" />
            </button>
            <div class="flex-1 min-w-0 cursor-pointer" @click="toggleExpand(share.shareId)">
              <p class="text-sm font-medium truncate">{{ share.fileName || `文件 #${share.fileId}` }}</p>
              <div class="flex items-center gap-3 text-xs text-muted-foreground mt-0.5">
                <Badge variant="secondary" class="text-[10px] px-1.5">{{ share.shareType === 1 ? "文件" : "文件夹" }}</Badge>
                <span v-if="share.fileSize">{{ formatSize(share.fileSize) }}</span>
                <span v-if="share.expireTime" class="flex items-center gap-1"><Clock class="w-3 h-3" />{{ share.expireTime.slice(0,10) }} 过期</span>
              </div>
            </div>
            <div class="flex items-center gap-1 shrink-0">
              <Button variant="outline" size="sm" class="text-xs h-8" @click.stop="copyCode(share.shareCode, share.shareId)">
                <Check v-if="copiedId === share.shareId" class="w-3 h-3 mr-1 text-green-500" />
                <Copy v-else class="w-3 h-3 mr-1" />
                {{ share.shareCode }}
              </Button>
              <Button variant="ghost" size="icon" class="h-8 w-8" @click="toggleExpand(share.shareId)">
                <component :is="expandedId === share.shareId ? ChevronUp : ChevronDown" class="w-4 h-4 text-muted-foreground" />
              </Button>
              <Button variant="ghost" size="icon" class="h-8 w-8 text-muted-foreground hover:text-destructive" @click="handleCancel(share.shareId)"><X class="w-4 h-4" /></Button>
            </div>
          </div>

          <!-- Expanded code detail -->
          <div v-if="expandedId === share.shareId" class="bg-muted/30 px-3 pb-4 pt-1 border-t border-border">
            <div class="ml-8 flex items-center gap-3">
              <span class="text-sm text-muted-foreground">分享码：</span>
              <code class="px-4 py-2 bg-background border border-border rounded-lg text-lg font-mono font-bold tracking-widest select-all">{{ share.shareCode }}</code>
              <Button size="sm" variant="default" @click="copyCode(share.shareCode, share.shareId)">
                <Copy v-if="copiedId !== share.shareId" class="w-4 h-4 mr-1" />
                <Check v-else class="w-4 h-4 mr-1" />
                {{ copiedId === share.shareId ? "已复制" : "复制" }}
              </Button>
            </div>
          </div>
        </div>
      </div>
    </template>

    <SearchShareModal v-if="showSearchModal" @close="showSearchModal = false" />
  </div>
</template>
