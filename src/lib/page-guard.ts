// 服务端页面守卫：签名 Cookie 有效且账号存在，返回当前用户；否则跳转登录页
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { COOKIE_NAME, verifySessionToken } from "@/lib/auth";
import { getUserById } from "@/lib/db";

export interface PageUser {
  id: number;
  username: string;
  role: string;
}

export async function requirePageSession(): Promise<PageUser> {
  const store = await cookies();
  const userId = verifySessionToken(store.get(COOKIE_NAME)?.value);
  const user = userId ? getUserById(userId) : null;
  if (!user) {
    redirect("/login");
  }
  return { id: user.id, username: user.username, role: user.role || "user" };
}

export async function requireAdminPage(): Promise<PageUser> {
  const user = await requirePageSession();
  if (user.role !== "admin") {
    redirect("/");
  }
  return user;
}
