<script lang="ts" setup>
import { ref, onMounted } from "vue";
import { 
  Calendar, MapPin, User,
  MessageCircle, ThumbsUp, ArrowRight,
  ChevronsDown, Clock
} from "lucide-vue-next";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Separator } from "@/components/ui/separator";
import { getAuth } from "@/api/schedule";

const todayDate = ref("2026年5月16日");

// 星期配置
const weekDays = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"];
const weekDayAbbr = ["一", "二", "三", "四", "五", "六", "日"];

// 时间槽配置（固定行）
const timeSlots = [
  { key: "1-2", label: "08:00\n09:40" },
  { key: "3-4", label: "10:00\n11:40" },
  { key: "5-6", label: "14:30\n16:10" },
  { key: "7-8", label: "16:30\n18:10" },
  { key: "9-10", label: "19:00\n20:40" },
];

interface CourseData {
  name: string;
  teacher: string;
  room: string;
}

// 二维网格：[时间段索引][星期索引] = CourseData[]
type GridCell = CourseData[];
type ScheduleGrid = GridCell[][];

const scheduleGrid = ref<ScheduleGrid>([]);
const loggedIn = ref(false);
const totalCourses = ref(0);

const colorList = ["blue", "green", "orange", "purple", "teal", "pink", "indigo"] as const;

const colorMap: Record<string, string> = {
  blue: "bg-blue-500/15 text-blue-600 dark:text-blue-400 border-blue-500/30",
  green: "bg-green-500/15 text-green-600 dark:text-green-400 border-green-500/30",
  orange: "bg-orange-500/15 text-orange-600 dark:text-orange-400 border-orange-500/30",
  purple: "bg-purple-500/15 text-purple-600 dark:text-purple-400 border-purple-500/30",
  teal: "bg-teal-500/15 text-teal-600 dark:text-teal-400 border-teal-500/30",
  pink: "bg-pink-500/15 text-pink-600 dark:text-pink-400 border-pink-500/30",
  indigo: "bg-indigo-500/15 text-indigo-600 dark:text-indigo-400 border-indigo-500/30",
};

const forumPosts = ref([
  { title: "求问：数据库期末项目有什么好点子？", author: "计科小透明", time: "15 分钟前", category: "学习交流", replies: 23, likes: 8, },
  { title: "食堂三楼新开的麻辣烫测评🍜", author: "吃货一号", time: "1 小时前", category: "校园生活", replies: 32, likes: 25, },
  { title: "有人想组队参加黑客松吗？缺后端队友", author: "全栈小白", time: "3 小时前", category: "组队招募", replies: 15, likes: 12, },
  { title: "推荐一个超好用的笔记软件 Obsidian", author: "效率达人", time: "1 天前", category: "经验分享", replies: 19, likes: 34, },
]);

const timeSlotKeyMap: Record<string, string> = {
  "08:00 - 09:40": "1-2", "10:00 - 11:40": "3-4",
  "14:30 - 16:10": "5-6", "16:30 - 18:10": "7-8",
  "19:00 - 20:40": "9-10",
};

// 课程-颜色分配
const courseColorMap = ref<Record<string, string>>({});
let colorIdx = 0;

function getColorForCourse(name: string): string {
  if (!courseColorMap.value[name]) {
    courseColorMap.value[name] = colorList[colorIdx % colorList.length];
    colorIdx++;
  }
  return courseColorMap.value[name];
}

function initEmptyGrid() {
  const g: ScheduleGrid = [];
  for (let r = 0; r < timeSlots.length; r++) {
    g[r] = [];
    for (let c = 0; c < weekDays.length; c++) g[r][c] = [];
  }
  scheduleGrid.value = g;
}

function loadScheduleFromStorage() {
  initEmptyGrid();
  const auth = getAuth();
  if (auth && auth.schedule && auth.schedule.length > 0) {
    loggedIn.value = true;
    buildGrid(auth.schedule);
  } else if (auth) {
    loggedIn.value = true;
  } else {
    loggedIn.value = false;
  }
}

