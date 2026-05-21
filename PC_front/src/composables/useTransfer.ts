import { ref, reactive } from "vue";

export interface TransferTask {
  id: string;
  name: string;
  type: "upload" | "download";
  status: "pending" | "running" | "done" | "error";
  progress: number;
  size: string;
  time: string;
}

const tasks = ref<TransferTask[]>([]);

export function useTransfer() {
  function addTask(task: Omit<TransferTask, "id" | "time">) {
    tasks.value.unshift({
      ...task,
      id: Date.now().toString() + Math.random().toString(36).slice(2, 6),
      time: new Date().toLocaleString(),
    });
  }

  function updateProgress(id: string, progress: number, status?: TransferTask["status"]) {
    const t = tasks.value.find((x) => x.id === id);
    if (t) {
      t.progress = progress;
      if (status) t.status = status;
    }
  }

  function removeTask(id: string) {
    tasks.value = tasks.value.filter((x) => x.id !== id);
  }

  function clearDone() {
    tasks.value = tasks.value.filter((x) => x.status === "pending" || x.status === "running");
  }

  return { tasks, addTask, updateProgress, removeTask, clearDone };
}
