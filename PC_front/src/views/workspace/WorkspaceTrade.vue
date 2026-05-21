<script lang="ts" setup>
import { ref } from "vue";
import { Search, Tag, MapPin, Clock, Heart, MessageCircle, Eye, ShoppingBag } from "lucide-vue-next";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@/components/ui/card";
import { Separator } from "@/components/ui/separator";

const searchQuery = ref("");
const selectedCategory = ref("全部");

const categories = ["全部", "电子产品", "家具", "书籍", "服饰", "运动户外", "其他"];

const listings = ref([
  {
    title: "MacBook Pro 2023 14寸",
    price: "¥8,999",
    category: "电子产品",
    location: "上海",
    time: "2小时前",
    description: "9成新，M2芯片，16GB+512GB，电池循环50次，箱说齐全。",
    tags: ["笔记本电脑", "Apple"],
    likes: 12,
    views: 234,
  },
  {
    title: "北欧风实木书桌",
    price: "¥450",
    category: "家具",
    location: "北京",
    time: "5小时前",
    description: "使用1年，搬家转让，桌面宽敞，带抽屉，自提优先。",
    tags: ["书桌", "实木"],
    likes: 8,
    views: 156,
  },
  {
    title: "编程入门书籍套装",
    price: "¥80",
    category: "书籍",
    location: "深圳",
    time: "1天前",
    description: "含Python/JavaScript/数据库入门，共6本，9成新。",
    tags: ["编程", "IT"],
    likes: 5,
    views: 89,
  },
  {
    title: "全新始祖鸟冲锋衣",
    price: "¥1,200",
    category: "服饰",
    location: "广州",
    time: "2天前",
    description: "全新带吊牌，买小了未穿，M码，GTX面料。",
    tags: ["户外", "冲锋衣"],
    likes: 15,
    views: 312,
  },
  {
    title: "AirPods Pro 2 代",
    price: "¥680",
    category: "电子产品",
    location: "杭州",
    time: "3天前",
    description: "国行正品，使用半年，功能正常，附送全新耳塞套。",
    tags: ["耳机", "Apple"],
    likes: 20,
    views: 445,
  },
  {
    title: "尤尼克斯羽毛球拍",
    price: "¥350",
    category: "运动户外",
    location: "成都",
    time: "4天前",
    description: "天斧100zz，拉线2次，有轻微使用痕迹，送手胶。",
    tags: ["羽毛球", "Yonex"],
    likes: 6,
    views: 178,
  },
]);
</script>

<template>
  <div class="space-y-6">
    <!-- Header -->
    <div class="flex items-center justify-between">
      <div>
        <h1 class="text-2xl font-bold">二手交易区</h1>
        <p class="text-sm text-muted-foreground mt-1">
          发现附近的闲置好物，绿色环保交易
        </p>
      </div>
      <Button>
        <Tag class="w-4 h-4 mr-2" />
        发布闲置
      </Button>
    </div>

    <!-- Search & Filter -->
    <div class="flex flex-col sm:flex-row gap-3">
      <div class="relative flex-1">
        <Search class="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" />
        <Input
          v-model="searchQuery"
          placeholder="搜索商品..."
          class="pl-10"
        />
      </div>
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

    <!-- Listings Grid -->
    <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <Card
        v-for="listing in listings"
        :key="listing.title"
        class="overflow-hidden hover:shadow-md transition-shadow cursor-pointer"
      >
        <div class="aspect-video bg-muted flex items-center justify-center">
          <ShoppingBag class="w-12 h-12 text-muted-foreground/40" />
        </div>
        <CardHeader class="pb-2">
          <div class="flex items-start justify-between">
            <CardTitle class="text-base">{{ listing.title }}</CardTitle>
            <span class="text-lg font-bold text-primary">{{ listing.price }}</span>
          </div>
          <CardDescription class="line-clamp-2">
            {{ listing.description }}
          </CardDescription>
        </CardHeader>
        <CardContent class="pb-2">
          <div class="flex items-center gap-3 text-xs text-muted-foreground flex-wrap">
            <span class="flex items-center gap-1">
              <MapPin class="w-3 h-3" />
              {{ listing.location }}
            </span>
            <span class="flex items-center gap-1">
              <Clock class="w-3 h-3" />
              {{ listing.time }}
            </span>
            <span class="flex items-center gap-1">
              <Eye class="w-3 h-3" />
              {{ listing.views }}
            </span>
          </div>
        </CardContent>
        <CardFooter class="flex items-center justify-between border-t border-border pt-3">
          <div class="flex gap-1.5 flex-wrap">
            <Badge
              v-for="tag in listing.tags"
              :key="tag"
              variant="secondary"
              class="text-xs"
            >
              {{ tag }}
            </Badge>
          </div>
          <div class="flex items-center gap-2">
            <Button variant="ghost" size="icon" class="h-7 w-7">
              <Heart class="w-4 h-4" />
            </Button>
            <Button variant="ghost" size="icon" class="h-7 w-7">
              <MessageCircle class="w-4 h-4" />
            </Button>
          </div>
        </CardFooter>
      </Card>
    </div>
  </div>
</template>
