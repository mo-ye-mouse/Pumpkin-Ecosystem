import { createRouter, createWebHistory } from "vue-router";

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/",
      name: "home",
      component: () => import("@/views/LandingPage.vue"),
    },
    {
      path: "/workspace",
      name: "workspace",
      component: () => import("@/views/Workspace.vue"),
    },
  ],
});

export default router;
