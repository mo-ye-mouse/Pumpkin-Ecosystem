<script lang="ts" setup>
import { ref, onMounted } from "vue";
import { useRouter } from "vue-router";
import { useColorMode } from "@vueuse/core";
import {
  Home,
  HardDrive,
  ShoppingBag,
  GraduationCap,
  ArrowLeft,
  User,
  Cloud,
  Share2,
  Trash2,
  ArrowUpFromLine,
  Network,
  ChevronDown,
  ChevronRight,
} from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { ScrollArea } from "@/components/ui/scroll-area";
import { Separator } from "@/components/ui/separator";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import ToggleTheme from "@/components/ToggleTheme.vue";
import LoginModal from "@/components/LoginModal.vue";
import WebLoginModal from "@/components/WebLoginModal.vue";
import SharePublishModal from "@/components/SharePublishModal.vue";
import SearchShareModal from "@/components/SearchShareModal.vue";
import WorkspaceHome from "@/views/workspace/WorkspaceHome.vue";
import WorkspaceNetDisk from "@/views/workspace/WorkspaceNetDisk.vue";
import WorkspaceShare from "@/views/workspace/WorkspaceShare.vue";
import WorkspaceRecycle from "@/views/workspace/WorkspaceRecycle.vue";
import WorkspaceTransfer from "@/views/workspace/WorkspaceTransfer.vue";
import WorkspaceTrade from "@/views/workspace/WorkspaceTrade.vue";
import WorkspaceForum from "@/views/workspace/WorkspaceForum.vue";
import WorkspaceChord from "@/views/workspace/WorkspaceChord.vue";
import { getAuth, clearAuth } from "@/api/schedule";
import { isWebLoggedIn, webAuth, clearWebAuth } from "@/api/backend";

const mode = useColorMode();
const router = useRouter();

type Section = "home" | "netdisk" | "netdisk_files" | "netdisk_share" | "netdisk_recycle" | "netdisk_transfer" | "trade" | "forum" | "chord";

const showLoginModal = ref(false);     // CAS课表登录
const showWebLoginModal = ref(false);  // 网站账号登录
const showPublishModal = ref(false);
const showSearchModal = ref(false);
const loggedIn = ref(false);           // CAS登录状态
const username = ref("");              // CAS用户名
const webDisplayName = ref("");        // 网站用户名

interface SidebarItem { id: Section; label: string; icon: any; children?: { id: Section; label: string; icon: any }[]; }

const sidebarItems = ref<SidebarItem[]>([
  { id: "home", label: "首页", icon: Home },
  {
    id: "netdisk", label: "网盘", icon: HardDrive,
    children: [
      { id: "netdisk_files", label: "全部文件", icon: HardDrive },
      { id: "netdisk_share", label: "分享", icon: Share2 },
      { id: "netdisk_recycle", label: "回收站", icon: Trash2 },
      { id: "netdisk_transfer", label: "传输详情", icon: ArrowUpFromLine },
    ],
  },
  { id: "trade", label: "二手交易区", icon: ShoppingBag },
  { id: "forum", label: "校园论坛", icon: GraduationCap },
  { id: "chord", label: "分布式网络", icon: Network },
]);

const netdiskExpanded = ref(true);
const activeSection = ref<Section>("home");

function goHome() {
  router.push("/");
}

// CAS登录
function openCasLogin() {
  showLoginModal.value = true;
}

function onCasLoginSuccess() {
  showLoginModal.value = false;
  loggedIn.value = true;
  const auth = getAuth();
  if (auth) username.value = auth.username;
}

function handleCasLogout() {
  clearAuth();
  loggedIn.value = false;
  username.value = "";
}

// 网站账号登录
function openWebLogin() {
  showWebLoginModal.value = true;
}

function onWebLoginSuccess() {
  showWebLoginModal.value = false;
  updateWebDisplayName();
}

function handleWebLogout() {
  clearWebAuth();
  webDisplayName.value = "";
}

function updateWebDisplayName() {
  if (isWebLoggedIn.value && webAuth.value) {
    webDisplayName.value = webAuth.value.username || webAuth.value.email || "已登录";
  }
}

onMounted(() => {
  // CAS状态
  const auth = getAuth();
  if (auth) {
    loggedIn.value = true;
    username.value = auth.username;
  }
  // 网站账号状态
  updateWebDisplayName();
});
</script>

