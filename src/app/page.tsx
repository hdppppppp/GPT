// 首页（服务端）：校验登录态并带上当前用户信息；未登录跳转登录页
import { requirePageSession } from "@/lib/page-guard";
import HomeClient from "@/components/HomeClient";

export const dynamic = "force-dynamic";

export default async function Page() {
  const user = await requirePageSession();
  return <HomeClient username={user.username} role={user.role} />;
}
