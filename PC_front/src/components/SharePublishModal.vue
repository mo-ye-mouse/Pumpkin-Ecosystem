<script lang="ts" setup>
import { ref } from "vue";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Share2, X, Loader2 } from "lucide-vue-next";
import { createShare } from "@/api/backend";

const emit = defineEmits<{
  (e: "close"): void;
  (e: "published"): void;
}>();

const fileId = ref("");
const expireDays = ref<number>(7);
const loading = ref(false);
const error = ref("");

async function handlePublish() {
  const id = parseInt(fileId.value);
  if (!id || id <= 0) { error.value = "请输入有效的文件ID"; return; }
  loading.value = true;
  error.value = "";
  try {
    await createShare(id, 1, expireDays.value || null);
    emit("published");
  } catch (e: any) {
    error.value = e.message || "发布失败";
  } finally { loading.value = false; }
}
</script>

<template>
  <Teleport to="body">
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50" @click.self="emit('close')">
      <Card class="w-full max-w-[400px] mx-4 relative">
        <button @click="emit('close')" class="absolute right-4 top-4 text-muted-foreground hover:text-foreground"><X class="w-4 h-4" /></button>
        <CardHeader>
          <CardTitle class="text-lg">发布分享</CardTitle>
          <CardDescription>输入文件ID并设置过期时间</CardDescription>
        </CardHeader>
        <CardContent>
          <form @submit.prevent="handlePublish" class="space-y-4">
            <div class="space-y-2">
              <Label for="fid">文件ID</Label>
              <Input id="fid" v-model="fileId" type="number" placeholder="输入文件ID" :disabled="loading" />
            </div>
            <div class="space-y-2">
              <Label for="expire">过期时间</Label>
              <select id="expire" v-model="expireDays" class="flex h-10 w-full rounded-md border border-input bg-background px-3 py-2 text-sm" :disabled="loading">
                <option :value="1">1 天</option>
                <option :value="7">7 天</option>
                <option :value="30">30 天</option>
                <option :value="0">永久有效</option>
              </select>
            </div>
            <div v-if="error" class="text-sm text-destructive bg-destructive/10 rounded-lg p-3">{{ error }}</div>
            <Button type="submit" class="w-full" :disabled="loading">
              <Loader2 v-if="loading" class="w-4 h-4 mr-2 animate-spin" />
              <Share2 v-else class="w-4 h-4 mr-2" />
              发布分享
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  </Teleport>
</template>
