// 旧设置页路径：重定向到管理控制台
import { redirect } from "next/navigation";

export default function LegacySettingsPage() {
  redirect("/admin");
}
