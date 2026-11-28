"use client";

import { Card, Empty, Skeleton } from "antd";
import TaskCard from "./TaskCard";
import type { TaskRecord } from "@/lib/types";

interface Props {
  tasks: TaskRecord[];
  loading: boolean;
  onRefresh: () => void;
}

export default function TaskList({ tasks, loading, onRefresh }: Props) {
  if (loading && tasks.length === 0) {
    return (
      <div className="task-list">
        <Card>
          <Skeleton active title paragraph={{ rows: 2 }} />
        </Card>
        <Card>
          <Skeleton active title paragraph={{ rows: 2 }} />
        </Card>
      </div>
    );
  }
  if (tasks.length === 0) {
    return (
      <Card>
        <Empty description="还没有生成记录，先在左侧提交一个任务吧" />
      </Card>
    );
  }
  return (
    <div className="task-list">
      {tasks.map((task) => (
        <TaskCard key={task.id} task={task} onRefresh={onRefresh} />
      ))}
    </div>
  );
}
