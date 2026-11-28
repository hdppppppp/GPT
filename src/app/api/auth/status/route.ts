// GET /api/auth/status —— 登录页用：是否需要初始化管理员账号（公开接口，不含敏感信息）
import { NextResponse } from "next/server";
import { hasAnyUser } from "@/lib/db";

export const dynamic = "force-dynamic";

export async function GET() {
  return NextResponse.json({ code: 0, msg: "success", data: { needsSetup: !hasAnyUser() } });
}
