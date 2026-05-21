<script lang="ts" setup>
import { ref, onMounted } from "vue";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Separator } from "@/components/ui/separator";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { 
  Network, Server, CircleDot, HardDrive, 
  RefreshCcw, Cpu, Database, Upload, 
  Scissors, Layers 
} from "lucide-vue-next";
import { dedupUpload, getDedupStats } from "@/api/backend";

const API_BASE = "http://localhost:8080";

// Chord 状态
interface RingStatus {
  localAddress?: string; localId?: string; localPosition?: string;
  predecessor?: string; predecessorId?: string;
  successor?: string; successorId?: string;
  port?: number; distributedMode?: boolean; message?: string;
}
const status = ref<RingStatus>({});
const localFiles = ref<string[]>([]);
const loading = ref(true);
const error = ref("");

// 去重统计
interface DedupStats {
  active?: boolean; totalUniqueBlocks?: number; totalFiles?: number;
  minChunk?: number; maxChunk?: number; divisorD?: number; divisorDPrime?: number;
  distributedMode?: boolean; chordActive?: boolean;
}
const dedupStats = ref<DedupStats>({});
const dedupLoading = ref(false);

// 上传状态
const uploadFile = ref<File | null>(null);
const uploading = ref(false);
const uploadResult = ref<any>(null);
const uploadError = ref("");

async function fetchAll() {
  loading.value = true; error.value = "";
  // Chord 状态
  try {
    const r = await fetch(`${API_BASE}/api/chord/status`);
    const d = await r.json();
    if (d.code === 200) status.value = d.data;
  } catch { error.value = "后端未启动"; }
  try {
    const r = await fetch(`${API_BASE}/api/chord/files`);
    const d = await r.json();
    if (d.code === 200) localFiles.value = d.data?.files || [];
  } catch {}
  // 去重统计
  try { dedupStats.value = await getDedupStats(); } catch {}
  loading.value = false;
}

async function handleUpload() {
  if (!uploadFile.value) return;
  uploading.value = true; uploadError.value = ""; uploadResult.value = null;
  try {
    const result = await dedupUpload(uploadFile.value, 0);
    uploadResult.value = result;
  } catch (e: any) { uploadError.value = e.message; }
  uploading.value = false;
}

onMounted(fetchAll);
</script>

