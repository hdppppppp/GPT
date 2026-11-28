// GET /api/tasks/{taskId} —— 任务详情；进行中的任务会向上游查询最新状态并回写本地库（需登录）
// 普通用户只能查看自己的任务；管理员可查看全部。进度查询优先使用创建任务时的那把 API Key
import { NextRequest, NextResponse } from "next/server";
import { requireUser } from "@/lib/auth-guard";
import { getTaskByTaskId, updateTask } from "@/lib/db";
import { queryGenerationTask } from "@/lib/upstream";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest, ctx: { params: Promise<{ taskId: string }> }) {
  const user = await requireUser(req);
  if (!user) {
    return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
  }

  const { taskId } = await ctx.params;
  let task = getTaskByTaskId(taskId);
  if (!task || (user.role !== "admin" && task.userId !== user.id)) {
    // 不存在，或不属于当前用户（对外不区分这两种情况）
    return NextResponse.json({ code: "TASK_NOT_FOUND", msg: "任务不存在" }, { status: 404 });
  }

  if (task.status === "IN_PROGRESS" && task.taskId) {
    try {
      const result = await queryGenerationTask(task.taskId, task.apiKeyId);
      if (result.status !== "IN_PROGRESS") {
        task = updateTask(task.taskId, {
          status: result.status,
          progress: result.status === "SUCCESS" ? 100 : result.progress,
          resultUrls: result.urls,
          errorMessage: result.errorMessage,
        }) ?? task;
      } else if (result.progress !== undefined && result.progress !== task.progress) {
        // 仍在生成中：仅更新进度
        task = updateTask(task.taskId, { progress: result.progress }) ?? task;
      }
    } catch (err) {
      // 查询失败视为暂时性错误，保留当前状态，下一轮轮询再试
      console.warn(`[tasks] 查询任务 ${taskId} 状态失败:`, err instanceof Error ? err.message : err);
    }
  }

  return NextResponse.json({ code: 0, msg: "success", data: task });
}