function buildGrid(rawData: any[]) {
  // 初始化网格结构
  const newGrid: ScheduleGrid = [];
  for (let r = 0; r < timeSlots.length; r++) {
    newGrid[r] = [];
    for (let c = 0; c < weekDays.length; c++) {
      newGrid[r][c] = [];
    }
  }
  scheduleGrid.value = newGrid;

  courseColorMap.value = {};
  colorIdx = 0;
  totalCourses.value = 0;

  const dayMap: Record<string, number> = { "周一": 0, "周二": 1, "周三": 2, "周四": 3, "周五": 4, "周六": 5, "周日": 6 };

  for (const row of rawData) {
    const timeSlot = row.timeSlot || "";
    const slotKey = timeSlotKeyMap[timeSlot] || "";
    const rowIdx = timeSlots.findIndex(s => s.key === slotKey);
    if (rowIdx < 0) continue;

    const courses = row.courses || [];
    for (const course of courses) {
      const colIdx = dayMap[course.day];
      if (colIdx === undefined) continue;

      const content = (course.content || "").split("\n").filter((l: string) => l.trim());
      const name = content[0] || "课程";
      const teacher = content[1] || "";
      const room = content[2] || "";

      scheduleGrid.value[rowIdx][colIdx].push({ name, teacher, room });
      getColorForCourse(name);
      totalCourses.value++;
    }
  }
}

function onScheduleUpdated(e: Event) {
  const detail = (e as CustomEvent).detail;
  if (detail && detail.length > 0) {
    buildGrid(detail);
  }
}

onMounted(() => {
  loadScheduleFromStorage();
  window.addEventListener("schedule-updated", onScheduleUpdated);
});

// 今天是否星期几
function isToday(dayIdx: number) {
  // 周日是 0，所以周一=1，周日=-1时表示周日
  const today = new Date().getDay();
  return dayIdx === (today + 6) % 7; // 转为 0=周一 格式
}
</script>

