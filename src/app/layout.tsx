import type { Metadata } from "next";
import { AntdRegistry } from "@ant-design/nextjs-registry";
import "./globals.css";

export const metadata: Metadata = {
  title: "GPT Image Studio · 图片生成",
  description: "基于 gpt-image-2 系列模型的图片生成工作台（Next.js + SQLite）",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="zh-CN">
      <body>
        {/* antd SSR 样式注册：避免首屏样式闪烁 */}
        <AntdRegistry>{children}</AntdRegistry>
      </body>
    </html>
  );
}
