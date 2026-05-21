<script lang="ts" setup>
import { ref, watch } from "vue";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Loader2, LogIn, UserPlus, X, Sparkles } from "lucide-vue-next";
import { webLogin, sendVerificationCode, registerUser, saveWebAuth } from "@/api/backend";

const emit = defineEmits<{
  (e: "close"): void;
  (e: "login-success"): void;
}>();

const activeTab = ref<"login" | "register">("login");

// Login form
const loginUsername = ref("");
const loginPassword = ref("");

// Register form
const regEmail = ref("");
const regPassword = ref("");
const regNickName = ref("");
const regCode = ref("");

const loading = ref(false);
const error = ref("");
const codeSent = ref(false);
const countdown = ref(0);

let timer: ReturnType<typeof setInterval> | null = null;

watch(activeTab, () => {
  error.value = "";
  loading.value = false;
  codeSent.value = false;
  if (timer) clearInterval(timer);
  countdown.value = 0;
});

async function handleLogin() {
  if (!loginUsername.value || !loginPassword.value) {
    error.value = "请输入邮箱和密码";
    return;
  }
  loading.value = true;
  error.value = "";
  try {
    const result = await webLogin(loginUsername.value, loginPassword.value);
    saveWebAuth({
      token: result.token,
      userId: result.userId,
      username: result.username,
      email: loginUsername.value,
    });
    emit("login-success");
  } catch (e: any) {
    error.value = e.message || "登录失败";
  } finally {
    loading.value = false;
  }
}

async function handleSendCode() {
  if (!regEmail.value) {
    error.value = "请输入邮箱";
    return;
  }
  error.value = "";
  loading.value = true;
  try {
    await sendVerificationCode(regEmail.value);
    codeSent.value = true;
    countdown.value = 60;
    timer = setInterval(() => {
      countdown.value--;
      if (countdown.value <= 0 && timer) {
        clearInterval(timer);
        timer = null;
      }
    }, 1000);
  } catch (e: any) {
    error.value = e.message || "发送验证码失败，请检查邮箱是否正确";
  } finally {
    loading.value = false;
  }
}

async function handleRegister() {
  if (!regEmail.value || !regPassword.value || !regCode.value || !regNickName.value) {
    error.value = "请填写所有注册信息";
    return;
  }
  if (regPassword.value.length < 6) {
    error.value = "密码长度至少6位";
    return;
  }
  loading.value = true;
  error.value = "";
  try {
    await registerUser(regEmail.value, regPassword.value, regCode.value, regNickName.value);
    // Auto-fill login form
    loginUsername.value = regEmail.value;
    loginPassword.value = regPassword.value;
    activeTab.value = "login";
    error.value = "注册成功，请登录";
  } catch (e: any) {
    error.value = e.message || "注册失败";
  } finally {
    loading.value = false;
  }
}

function close() {
  if (timer) clearInterval(timer);
  emit("close");
}
</script>

<template>
  <Teleport to="body">
    <div class="fixed inset-0 z-50 flex items-center justify-center bg-black/50" @click.self="close">
      <Card class="w-full max-w-[420px] mx-4 relative animate-in fade-in zoom-in-95 duration-200">
        <button @click="close" class="absolute right-4 top-4 text-muted-foreground hover:text-foreground transition-colors">
          <X class="w-4 h-4" />
        </button>

        <CardHeader class="pb-3">
          <CardTitle class="text-xl">校园网盘账号</CardTitle>
          <CardDescription>登录后可使用网盘存储与管理功能</CardDescription>
        </CardHeader>

        <CardContent>
          <!-- Tab Switcher -->
          <div class="flex mb-4 border border-border rounded-lg overflow-hidden">
            <button
              class="flex-1 py-2 text-sm font-medium transition-colors"
              :class="activeTab === 'login' ? 'bg-primary text-primary-foreground' : 'bg-muted text-muted-foreground hover:bg-muted/80'"
              @click="activeTab = 'login'"
            >
              <LogIn class="w-3.5 h-3.5 inline mr-1" />登录
            </button>
            <button
              class="flex-1 py-2 text-sm font-medium transition-colors"
              :class="activeTab === 'register' ? 'bg-primary text-primary-foreground' : 'bg-muted text-muted-foreground hover:bg-muted/80'"
              @click="activeTab = 'register'"
            >
              <UserPlus class="w-3.5 h-3.5 inline mr-1" />注册
            </button>
          </div>

          <!-- Login Form -->
          <form v-if="activeTab === 'login'" @submit.prevent="handleLogin" class="space-y-4">
            <div class="space-y-2">
              <Label for="login-email">邮箱</Label>
              <Input id="login-email" v-model="loginUsername" type="email" placeholder="请输入邮箱" :disabled="loading" autocomplete="email" />
            </div>
            <div class="space-y-2">
              <Label for="login-password">密码</Label>
              <Input id="login-password" v-model="loginPassword" type="password" placeholder="请输入密码" :disabled="loading" autocomplete="current-password" />
            </div>

            <div v-if="error && activeTab === 'login'" :class="['text-sm rounded-lg p-3', error.includes('成功') ? 'text-green-600 dark:text-green-400 bg-green-500/10' : 'text-destructive bg-destructive/10']">
              {{ error }}
            </div>

            <Button type="submit" class="w-full" :disabled="loading">
              <Loader2 v-if="loading" class="w-4 h-4 mr-2 animate-spin" />
              <LogIn v-else class="w-4 h-4 mr-2" />
              {{ loading ? "登录中..." : "登录" }}
            </Button>
          </form>

          <!-- Register Form -->
          <form v-if="activeTab === 'register'" @submit.prevent="handleRegister" class="space-y-4">
            <div class="space-y-2">
              <Label for="reg-nickname">昵称</Label>
              <Input id="reg-nickname" v-model="regNickName" placeholder="给自己取个名字" :disabled="loading" />
            </div>
            <div class="space-y-2">
              <Label for="reg-email">邮箱</Label>
              <Input id="reg-email" v-model="regEmail" type="email" placeholder="请输入邮箱" :disabled="loading" autocomplete="email" />
            </div>
            <div class="space-y-2">
              <Label for="reg-password">密码</Label>
              <Input id="reg-password" v-model="regPassword" type="password" placeholder="至少6位密码" :disabled="loading" autocomplete="new-password" />
            </div>
            <div class="space-y-2">
              <Label for="reg-code">验证码</Label>
              <div class="flex gap-2">
                <Input id="reg-code" v-model="regCode" placeholder="请输入验证码" :disabled="loading" class="flex-1" />
                <Button type="button" variant="outline" class="shrink-0" :disabled="loading || codeSent || countdown > 0" @click="handleSendCode">
                  {{ countdown > 0 ? `${countdown}s` : codeSent ? "已发送" : "发送验证码" }}
                </Button>
              </div>
            </div>

            <div v-if="error && activeTab === 'register'" :class="['text-sm rounded-lg p-3', error.includes('成功') ? 'text-green-600 dark:text-green-400 bg-green-500/10' : 'text-destructive bg-destructive/10']">
              {{ error }}
            </div>

            <Button type="submit" class="w-full" :disabled="loading">
              <Loader2 v-if="loading" class="w-4 h-4 mr-2 animate-spin" />
              <Sparkles v-else class="w-4 h-4 mr-2" />
              {{ loading ? "注册中..." : "注册" }}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  </Teleport>
</template>
