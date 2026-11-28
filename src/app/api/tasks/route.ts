// GET /api/tasks —— 当前用户的任务列表（只读本地 SQLite，不触发上游查询；需登录）
import { NextRequest, NextResponse } from "next/server";
import { requireUser } from "@/lib/auth-guard";
import { listTasks } from "@/lib/db";

export const dynamic = "force-dynamic";

export async function GET(req: NextRequest) {
  const user = await requireUser(req);
  if (!user) {
    return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
  }
  const tasks = listTasks(100, user.id);
  return NextResponse.json({ code: 0, msg: "success", data: { tasks } });
}
