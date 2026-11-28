// POST /api/auth/register —— 用户自助注册（C 端），成功后自动登录
// 需要先由管理员完成初始化（存在任意账号）；注册账号角色为 user
import { NextRequest, NextResponse } from "next/server";
import { COOKIE_NAME, SESSION_MAX_AGE_SECONDS, createSessionToken, hashPassword } from "@/lib/auth";
import { createUser, hasAnyUser } from "@/lib/db";

export const dynamic = "force-dynamic";

export async function POST(req: NextRequest) {
  if (!hasAnyUser()) {
    return NextResponse.json(
      { code: "SETUP_REQUIRED", msg: "系统尚未初始化，请先在登录页创建管理员账号" },
      { status: 403 },
    );
  }

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "请求体必须是合法的 JSON" }, { status: 400 });
  }

  const username = typeof body.username === "string" ? body.username.trim() : "";
  const password = typeof body.password === "string" ? body.password : "";
  if (username.length < 2 || username.length > 32) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "用户名长度需在 2-32 位之间" }, { status: 400 });
  }
  if (password.length < 6) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "密码至少 6 位" }, { status: 400 });
  }

  let userId: number;
  try {
    userId = createUser(username, hashPassword(password), "user");
  } catch {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "用户名已被占用" }, { status: 400 });
  }

  const res = NextResponse.json({ code: 0, msg: "success" });
  res.cookies.set(COOKIE_NAME, createSessionToken(userId), {
    httpOnly: true,
    sameSite: "lax",
    path: "/",
    maxAge: SESSION_MAX_AGE_SECONDS,
  });
  return res;
}
