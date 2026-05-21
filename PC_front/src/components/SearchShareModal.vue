<script lang="ts" setup>
import { ref } from "vue";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Search, Download, X, Loader2, FileText, User, Calendar, AlertTriangle } from "lucide-vue-next";
import { Badge } from "@/components/ui/badge";
import { Separator } from "@/components/ui/separator";
import { getShareByCode, saveShareToDisk } from "@/api/backend";

const emit = defineEmits<{ (e: "close"): void }>();

const code = ref("");
const loading = ref(false);
const saving = ref(false);
const error = ref("");
const shareInfo = ref<any>(null);

async function handleSearch() {
  if (!code.value.trim()) { error.value = "请输入分享码"; return; }
  loading.value = true; error.value = ""; shareInfo.value = null;
  try {
    const result = await getShareByCode(code.value.trim().toUpperCase());
    shareInfo.value = result;
  } catch (e: any) {
    const msg = e.message || "查询失败";
    if (msg.includes("过期")) {
      error.value = "❌ 该分享已过期，无法提取";
    } else if (msg.includes("不存在")) {
      error.value = "❌ 分享码不存在，请检查后重试";
    } else if (msg.includes("删除")) {
      error.value = "❌ 分享的文件已被删除";
    } else {
      error.value = "❌ " + msg;
    }
  } finally { loading.value = false; }
}

async function handleSave() {
  saving.value = true; error.value = "";
  try {
    await saveShareToDisk(code.value.trim().toUpperCase());
    alert("文件已保存到您的网盘！");
    emit("close");
  } catch (e: any) {
    const msg = e.message || "保存失败";
    if (msg.includes("过期")) {
      error.value = "❌ 保存失败：该分享已过期";
    } else {
      error.value = "❌ " + msg;
    }
  } finally { saving.value = false; }
}

function isExpired(expireTime: string): boolean {
  if (!expireTime) return false;
  return new Date() > new Date(expireTime);
}

function formatSize(bytes: number): string {
  if (!bytes) return "未知";
  const k = 1024;
  const sizes = ["B", "KB", "MB", "GB"];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + " " + sizes[i];
}
</script>

<template>
  <Teleport to="body">
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50" @click.self="emit('close')">
      <Card class="w-full max-w-[460px] mx-4 relative">
        <button @click="emit('close')" class="absolute right-4 top-4 text-muted-foreground hover:text-foreground"><X class="w-4 h-4" /></button>
        <CardHeader>
          <CardTitle class="text-lg">提取分享</CardTitle>
        </CardHeader>
        <CardContent class="space-y-4">
          <div class="flex gap-2">
            <Input v-model="code" placeholder="输入6位分享码" class="flex-1 uppercase" maxlength="6" @keyup.enter="handleSearch" />
            <Button @click="handleSearch" :disabled="loading">
              <Loader2 v-if="loading" class="w-4 h-4 mr-1 animate-spin" />
              <Search v-else class="w-4 h-4 mr-1" />
              提取
            </Button>
          </div>

          <div v-if="error" class="text-sm text-destructive bg-destructive/10 rounded-lg p-3 flex items-start gap-2">
            <AlertTriangle class="w-4 h-4 mt-0.5 shrink-0" />
            <span>{{ error }}</span>
          </div>

          <div v-if="shareInfo" class="border border-border rounded-lg p-4 space-y-3">
            <div class="flex items-center gap-3">
              <FileText class="w-8 h-8 text-primary/70" />
              <div class="min-w-0 flex-1">
                <div class="flex items-center gap-2">
                  <p class="text-sm font-medium truncate">{{ shareInfo.fileName || "未知文件" }}</p>
                  <Badge v-if="isExpired(shareInfo.expireTime)" variant="destructive" class="text-[10px] px-1.5">已过期</Badge>
                </div>
                <p class="text-xs text-muted-foreground">{{ formatSize(shareInfo.fileSize) }}</p>
              </div>
            </div>
            <Separator />
            <div class="flex items-center gap-4 text-xs text-muted-foreground">
              <span class="flex items-center gap-1"><User class="w-3 h-3" />{{ shareInfo.shareUserName || "匿名" }}</span>
              <span class="flex items-center gap-1"><Calendar class="w-3 h-3" />{{ shareInfo.createTime?.slice(0,10) || "未知" }}</span>
              <span v-if="shareInfo.expireTime" :class="isExpired(shareInfo.expireTime) ? 'text-destructive' : ''">
                过期: {{ shareInfo.expireTime.slice(0,10) }}
              </span>
            </div>
            <Button class="w-full" @click="handleSave" :disabled="saving || isExpired(shareInfo.expireTime)">
              <Loader2 v-if="saving" class="w-4 h-4 mr-2 animate-spin" />
              <Download v-else class="w-4 h-4 mr-2" />
              {{ isExpired(shareInfo.expireTime) ? "已过期，无法保存" : "保存到我的网盘" }}
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  </Teleport>
</template>
