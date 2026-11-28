// POST /api/auth/login —— 账号密码登录，成功后种下签名 Cookie
import { NextRequest, NextResponse } from "next/server";
import { COOKIE_NAME, SESSION_MAX_AGE_SECONDS, createSessionToken, verifyPassword } from "@/lib/auth";
import { getUserByUsername } from "@/lib/db";

export const dynamic = "force-dynamic";

export async function POST(req: NextRequest) {
  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "请求体必须是合法的 JSON" }, { status: 400 });
  }

  const username = typeof body.username === "string" ? body.username.trim() : "";
  const password = typeof body.password === "string" ? body.password : "";
  if (!username || !password) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "请输入用户名和密码" }, { status: 400 });
  }

  const user = getUserByUsername(username);
  if (!user || !verifyPassword(password, user.password_hash)) {
    return NextResponse.json({ code: "INVALID_CREDENTIALS", msg: "用户名或密码错误" }, { status: 401 });
  }

  const res = NextResponse.json({ code: 0, msg: "success" });
  res.cookies.set(COOKIE_NAME, createSessionToken(user.id), {
    httpOnly: true,
    sameSite: "lax",
    path: "/",
    maxAge: SESSION_MAX_AGE_SECONDS,
  });
  return res;
}
