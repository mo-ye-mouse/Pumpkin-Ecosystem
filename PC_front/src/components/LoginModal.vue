<script lang="ts" setup>
import { ref } from "vue";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Loader2, LogIn, X } from "lucide-vue-next";
import { loginToCas, scrapeSchedule, saveAuth } from "@/api/schedule";

const emit = defineEmits<{
  (e: "close"): void;
  (e: "login-success"): void;
}>();

const username = ref("");
const password = ref("");
const loading = ref(false);
const error = ref("");
const step = ref<"login" | "scraping">("login");

async function handleLogin() {
  if (!username.value || !password.value) {
    error.value = "请输入用户名和密码";
    return;
  }

  loading.value = true;
  error.value = "";
  step.value = "login";

  try {
    // 发送明文密码，后端进行 RSA 加密并完成 CAS 登录
    step.value = "login";

    const loginResult = await loginToCas({
      username: username.value,
      password: password.value,
    });

    // 判断登录是否成功（code === 200）
    if (loginResult.code !== 200 || !loginResult.data) {
      throw new Error(loginResult.message || "CAS登录失败，请检查账号密码");
    }

    // 登录成功 → 保存课表数据（loginResult.data 已包含 schedule）
    step.value = "scraping";

    const schedule = loginResult.data.schedule || [];
    const auth = {
      username: username.value,
      password: password.value,
      tgt: loginResult.data.tgt,
      st: loginResult.data.st,
      schedule,
      savedAt: new Date().toISOString(),
    };
    saveAuth(auth);

    if (schedule.length > 0) {
      window.dispatchEvent(new CustomEvent("schedule-updated", { detail: schedule }));
    }

    emit("login-success");
  } catch (e: any) {
    error.value = e.message || "登录失败，请检查账号密码";
  } finally {
    loading.value = false;
    step.value = "login";
  }
}
</script>

<template>
  <Teleport to="body">
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50" @click.self="emit('close')">
      <Card class="w-full max-w-[420px] mx-4 relative animate-in fade-in zoom-in-95 duration-200">
        <button
          @click="emit('close')"
          class="absolute right-4 top-4 text-muted-foreground hover:text-foreground transition-colors"
        >
          <X class="w-4 h-4" />
        </button>

        <CardHeader>
          <CardTitle class="text-xl">登录校园账号</CardTitle>
          <CardDescription>
            使用教务系统账号登录，自动同步课表信息
          </CardDescription>
        </CardHeader>

        <CardContent>
          <form @submit.prevent="handleLogin" class="space-y-4">
            <div class="space-y-2">
              <Label for="username">学号</Label>
              <Input
                id="username"
                v-model="username"
                placeholder="请输入学号"
                :disabled="loading"
                autocomplete="username"
              />
            </div>

            <div class="space-y-2">
              <Label for="password">密码</Label>
              <Input
                id="password"
                v-model="password"
                type="password"
                placeholder="请输入密码"
                :disabled="loading"
                autocomplete="current-password"
              />
            </div>

            <div v-if="error" class="text-sm text-destructive bg-destructive/10 rounded-lg p-3">
              {{ error }}
            </div>

            <div v-if="loading" class="text-sm text-muted-foreground flex items-center gap-2">
              <Loader2 class="w-4 h-4 animate-spin" />
              {{ step === "login" ? "正在登录..." : "正在同步课表..." }}
            </div>

            <Button type="submit" class="w-full" :disabled="loading">
              <LogIn class="w-4 h-4 mr-2" />
              {{ loading ? "请稍候..." : "登录" }}
            </Button>

            <p class="text-xs text-muted-foreground text-center">
              登录后你的账号信息将加密存储于本地浏览器，不会被上传至第三方服务器
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  </Teleport>
</template>
