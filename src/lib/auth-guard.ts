// 路由登录守卫：校验签名会话 Cookie 且账号存在，返回用户（含角色）
import type { NextRequest } from "next/server";
import { COOKIE_NAME, verifySessionToken } from "./auth";
import { getUserById, type UserRow } from "./db";

export async function requireUser(req: NextRequest): Promise<UserRow | null> {
  const userId = verifySessionToken(req.cookies.get(COOKIE_NAME)?.value);
  if (!userId) return null;
  return getUserById(userId);
}

// 管理员守卫：未登录返回 401 语义（null），已登录但非 admin 返回 403 语义（{ user, forbidden }）
export async function requireAdmin(
  req: NextRequest,
): Promise<{ user: UserRow } | { user: UserRow; forbidden: true } | null> {
  const user = await requireUser(req);
  if (!user) return null;
  if (user.role !== "admin") return { user, forbidden: true };
  return { user };
}
