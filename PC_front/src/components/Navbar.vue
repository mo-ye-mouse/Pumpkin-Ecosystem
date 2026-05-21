<script lang="ts" setup>
import { ref } from "vue";
import { useRouter } from "vue-router";

import { useColorMode } from "@vueuse/core";
const mode = useColorMode();
mode.value = "dark";
const router = useRouter();

import {
  NavigationMenu,
  NavigationMenuContent,
  NavigationMenuItem,
  NavigationMenuLink,
  NavigationMenuList,
  NavigationMenuTrigger,
} from "@/components/ui/navigation-menu";
import {
  Sheet,
  SheetContent,
  SheetFooter,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from "@/components/ui/sheet";

import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";

import { ChevronsDown, Menu } from "lucide-vue-next";
import ToggleTheme from "./ToggleTheme.vue";

interface ModuleProps {
  title: string;
  description: string;
}

const routeList: { href: string; label: string }[] = [
  { href: "#modules", label: "功能模块" },
  { href: "#how-it-works", label: "使用指南" },
  { href: "#footer", label: "关于我们" },
];

const moduleList: ModuleProps[] = [
  {
    title: "工作台首页",
    description: "快捷查看动态、空间使用情况和收藏信息，一站式掌控全局。",
  },
  {
    title: "网盘",
    description: "文件云端存储与管理，随时上传、下载、分类归档，安全可靠。",
  },
  {
    title: "二手交易区",
    description: "校园闲置物品交易平台，发布商品、浏览好物、绿色环保。",
  },
  {
    title: "校园论坛",
    description: "学习交流、生活分享、组队招募，共建活跃的校园社区。",
  },
];

const isOpen = ref<boolean>(false);

function goWorkspace() {
  router.push("/workspace");
}
</script>

<template>
  <header
    :class="{
      'shadow-light': mode === 'light',
      'shadow-dark': mode === 'dark',
      'w-[90%] md:w-[70%] lg:w-[75%] lg:max-w-screen-xl top-5 mx-auto sticky border z-40 rounded-2xl flex justify-between items-center p-2 bg-card shadow-md': true,
    }"
  >
    <a href="/" class="font-bold text-lg flex items-center">
      <ChevronsDown
        class="bg-gradient-to-tr from-primary via-primary/70 to-primary rounded-lg w-9 h-9 mr-2 border text-white"
      />
      校园工作台</a
    >
    <!-- Mobile -->
    <div class="flex items-center lg:hidden">
      <Sheet v-model:open="isOpen">
        <SheetTrigger as-child>
          <Menu @click="isOpen = true" class="cursor-pointer" />
        </SheetTrigger>

        <SheetContent
          side="left"
          class="flex flex-col justify-between rounded-tr-2xl rounded-br-2xl bg-card"
        >
          <div>
            <SheetHeader class="mb-4 ml-4">
              <SheetTitle class="flex items-center">
                <a href="/" class="flex items-center">
                  <ChevronsDown
                    class="bg-gradient-to-tr from-primary/70 via-primary to-primary/70 rounded-lg size-9 mr-2 border text-white"
                  />
                  校园工作台
                </a>
              </SheetTitle>
            </SheetHeader>

            <div class="flex flex-col gap-2">
              <Button
                v-for="{ href, label } in routeList"
                :key="label"
                as-child
                variant="ghost"
                class="justify-start text-base"
              >
                <a @click="isOpen = false" :href="href">
                  {{ label }}
                </a>
              </Button>

              <Separator class="my-2" />

              <Button
                variant="default"
                class="justify-start text-base"
                @click="isOpen = false; goWorkspace()"
              >
                进入工作区
              </Button>
            </div>
          </div>

          <SheetFooter class="flex-col sm:flex-col justify-start items-start">
            <Separator class="mb-2" />
            <ToggleTheme />
          </SheetFooter>
        </SheetContent>
      </Sheet>
    </div>

    <!-- Desktop -->
    <NavigationMenu class="hidden lg:block">
      <NavigationMenuList>
        <NavigationMenuItem>
          <NavigationMenuTrigger class="bg-card text-base">
            四大模块
          </NavigationMenuTrigger>
          <NavigationMenuContent>
            <div class="grid w-[600px] grid-cols-2 gap-5 p-4">
              <div class="flex items-center justify-center bg-primary/10 rounded-md">
                <ChevronsDown
                  class="bg-gradient-to-tr from-primary via-primary/70 to-primary rounded-lg w-16 h-16 border text-white"
                />
              </div>
              <ul class="flex flex-col gap-2">
                <li
                  v-for="{ title, description } in moduleList"
                  :key="title"
                  class="rounded-md p-3 text-sm hover:bg-muted cursor-pointer"
                >
                  <p class="mb-1 font-semibold leading-none text-foreground">
                    {{ title }}
                  </p>
                  <p class="line-clamp-2 text-muted-foreground">
                    {{ description }}
                  </p>
                </li>
              </ul>
            </div>
          </NavigationMenuContent>
        </NavigationMenuItem>

        <NavigationMenuItem>
          <NavigationMenuLink asChild>
            <Button
              v-for="{ href, label } in routeList"
              :key="label"
              as-child
              variant="ghost"
              class="justify-start text-base"
            >
              <a :href="href">{{ label }}</a>
            </Button>
          </NavigationMenuLink>
        </NavigationMenuItem>
      </NavigationMenuList>
    </NavigationMenu>

    <div class="hidden lg:flex">
      <ToggleTheme />

      <Button
        size="sm"
        variant="default"
        class="mr-2"
        @click="goWorkspace"
      >
        进入工作区
      </Button>
    </div>
  </header>
</template>

<style scoped>
.shadow-light {
  box-shadow: inset 0 0 5px rgba(0, 0, 0, 0.085);
}

.shadow-dark {
  box-shadow: inset 0 0 5px rgba(255, 255, 255, 0.141);
}
</style>