<template>
  <div class="space-y-6">
    <!-- Welcome Banner -->
    <div class="bg-gradient-to-r from-primary/20 via-primary/10 to-background border border-primary/20 rounded-xl p-6">
      <div class="flex items-center gap-3 mb-2">
        <ChevronsDown class="bg-gradient-to-tr from-primary via-primary/70 to-primary rounded-lg w-9 h-9 border text-white flex-shrink-0" />
        <div>
          <h1 class="text-2xl font-bold">我的工作台</h1>
          <p class="text-sm text-muted-foreground">{{ todayDate }}</p>
        </div>
      </div>
      <div v-if="!loggedIn" class="mt-2">
        <span class="text-xs bg-primary/10 text-primary px-2.5 py-1 rounded-full">
          点击左上角头像登录，同步课表信息
        </span>
      </div>
      <div v-else class="mt-2">
        <span class="text-xs bg-green-500/10 text-green-600 dark:text-green-400 px-2.5 py-1 rounded-full">
          课表已同步 · 本学期 {{ totalCourses }} 条课程记录
        </span>
      </div>
    </div>

    <!-- Schedule + Forum -->
    <div class="grid gap-6 lg:grid-cols-5">
      <!-- Weekly Schedule Grid - takes 3/5 -->
      <div class="lg:col-span-3">
        <Card class="h-full">
          <CardHeader class="pb-3">
            <div class="flex items-center gap-2">
              <Calendar class="w-5 h-5 text-primary" />
              <CardTitle class="text-lg">本周课表</CardTitle>
            </div>
            <CardDescription>完整学期课表 · 今日高亮显示</CardDescription>
          </CardHeader>
          <CardContent class="p-0 overflow-x-auto">
            <table class="w-full min-w-[500px] table-fixed border-collapse">
              <thead>
                <tr>
                  <th class="w-16 p-2 text-xs text-muted-foreground font-medium border-b border-r"></th>
                  <th
                    v-for="(day, idx) in weekDays"
                    :key="day"
                    class="p-2 text-center border-b"
                    :class="isToday(idx) ? 'bg-primary/10' : ''"
                  >
                    <div class="text-xs text-muted-foreground">周</div>
                    <div
                      class="w-7 h-7 mx-auto flex items-center justify-center text-sm font-bold rounded-full"
                      :class="isToday(idx) ? 'bg-primary text-primary-foreground' : ''"
                    >{{ weekDayAbbr[idx] }}</div>
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(slot, rowIdx) in timeSlots" :key="slot.key">
                  <!-- 时间列 -->
                  <td class="p-1 border-b border-r align-top">
                    <div class="flex items-center gap-1 text-[11px] text-muted-foreground whitespace-pre-line leading-tight">
                      <Clock class="w-3 h-3 shrink-0" />
                      {{ slot.label }}
                    </div>
                  </td>
                  <!-- 每天 -->
                  <td
                    v-for="(_, colIdx) in weekDays"
                    :key="colIdx"
                    class="p-1 border-b align-top min-h-[60px]"
                    :class="isToday(colIdx) ? 'bg-primary/5' : ''"
                  >
                    <div v-if="scheduleGrid[rowIdx]?.[colIdx]?.length" class="space-y-1">
                      <div
                        v-for="(course, ci) in scheduleGrid[rowIdx]?.[colIdx] || []"
                        :key="ci"
                        class="rounded-md px-1.5 py-1 text-xs border cursor-default transition-colors hover:brightness-110"
                        :class="colorMap[getColorForCourse(course.name)] || colorMap.blue"
                      >
                        <div class="font-semibold leading-tight truncate">{{ course.name }}</div>
                        <div class="flex items-center gap-1 mt-0.5 opacity-80">
                          <span v-if="course.teacher" class="flex items-center gap-0.5 truncate">
                            <User class="w-2.5 h-2.5 shrink-0" />
                            {{ course.teacher }}
                          </span>
                        </div>
                        <div v-if="course.room" class="flex items-center gap-0.5 mt-0.5 opacity-70 truncate">
                          <MapPin class="w-2.5 h-2.5 shrink-0" />
                          {{ course.room }}
                        </div>
                      </div>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </CardContent>
        </Card>
      </div>

      <!-- Forum Posts -->
      <div class="lg:col-span-2">
        <Card class="h-full">
          <CardHeader class="pb-3">
            <div class="flex items-center gap-2">
              <MessageCircle class="w-5 h-5 text-primary" />
              <CardTitle class="text-lg">论坛最新消息</CardTitle>
            </div>
            <CardDescription>校园论坛实时动态</CardDescription>
          </CardHeader>
          <CardContent>
            <div class="space-y-1">
              <div
                v-for="post in forumPosts"
                :key="post.title"
                class="p-3 rounded-lg hover:bg-muted/50 transition-colors cursor-pointer -mx-3"
              >
                <p class="text-sm font-medium leading-snug line-clamp-1">{{ post.title }}</p>
                <div class="flex items-center gap-3 text-xs text-muted-foreground mt-2">
                  <span>{{ post.author }}</span>
                  <span>·</span>
                  <span class="flex items-center gap-1">
                    <MessageCircle class="w-3 h-3" />
                    {{ post.replies }}
                  </span>
                  <span class="flex items-center gap-1">
                    <ThumbsUp class="w-3 h-3" />
                    {{ post.likes }}
                  </span>
                  <Badge variant="secondary" class="text-[10px] px-1.5 py-0 ml-auto">
                    {{ post.category }}
                  </Badge>
                </div>
                <p class="text-[11px] text-muted-foreground/60 mt-1">{{ post.time }}</p>
              </div>
            </div>
            <Separator class="my-3" />
            <div class="text-center">
              <span class="text-xs text-muted-foreground cursor-pointer hover:text-primary transition-colors inline-flex items-center gap-1">
                查看更多论坛帖子
                <ArrowRight class="w-3 h-3" />
              </span>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  </div>
</template>
