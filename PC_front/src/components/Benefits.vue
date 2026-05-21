<script setup lang="ts">
import { useRouter } from "vue-router";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";

import { Home, HardDrive, ShoppingBag, GraduationCap, ArrowRight } from "lucide-vue-next";

interface ModuleProps {
  icon: string;
  title: string;
  description: string;
  features: string[];
}

const moduleList: ModuleProps[] = [
  {
    icon: "home",
    title: "工作台首页",
    description: "全局概览，快速掌握工作区动态与核心数据。",
    features: ["快捷统计卡片", "最近动态列表", "空间使用概览", "快速操作入口"],
  },
  {
    icon: "hardDrive",
    title: "网盘",
    description: "文件云端存储与管理，随时随地访问你的资料。",
    features: ["文件上传下载", "分类文件夹管理", "搜索与筛选", "存储空间监控"],
  },
  {
    icon: "shoppingBag",
    title: "二手交易区",
    description: "校园闲置物品交易，绿色环保、资源共享。",
    features: ["商品浏览搜索", "分类筛选", "收藏与留言", "发布闲置商品"],
  },
  {
    icon: "graduationCap",
    title: "校园论坛",
    description: "学习交流、生活分享，共建活跃的校园社区。",
    features: ["最新/热门浏览", "分类讨论板块", "帖子互动", "置顶公告"],
  },
];

const iconMap: Record<string, any> = {
  home: Home,
  hardDrive: HardDrive,
  shoppingBag: ShoppingBag,
  graduationCap: GraduationCap,
};

const router = useRouter();

function goWorkspace() {
  router.push("/workspace");
}
</script>

<template>
  <section id="modules" class="container py-24 sm:py-32">
    <div class="text-center mb-12">
      <h2 class="text-lg text-primary mb-2 tracking-wider">四大模块</h2>
      <h2 class="text-3xl md:text-4xl font-bold mb-4">一站式校园工作平台</h2>
      <p class="md:w-1/2 mx-auto text-xl text-muted-foreground">
        网盘、二手交易、校园论坛、工作台首页 — 四个模块无缝集成，满足你的学习与生活所需。
      </p>
    </div>

    <div class="grid md:grid-cols-2 lg:grid-cols-4 gap-6">
      <Card
        v-for="{ icon, title, description, features } in moduleList"
        :key="title"
        class="bg-muted/50 dark:bg-card hover:bg-background dark:hover:bg-background transition-all delay-75 group/card hover:shadow-md"
      >
        <CardHeader>
          <div class="p-3 rounded-xl bg-primary/10 w-fit mb-3 group-hover/card:bg-primary/20 transition-colors">
            <component :is="iconMap[icon]" class="size-7 text-primary" />
          </div>
          <CardTitle>{{ title }}</CardTitle>
          <p class="text-sm text-muted-foreground">{{ description }}</p>
        </CardHeader>
        <CardContent>
          <ul class="space-y-2">
            <li
              v-for="feature in features"
              :key="feature"
              class="flex items-center gap-2 text-sm text-muted-foreground"
            >
              <div class="w-1.5 h-1.5 rounded-full bg-primary flex-shrink-0"></div>
              {{ feature }}
            </li>
          </ul>
        </CardContent>
      </Card>
    </div>

    <div class="text-center mt-10">
      <Button size="lg" class="font-bold group/arrow" @click="goWorkspace">
        立即体验
        <ArrowRight class="size-5 ml-2 group-hover/arrow:translate-x-1 transition-transform" />
      </Button>
    </div>
  </section>
</template>
