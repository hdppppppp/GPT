// 用户管理（仅管理员）：GET 用户列表
import { NextRequest, NextResponse } from "next/server";
import { requireAdmin } from "@/lib/auth-guard";
import { listUsers } from "@/lib/db";

export const dynamic = "force-dynamic";

function unauthorized() {
  return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
}

function forbidden() {
  return NextResponse.json({ code: "FORBIDDEN", msg: "仅管理员可访问" }, { status: 403 });
}

export async function GET(req: NextRequest) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  return NextResponse.json({ code: 0, msg: "success", data: { users: listUsers() } });
}