<template>
  <div class="flex h-screen overflow-hidden bg-background text-foreground">
    <!-- Sidebar -->
    <aside class="w-64 flex-shrink-0 border-r border-border bg-card flex flex-col">
      <!-- Avatars & Brand -->
      <div class="p-4 pb-2">
        <div class="flex items-center justify-between mb-3">
          <button @click="goHome" class="flex items-center gap-2 text-lg font-bold">
            <span>工作区</span>
          </button>
          <ToggleTheme />
        </div>
        <div class="flex items-center gap-3">
          <!-- Round avatar: CAS课表登录 -->
          <button @click="openCasLogin" :title="loggedIn ? '课表已同步' : '点击登录同步课表'">
            <Avatar class="w-9 h-9 cursor-pointer hover:ring-2 hover:ring-primary transition-all rounded-full">
              <AvatarFallback class="bg-primary/15 text-primary text-sm font-semibold">
                <User v-if="!loggedIn" class="w-5 h-5" />
                <span v-else>{{ username.slice(-4) }}</span>
              </AvatarFallback>
            </Avatar>
          </button>
          <!-- Square avatar: 网站账号登录 -->
          <button @click="openWebLogin" :title="isWebLoggedIn ? '网盘已登录' : '点击登录网盘'">
            <Avatar class="w-9 h-9 cursor-pointer hover:ring-2 hover:ring-primary transition-all rounded-md" shape="square">
              <AvatarFallback class="bg-primary/15 text-primary text-sm font-semibold">
                <Cloud v-if="!isWebLoggedIn" class="w-5 h-5" />
                <span v-else>{{ (webDisplayName || webAuth?.email || 'U').slice(0, 2).toUpperCase() }}</span>
              </AvatarFallback>
            </Avatar>
          </button>
        </div>
        <div class="flex items-center gap-2 mt-1.5 text-[10px] text-muted-foreground">
          <span :class="loggedIn ? 'text-green-500' : ''">{{ loggedIn ? '课表' : '未登录课表' }}</span>
          <span>·</span>
          <span :class="isWebLoggedIn ? 'text-green-500' : ''">{{ isWebLoggedIn ? (webDisplayName || '网盘') : '未登录网盘' }}</span>
        </div>
      </div>

      <Separator />

      <!-- Navigation -->
      <nav class="flex-1 p-3">
        <ScrollArea class="h-full">
          <ul class="space-y-1">
            <li v-for="item in sidebarItems" :key="item.id">
              <!-- Item without children -->
              <template v-if="!item.children">
                <button
                  @click="activeSection = item.id"
                  :class="[
                    'w-full flex items-center gap-3 px-4 py-2.5 rounded-lg text-sm font-medium transition-colors',
                    activeSection === item.id
                      ? 'bg-primary/15 text-primary'
                      : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                  ]"
                >
                  <component :is="item.icon" class="w-5 h-5 flex-shrink-0" />
                  {{ item.label }}
                </button>
              </template>
              <!-- Item with children -->
              <template v-else>
                <button
                  @click="netdiskExpanded = !netdiskExpanded"
                  :class="[
                    'w-full flex items-center gap-3 px-4 py-2.5 rounded-lg text-sm font-medium transition-colors',
                    activeSection.startsWith('netdisk')
                      ? 'bg-primary/15 text-primary'
                      : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                  ]"
                >
                  <component :is="item.icon" class="w-5 h-5 flex-shrink-0" />
                  <span class="flex-1 text-left">{{ item.label }}</span>
                  <component :is="netdiskExpanded ? ChevronDown : ChevronRight" class="w-4 h-4" />
                </button>
                <div v-if="netdiskExpanded" class="ml-3 mt-1 space-y-0.5 border-l border-border pl-2">
                  <button
                    v-for="child in item.children"
                    :key="child.id"
                    @click="activeSection = child.id"
                    :class="[
                      'w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-xs font-medium transition-colors',
                      activeSection === child.id
                        ? 'bg-primary/15 text-primary'
                        : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                    ]"
                  >
                    <component :is="child.icon" class="w-4 h-4 flex-shrink-0" />
                    {{ child.label }}
                  </button>
                </div>
              </template>
            </li>
          </ul>
        </ScrollArea>
      </nav>

      <!-- Back to main site -->
      <div class="p-3 border-t border-border space-y-2">
        <div v-if="loggedIn" class="flex items-center justify-between px-2">
          <span class="text-xs text-muted-foreground truncate max-w-[120px]">课表: {{ username }}</span>
          <button @click="handleCasLogout" class="text-xs text-muted-foreground hover:text-destructive transition-colors">退出</button>
        </div>
        <div v-if="isWebLoggedIn" class="flex items-center justify-between px-2">
          <span class="text-xs text-muted-foreground truncate max-w-[120px]">网盘: {{ webDisplayName || webAuth?.email }}</span>
          <button @click="handleWebLogout" class="text-xs text-muted-foreground hover:text-destructive transition-colors">退出</button>
        </div>
        <Button variant="ghost" size="sm" class="w-full justify-start text-muted-foreground" @click="goHome">
          <ArrowLeft class="w-4 h-4 mr-2" />
          返回首页
        </Button>
      </div>
    </aside>

    <!-- Main Content -->
    <main class="flex-1 overflow-auto">
      <div class="p-6 lg:p-10 max-w-5xl mx-auto">
        <WorkspaceHome v-if="activeSection === 'home'" />
        <WorkspaceNetDisk v-else-if="activeSection === 'netdisk' || activeSection === 'netdisk_files'" />
        <WorkspaceShare v-else-if="activeSection === 'netdisk_share'" />
        <WorkspaceRecycle v-else-if="activeSection === 'netdisk_recycle'" />
        <WorkspaceTransfer v-else-if="activeSection === 'netdisk_transfer'" />
        <WorkspaceTrade v-else-if="activeSection === 'trade'" />
        <WorkspaceForum v-else-if="activeSection === 'forum'" />
        <WorkspaceChord v-else-if="activeSection === 'chord'" />
      </div>
    </main>

    <!-- CAS课表登录 Modal -->
    <LoginModal
      v-if="showLoginModal"
      @close="showLoginModal = false"
      @login-success="onCasLoginSuccess"
    />

    <!-- 网站账号登录 Modal -->
    <WebLoginModal
      v-if="showWebLoginModal"
      @close="showWebLoginModal = false"
      @login-success="onWebLoginSuccess"
    />

    <!-- 发布分享 Modal -->
    <SharePublishModal
      v-if="showPublishModal"
      @close="showPublishModal = false"
      @published="showPublishModal = false"
    />

    <!-- 搜索分享 Modal -->
    <SearchShareModal
      v-if="showSearchModal"
      @close="showSearchModal = false"
    />
  </div>
</template>
