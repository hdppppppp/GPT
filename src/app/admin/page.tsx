// 管理控制台（服务端）：仅管理员可进入
import { requireAdminPage } from "@/lib/page-guard";
import AdminClient from "@/components/AdminClient";

export const dynamic = "force-dynamic";

export default async function AdminPage() {
  const user = await requireAdminPage();
  return <AdminClient username={user.username} />;
}
