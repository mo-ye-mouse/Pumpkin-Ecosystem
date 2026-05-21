<script setup lang="ts">
import { useRouter } from "vue-router";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ArrowRight } from "lucide-vue-next";

interface StepProps {
  badge: string;
  title: string;
  description: string;
}

const steps: StepProps[] = [
  {
    badge: "第一步",
    title: "注册并登录",
    description: "使用校园账号快速注册，一键登录即可进入工作区，所有数据安全加密。",
  },
  {
    badge: "第二步",
    title: "探索四大模块",
    description: "在左侧边栏切换首页、网盘、二手交易区和校园论坛，按需使用。",
  },
  {
    badge: "第三步",
    title: "上传与分享",
    description: "将文件上传至网盘，或发布闲置商品，在论坛发帖互动，让校园资源流动起来。",
  },
  {
    badge: "第四步",
    title: "随时随地访问",
    description: "云端存储，多端同步，无论在校内还是校外，都能轻松访问你的工作区。",
  },
];

const router = useRouter();

function goWorkspace() {
  router.push("/workspace");
}
</script>

<template>
  <section id="how-it-works" class="container py-24 sm:py-32">
    <div class="text-center mb-14">
      <h2 class="text-lg text-primary text-center mb-2 tracking-wider">使用指南</h2>
      <h2 class="text-3xl md:text-4xl text-center font-bold">
        四步上手，轻松开始
      </h2>
    </div>

    <div class="lg:w-[80%] mx-auto relative">
      <div
        v-for="({ badge, title, description }, index) in steps"
        :key="title"
        :class="['flex mb-8 items-center', { 'flex-row-reverse': index % 2 !== 0 }]"
      >
        <Card class="h-full bg-transparent border-0 shadow-none">
          <CardHeader>
            <div class="pb-4">
              <Badge>{{ badge }}</Badge>
            </div>
            <CardTitle>{{ title }}</CardTitle>
          </CardHeader>
          <CardContent class="text-muted-foreground w-[80%]">
            {{ description }}
          </CardContent>
        </Card>

        <div
          class="w-[150px] md:w-[250px] lg:w-[300px] mx-auto flex items-center justify-center"
        >
          <div
            class="w-20 h-20 md:w-28 md:h-28 rounded-full bg-primary/20 flex items-center justify-center text-3xl md:text-4xl font-bold text-primary"
          >
            {{ index + 1 }}
          </div>
        </div>

        <div
          :class="[
            '-z-10 absolute right-0 w-44 h-72 lg:w-64 lg:h-80 rounded-full bg-primary/15 dark:bg-primary/10 blur-3xl',
            { 'left-0': index % 2 !== 0 },
          ]"
        ></div>
      </div>
    </div>

    <div class="text-center mt-10">
      <Button size="lg" class="font-bold group/arrow" @click="goWorkspace">
        开始使用
        <ArrowRight class="size-5 ml-2 group-hover/arrow:translate-x-1 transition-transform" />
      </Button>
    </div>
  </section>
</template>
