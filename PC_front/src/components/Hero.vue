<script setup lang="ts">
import { useRouter } from "vue-router";
import { useColorMode } from "@vueuse/core";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ArrowRight, ChevronsDown } from "lucide-vue-next";

const mode = useColorMode();
const router = useRouter();

function goWorkspace() {
  router.push("/workspace");
}
</script>

<template>
  <section class="container">
    <div class="grid place-items-center lg:max-w-screen-xl gap-8 mx-auto py-20 md:py-32">
      <div class="text-center space-y-8">
        <Badge variant="outline" class="text-sm py-2">
          <span class="mr-2 text-primary">
            <Badge>全新上线</Badge>
          </span>
          <span> 校园一站式工作平台 </span>
        </Badge>

        <div class="max-w-screen-md mx-auto text-center text-5xl md:text-6xl font-bold">
          <h1>
            欢迎来到
            <span class="text-transparent bg-gradient-to-r from-[#D247BF] to-primary bg-clip-text">
              校园工作台
            </span>
          </h1>
        </div>

        <p class="max-w-screen-sm mx-auto text-xl text-muted-foreground">
          网盘存储 · 二手交易 · 校园论坛 · 工作台首页 — 四个模块，一站式满足你的校园学习与生活需求。
        </p>

        <div class="space-y-4 md:space-y-0 md:space-x-4">
          <Button class="w-5/6 md:w-1/4 font-bold group/arrow" @click="goWorkspace">
            进入工作区
            <ArrowRight class="size-5 ml-2 group-hover/arrow:translate-x-1 transition-transform" />
          </Button>
        </div>
      </div>

      <div class="relative group mt-14 w-full max-w-[900px]">
        <div class="absolute -top-6 right-12 w-[90%] h-12 lg:h-[80%] bg-primary/50 blur-3xl rounded-full img-shadow-animation"></div>

        <div class="w-full mx-auto rounded-lg relative border border-t-2 border-t-primary/30 img-border-animation bg-card p-4 md:p-6 lg:p-8">
          <div class="grid grid-cols-2 md:grid-cols-4 gap-4">
            <div class="bg-muted/50 dark:bg-muted/20 rounded-lg p-4 text-center">
              <div class="text-3xl font-bold text-primary">4</div>
              <div class="text-xs text-muted-foreground mt-1">功能模块</div>
            </div>
            <div class="bg-muted/50 dark:bg-muted/20 rounded-lg p-4 text-center">
              <div class="text-3xl font-bold text-primary">∞</div>
              <div class="text-xs text-muted-foreground mt-1">网盘空间</div>
            </div>
            <div class="bg-muted/50 dark:bg-muted/20 rounded-lg p-4 text-center">
              <div class="text-3xl font-bold text-primary">24+</div>
              <div class="text-xs text-muted-foreground mt-1">闲置好物</div>
            </div>
            <div class="bg-muted/50 dark:bg-muted/20 rounded-lg p-4 text-center">
              <div class="text-3xl font-bold text-primary">8+</div>
              <div class="text-xs text-muted-foreground mt-1">论坛板块</div>
            </div>
          </div>
        </div>

        <div class="absolute bottom-0 left-0 w-full h-20 md:h-28 bg-gradient-to-b from-background/0 via-background/50 to-background rounded-lg"></div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.img-shadow-animation {
  animation-name: img-shadow-animation;
  animation-iteration-count: infinite;
  animation-duration: 2s;
  animation-timing-function: linear;
  animation-direction: alternate;
}

.img-border-animation {
  animation-name: img-border-animation;
  animation-iteration-count: infinite;
  animation-duration: 2s;
  animation-timing-function: linear;
  animation-direction: alternate;
}

@keyframes img-shadow-animation {
  from { opacity: 0.5; transform: translateY(30px); }
  to   { opacity: 1;   transform: translateY(0px); }
}

@keyframes img-border-animation {
  from { @apply border-t-primary/10; }
  to   { @apply border-t-primary/60; }
}
</style>
