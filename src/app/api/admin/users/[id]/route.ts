// 删除用户（仅管理员）：同时清理该用户的任务；不能删除自己
import { NextRequest, NextResponse } from "next/server";
import { requireAdmin } from "@/lib/auth-guard";
import { deleteUser } from "@/lib/db";

export const dynamic = "force-dynamic";

function unauthorized() {
  return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
}

function forbidden() {
  return NextResponse.json({ code: "FORBIDDEN", msg: "仅管理员可访问" }, { status: 403 });
}

export async function DELETE(req: NextRequest, ctx: { params: Promise<{ id: string }> }) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  const { id } = await ctx.params;
  const targetId = Number(id);
  if (!Number.isInteger(targetId)) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "无效的用户 id" }, { status: 400 });
  }
  if (targetId === guard.user.id) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "不能删除当前登录的账号" }, { status: 400 });
  }
  if (!deleteUser(targetId)) {
    return NextResponse.json({ code: "NOT_FOUND", msg: "用户不存在" }, { status: 404 });
  }
  return NextResponse.json({ code: 0, msg: "success" });
}
