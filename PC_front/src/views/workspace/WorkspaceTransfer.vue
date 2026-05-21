<script lang="ts" setup>
import { Upload, Download, CheckCircle2, XCircle, Clock, Loader2, ArrowUpFromLine, Trash2 } from "lucide-vue-next";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { useTransfer } from "@/composables/useTransfer";

const { tasks, removeTask, clearDone } = useTransfer();

const statusMap: Record<string, { label: string; color: string }> = {
  pending: { label: "等待中", color: "text-muted-foreground" },
  running: { label: "传输中", color: "text-blue-500" },
  done: { label: "已完成", color: "text-green-500" },
  error: { label: "失败", color: "text-destructive" },
};
</script>

<template>
  <div class="space-y-6">
    <div class="flex items-center justify-between">
      <div><h1 class="text-2xl font-bold">传输详情</h1><p class="text-sm text-muted-foreground mt-1">实时查看文件上传和下载记录</p></div>
      <div v-if="tasks.length > 0" class="flex gap-2">
        <Button size="sm" variant="ghost" @click="clearDone">清除已完成</Button>
      </div>
    </div>
    <Separator />

    <div v-if="tasks.length === 0" class="text-center py-16 text-muted-foreground">
      <ArrowUpFromLine class="w-16 h-16 mx-auto mb-4 opacity-30" />
      <p class="text-lg font-medium">暂无传输记录</p>
      <p class="text-sm mt-1">上传或下载文件后，进度将实时显示在此处</p>
    </div>

    <div v-else class="border border-border rounded-lg divide-y divide-border">
      <div v-for="t in tasks" :key="t.id" class="p-4 hover:bg-muted/30 transition-colors">
        <div class="flex items-center justify-between mb-2">
          <div class="flex items-center gap-2 min-w-0">
            <component :is="t.type === 'upload' ? Upload : Download" class="w-4 h-4 shrink-0 text-muted-foreground" />
            <span class="text-sm font-medium truncate">{{ t.name }}</span>
            <Badge variant="outline" class="text-[10px] px-1.5 shrink-0" :class="statusMap[t.status]?.color">
              <Loader2 v-if="t.status === 'running'" class="w-3 h-3 mr-0.5 animate-spin" />
              <CheckCircle2 v-else-if="t.status === 'done'" class="w-3 h-3 mr-0.5" />
              <XCircle v-else-if="t.status === 'error'" class="w-3 h-3 mr-0.5" />
              <Clock v-else class="w-3 h-3 mr-0.5" />
              {{ statusMap[t.status]?.label }}
            </Badge>
          </div>
          <div class="flex items-center gap-2 shrink-0 ml-2">
            <span class="text-xs text-muted-foreground">{{ t.size }}</span>
            <button v-if="t.status === 'done' || t.status === 'error'" @click="removeTask(t.id)" class="text-muted-foreground hover:text-destructive"><Trash2 class="w-3.5 h-3.5" /></button>
          </div>
        </div>
        <div v-if="t.status === 'running'" class="h-1.5 bg-muted rounded-full overflow-hidden">
          <div class="h-full bg-primary rounded-full transition-all" :style="{ width: t.progress + '%' }"></div>
        </div>
        <p class="text-[11px] text-muted-foreground mt-1">{{ t.time }}</p>
      </div>
    </div>
  </div>
</template>