<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="bg-gradient-to-r from-purple-500/20 via-purple-500/10 to-background border border-purple-500/20 rounded-xl p-6">
      <div class="flex items-center gap-3 mb-2">
        <Network class="bg-gradient-to-tr from-purple-500 to-purple-400 rounded-lg w-9 h-9 p-2 border text-white flex-shrink-0" />
        <div>
          <h1 class="text-2xl font-bold">分布式去重存储</h1>
          <p class="text-sm text-muted-foreground">TTTD内容分块 + Chord DHT 一致性哈希环</p>
        </div>
        <button @click="fetchAll" class="ml-auto p-2 rounded-lg hover:bg-muted transition-colors">
          <RefreshCcw class="w-4 h-4" :class="{ 'animate-spin': loading }" />
        </button>
      </div>
    </div>

    <div v-if="error" class="text-sm text-destructive bg-destructive/10 rounded-lg p-4">{{ error }}</div>

    <!-- 去重上传 -->
    <Card>
      <CardHeader class="pb-3">
        <div class="flex items-center gap-2">
          <Upload class="w-5 h-5 text-primary" />
          <CardTitle class="text-base">去重上传（TTTD分块 + 分布式存储）</CardTitle>
        </div>
        <CardDescription>文件经内容分块后，重复块仅存储一份，新块通过Chord路由到正确节点</CardDescription>
      </CardHeader>
      <CardContent>
        <div class="flex items-center gap-3">
          <Input type="file" @change="(e:any) => uploadFile = e.target.files?.[0] || null" />
          <Button @click="handleUpload" :disabled="!uploadFile || uploading">
            <Scissors class="w-4 h-4 mr-1" />{{ uploading ? "分块中..." : "上传" }}
          </Button>
        </div>
        <div v-if="uploadError" class="mt-2 text-sm text-destructive">{{ uploadError }}</div>
        <div v-if="uploadResult" class="mt-3 p-3 rounded-lg border bg-muted/30 text-sm space-y-1">
          <div class="flex items-center gap-2 text-green-600 dark:text-green-400">
            <Layers class="w-4 h-4" /> 上传完成
          </div>
          <div class="grid grid-cols-2 gap-x-4 gap-y-1 text-xs text-muted-foreground">
            <span>文件名: {{ uploadResult.fileName }}</span>
            <span>大小: {{ (uploadResult.fileSize / 1024).toFixed(1) }} KB</span>
            <span>总分块: {{ uploadResult.chunks }}</span>
            <span>新增块: {{ uploadResult.newChunks }}</span>
            <span>去重块: {{ uploadResult.dedupChunks }}</span>
            <span>去重率: {{ uploadResult.dedupRatio }}</span>
            <span>压缩比: {{ uploadResult.compressionRatio }}</span>
            <span>耗时: {{ uploadResult.elapsedMs }}ms</span>
            <span v-if="uploadResult.distributed">分布式: 是 ({{ uploadResult.chordNode }})</span>
          </div>
        </div>
      </CardContent>
    </Card>

    <!-- 统计面板 -->
    <div v-if="dedupStats.active" class="grid gap-4 md:grid-cols-2 lg:grid-cols-4">
      <Card><CardHeader class="pb-2"><div class="flex items-center gap-2"><Scissors class="w-4 h-4 text-orange-500" /><CardTitle class="text-sm">TTTD参数</CardTitle></div></CardHeader>
        <CardContent class="text-xs space-y-1">
          <div>最小块: {{ dedupStats.minChunk }}B</div>
          <div>最大块: {{ dedupStats.maxChunk }}B</div>
          <div>除数D: {{ dedupStats.divisorD }} | D': {{ dedupStats.divisorDPrime }}</div>
        </CardContent>
      </Card>
      <Card><CardHeader class="pb-2"><div class="flex items-center gap-2"><Database class="w-4 h-4 text-blue-500" /><CardTitle class="text-sm">去重状态</CardTitle></div></CardHeader>
        <CardContent class="text-xs space-y-1">
          <div>唯一块数: {{ dedupStats.totalUniqueBlocks }}</div>
          <div>文件数: {{ dedupStats.totalFiles }}</div>
        </CardContent>
      </Card>
      <Card><CardHeader class="pb-2"><div class="flex items-center gap-2"><Cpu class="w-4 h-4 text-purple-500" /><CardTitle class="text-sm">Chord节点</CardTitle></div></CardHeader>
        <CardContent class="text-xs space-y-1">
          <div>端口: {{ status.port }}</div>
          <div>ID: {{ status.localId }}</div>
          <div v-if="status.successor">后继: {{ (status.successor || '').split(':')[1] }}</div>
        </CardContent>
      </Card>
      <Card><CardHeader class="pb-2"><div class="flex items-center gap-2"><HardDrive class="w-4 h-4 text-green-500" /><CardTitle class="text-sm">存储文件</CardTitle></div></CardHeader>
        <CardContent class="text-xs">
          <div>{{ localFiles.length }} 个 (chord_storage)</div>
        </CardContent>
      </Card>
    </div>

    <!-- Chord环状态 -->
    <div v-if="status.distributedMode" class="grid gap-6 md:grid-cols-2">
      <Card><CardHeader class="pb-3"><div class="flex items-center gap-2"><Server class="w-5 h-5 text-purple-500" /><CardTitle class="text-base">本节点</CardTitle></div></CardHeader>
        <CardContent class="space-y-2 text-sm">
          <div class="flex justify-between"><span class="text-muted-foreground">地址</span><span class="font-mono text-xs">{{ status.localAddress }}</span></div>
          <div class="flex justify-between"><span class="text-muted-foreground">端口</span><Badge variant="outline">{{ status.port }}</Badge></div>
          <div class="flex justify-between"><span class="text-muted-foreground">节点ID</span><span class="font-mono text-xs">{{ status.localId }}</span></div>
          <div class="flex justify-between"><span class="text-muted-foreground">环位置</span><span class="font-mono text-xs">{{ status.localPosition }}</span></div>
        </CardContent>
      </Card>
      <Card><CardHeader class="pb-3"><div class="flex items-center gap-2"><CircleDot class="w-5 h-5 text-green-500" /><CardTitle class="text-base">环拓扑</CardTitle></div></CardHeader>
        <CardContent class="space-y-2 text-sm">
          <div class="flex justify-between"><span class="text-muted-foreground">前驱</span><span v-if="status.predecessor" class="font-mono text-xs truncate max-w-[200px]">{{ status.predecessor }}</span><Badge v-else variant="secondary">无</Badge></div>
          <Separator />
          <div class="flex justify-between"><span class="text-muted-foreground">后继</span><span v-if="status.successor" class="font-mono text-xs truncate max-w-[200px]">{{ status.successor }}</span><Badge v-else variant="secondary">无</Badge></div>
        </CardContent>
      </Card>
    </div>

    <!-- 本地存储文件 -->
    <Card v-if="status.distributedMode">
      <CardHeader class="pb-3"><div class="flex items-center gap-2"><HardDrive class="w-5 h-5 text-blue-500" /><CardTitle class="text-base">去重块存储 (chord_storage)</CardTitle><CardDescription>共 {{ localFiles.length }} 个唯一块</CardDescription></div></CardHeader>
      <CardContent>
        <div v-if="localFiles.length === 0" class="text-sm text-muted-foreground py-4 text-center">暂无数据</div>
        <div v-else class="grid gap-1 sm:grid-cols-3 lg:grid-cols-4">
          <div v-for="f in localFiles.slice(0, 20)" :key="f" class="flex items-center gap-1 p-1.5 rounded border text-[10px] font-mono truncate">{{ f.substring(0, 12) }}...</div>
          <div v-if="localFiles.length > 20" class="text-xs text-muted-foreground p-1.5">还有 {{ localFiles.length - 20 }} 个...</div>
        </div>
      </CardContent>
    </Card>
  </div>
</template>
