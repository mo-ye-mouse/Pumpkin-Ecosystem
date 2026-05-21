<script setup lang="ts">
import { ChevronsDown } from "lucide-vue-next";
import Separator from "./ui/separator/Separator.vue";
</script>

<template>
  <footer id="footer" class="container py-24 pb-16 sm:py-32 sm:pb-24">
    <div class="p-10 bg-muted/50 dark:bg-card border rounded-2xl">
      <div class="grid grid-cols-2 md:grid-cols-4 xl:grid-cols-6 gap-x-12 gap-y-8">
        <div class="col-span-full xl:col-span-2">
          <a href="#" class="flex font-bold items-center">
            <ChevronsDown
              class="bg-gradient-to-tr from-primary via-primary/70 to-primary rounded-lg w-9 h-9 mr-2 border text-white"
            />
            <h3 class="text-2xl">校园工作台</h3>
          </a>
          <p class="text-sm text-muted-foreground mt-3 max-w-xs">
            校园一站式工作平台，提供网盘存储、二手交易、校园论坛等功能，助力高效学习与便捷生活。
          </p>
        </div>

        <div class="flex flex-col gap-2">
          <h3 class="font-bold text-lg">功能模块</h3>
          <div><a href="#modules" class="opacity-60 hover:opacity-100">工作台首页</a></div>
          <div><a href="#modules" class="opacity-60 hover:opacity-100">网盘</a></div>
          <div><a href="#modules" class="opacity-60 hover:opacity-100">二手交易区</a></div>
          <div><a href="#modules" class="opacity-60 hover:opacity-100">校园论坛</a></div>
        </div>

        <div class="flex flex-col gap-2">
          <h3 class="font-bold text-lg">使用帮助</h3>
          <div><a href="#how-it-works" class="opacity-60 hover:opacity-100">使用指南</a></div>
          <div><a href="#" class="opacity-60 hover:opacity-100">常见问题</a></div>
          <div><a href="#" class="opacity-60 hover:opacity-100">意见反馈</a></div>
        </div>

        <div class="flex flex-col gap-2">
          <h3 class="font-bold text-lg">关于</h3>
          <div><span class="opacity-60">校园工作台 v1.0</span></div>
          <div><span class="opacity-60">为师生打造的</span></div>
          <div><span class="opacity-60">一站式服务平台</span></div>
        </div>
      </div>

      <Separator class="my-6" />
      <section>
        <h3 class="text-sm text-center text-muted-foreground">
          &copy; 2026 校园工作台. All rights reserved.
        </h3>
      </section>
    </div>
  </footer>
</template>
