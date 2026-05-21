<script lang="ts" setup>
import { ref } from "vue";
import { MessageSquare, Pin, Flame, Eye, Clock, ThumbsUp, MessageCircle } from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Separator } from "@/components/ui/separator";

const activeTab = ref("latest");

const pinnedPosts = ref([
  {
    title: "📢 校园论坛使用规范（必读）",
    author: "管理员",
    time: "置顶",
    replies: 45,
    views: 2300,
    pinned: true,
  },
  {
    title: "📅 2026年夏季学期校历及重要通知",
    author: "教务处",
    time: "置顶",
    replies: 12,
    views: 1560,
    pinned: true,
  },
]);

const posts = ref([
  {
    title: "求问：数据库期末项目有什么好点子？",
    author: "计科小透明",
    time: "15 分钟前",
    category: "学习交流",
    replies: 23,
    views: 345,
    likes: 8,
    hot: true,
  },
  {
    title: "周末图书馆自习室开放时间调整",
    author: "图书馆君",
    time: "1 小时前",
    category: "校园公告",
    replies: 5,
    views: 189,
    likes: 3,
    hot: false,
  },
  {
    title: "出全新高数教材（第六版）带习题册",
    author: "毕业学长",
    time: "2 小时前",
    category: "二手教材",
    replies: 8,
    views: 120,
    likes: 2,
    hot: false,
  },
  {
    title: "有人想组队参加黑客松吗？缺后端队友",
    author: "全栈小白",
    time: "3 小时前",
    category: "组队招募",
    replies: 15,
    views: 278,
    likes: 12,
    hot: true,
  },
  {
    title: "食堂三楼新开的麻辣烫测评🍜",
    author: "吃货一号",
    time: "5 小时前",
    category: "校园生活",
    replies: 32,
    views: 567,
    likes: 25,
    hot: true,
  },
  {
    title: "【求助】校园网VPN连不上怎么办",
    author: "网络小白",
    time: "6 小时前",
    category: "技术求助",
    replies: 7,
    views: 98,
    likes: 1,
    hot: false,
  },
  {
    title: "有没有羽毛球群？求拉🚀",
    author: "羽球爱好者",
    time: "8 小时前",
    category: "社团活动",
    replies: 11,
    views: 156,
    likes: 4,
    hot: false,
  },
  {
    title: "推荐一个超好用的笔记软件 Obsidian",
    author: "效率达人",
    time: "1 天前",
    category: "经验分享",
    replies: 19,
    views: 412,
    likes: 34,
    hot: true,
  },
]);

const categories = ref([
  "全部",
  "校园公告",
  "学习交流",
  "校园生活",
  "组队招募",
  "技术求助",
  "经验分享",
  "二手教材",
  "社团活动",
]);

const selectedCategory = ref("全部");
</script>

<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold">校园论坛</h1>
        <p class="text-sm text-muted-foreground mt-1">
          交流学习、分享生活、互帮互助
        </p>
      </div>
      <Button>
        <MessageSquare class="w-4 h-4 mr-2" />
        发帖
      </Button>
    </div>

    <!-- Tabs -->
    <div class="flex gap-1">
      <Button
        variant="ghost"
        size="sm"
        :class="{ 'bg-primary/15 text-primary': activeTab === 'latest' }"
        @click="activeTab = 'latest'"
      >
        <Clock class="w-4 h-4 mr-1.5" />
        最新
      </Button>
      <Button
        variant="ghost"
        size="sm"
        :class="{ 'bg-primary/15 text-primary': activeTab === 'hot' }"
        @click="activeTab = 'hot'"
      >
        <Flame class="w-4 h-4 mr-1.5" />
        热门
      </Button>
    </div>

    <!-- Categories -->
    <div class="flex items-center gap-2 flex-wrap">
      <Button
        v-for="cat in categories"
        :key="cat"
        variant="ghost"
        size="sm"
        :class="{ 'bg-primary/15 text-primary': selectedCategory === cat }"
        @click="selectedCategory = cat"
      >
        {{ cat }}
      </Button>
    </div>

    <Separator />

    <!-- Pinned Posts -->
    <div
      v-if="pinnedPosts.length"
      class="bg-muted/30 border border-border rounded-lg divide-y divide-border"
    >
      <div
        v-for="post in pinnedPosts"
        :key="post.title"
        class="flex items-center gap-3 p-4 cursor-pointer hover:bg-muted/50 transition-colors"
      >
        <Pin class="w-4 h-4 text-primary flex-shrink-0" />
        <div class="flex-1 min-w-0">
          <div class="flex items-center gap-2">
            <span class="text-sm font-semibold truncate">{{ post.title }}</span>
            <Badge variant="default" class="text-[10px] px-1.5 py-0">置顶</Badge>
          </div>
          <p class="text-xs text-muted-foreground mt-0.5">
            {{ post.author }} · {{ post.replies }} 回复 · {{ post.views }} 浏览
          </p>
        </div>
      </div>
    </div>

    <!-- Posts List -->
    <div class="border border-border rounded-lg divide-y divide-border">
      <div
        v-for="post in posts"
        :key="post.title"
        class="p-4 cursor-pointer hover:bg-muted/50 transition-colors"
      >
        <div class="flex items-start gap-3">
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2">
              <span class="text-sm font-medium truncate">{{ post.title }}</span>
              <Badge
                v-if="post.hot"
                variant="outline"
                class="text-[10px] px-1.5 py-0 border-orange-500 text-orange-500"
              >
                <Flame class="w-3 h-3 mr-0.5" />
                热
              </Badge>
            </div>
            <div class="flex items-center gap-3 text-xs text-muted-foreground mt-1.5">
              <span class="flex items-center gap-1">
                <MessageCircle class="w-3 h-3" />
                {{ post.replies }}
              </span>
              <span class="flex items-center gap-1">
                <Eye class="w-3 h-3" />
                {{ post.views }}
              </span>
              <span class="flex items-center gap-1">
                <ThumbsUp class="w-3 h-3" />
                {{ post.likes }}
              </span>
              <Badge variant="secondary" class="text-[10px] px-1.5 py-0">
                {{ post.category }}
              </Badge>
              <span>{{ post.author }} · {{ post.time }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>
