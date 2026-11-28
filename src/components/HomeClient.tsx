"use client";

// 工作台：左侧生成表单 + 右侧任务列表；进行中的任务每 5 秒自动轮询刷新
import { useCallback, useEffect, useState } from "react";
import { Button, Space } from "antd";
import { LogoutOutlined, ReloadOutlined, SettingOutlined } from "@ant-design/icons";
import ThemeProvider from "./ThemeProvider";
import GenerateForm from "./GenerateForm";
import TaskList from "./TaskList";
import type { TaskRecord } from "@/lib/types";

const POLL_INTERVAL_MS = 5000;

interface Props {
  username: string;
  role: string;
}

function logout() {
  void fetch("/api/auth/logout", { method: "POST" }).finally(() => {
    window.location.href = "/login";
  });
}

export default function HomeClient({ username, role }: Props) {
  const [tasks, setTasks] = useState<TaskRecord[]>([]);
  const [loading, setLoading] = useState(true);

  const refresh = useCallback(async () => {
    try {
      const listRes = await fetch("/api/tasks", { cache: "no-store" });
      if (listRes.status === 401) {
        window.location.href = "/login";
        return;
      }
      const listJson = await listRes.json();
      let list: TaskRecord[] = listJson?.data?.tasks ?? [];

      // 对进行中的任务触发上游状态刷新（详情接口内部会查询上游并回写库）
      const pending = list.filter((t) => t.status === "IN_PROGRESS");
      if (pending.length > 0) {
        const details = await Promise.all(
          pending.map((t) =>
            fetch(`/api/tasks/${encodeURIComponent(t.taskId ?? "")}`, { cache: "no-store" })
              .then((r) => (r.ok ? r.json() : null))
              .catch(() => null),
          ),
        );
        const updated = new Map<string, TaskRecord>();
        for (const d of details) {
          const record: TaskRecord | undefined = d?.data;
          if (record?.taskId) updated.set(record.taskId, record);
        }
        list = list.map((t) => (t.taskId && updated.get(t.taskId)) || t);
      }

      setTasks(list);
    } catch {
      // 网络抖动时保留现有列表，下一轮再试
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void refresh();
    const timer = setInterval(() => {
      if (document.visibilityState === "visible") void refresh();
    }, POLL_INTERVAL_MS);
    return () => clearInterval(timer);
  }, [refresh]);

  const handleCreated = useCallback((task: TaskRecord) => {
    setTasks((prev) => [task, ...prev]);
  }, []);

  return (
    <ThemeProvider>
      <main className="page">
        <header className="topbar topbar-row">
          <div>
            <h1>GPT Image Studio</h1>
            <p className="subtitle">
              gpt-image-2 系列模型 · Web 创作台（C 端请使用 App）
            </p>
          </div>
          <Space>
            {role === "admin" && (
              <Button icon={<SettingOutlined />} onClick={() => (window.location.href = "/admin")}>
                管理控制台
              </Button>
            )}
            <Button icon={<LogoutOutlined />} onClick={logout}>
              退出登录
            </Button>
          </Space>
        </header>
        <div className="layout">
          <section className="form-panel">
            <GenerateForm onCreated={handleCreated} />
          </section>
          <section className="task-panel">
            <div className="task-panel-head">
              <h2>生成记录</h2>
              <Button icon={<ReloadOutlined />} onClick={() => void refresh()}>
                刷新
              </Button>
            </div>
            <TaskList tasks={tasks} loading={loading} onRefresh={() => void refresh()} />
          </section>
        </div>
      </main>
    </ThemeProvider>
  );
}
