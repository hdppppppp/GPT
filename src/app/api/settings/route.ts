// 系统设置（仅管理员，存于 settings 表）：GET 读取 / PUT 保存
import { NextRequest, NextResponse } from "next/server";
import { requireAdmin } from "@/lib/auth-guard";
import { deleteSetting, getSetting, setSetting } from "@/lib/db";

export const dynamic = "force-dynamic";

const DEFAULT_BASE_URL = "https://apisweet.com";

function unauthorized() {
  return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
}

function forbidden() {
  return NextResponse.json({ code: "FORBIDDEN", msg: "仅管理员可访问" }, { status: 403 });
}

function isValidHttpUrl(value: string): boolean {
  try {
    const url = new URL(value);
    return url.protocol === "http:" || url.protocol === "https:";
  } catch {
    return false;
  }
}

export async function GET(req: NextRequest) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  return NextResponse.json({
    code: 0,
    msg: "success",
    data: {
      baseUrl: getSetting("base_url") ?? DEFAULT_BASE_URL,
      queryUrlTemplate: getSetting("query_url_template") ?? "",
    },
  });
}

export async function PUT(req: NextRequest) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "请求体必须是合法的 JSON" }, { status: 400 });
  }

  const baseUrl = typeof body.baseUrl === "string" ? body.baseUrl.trim().replace(/\/+$/, "") : "";
  const queryUrlTemplate = typeof body.queryUrlTemplate === "string" ? body.queryUrlTemplate.trim() : "";

  if (!baseUrl || !isValidHttpUrl(baseUrl)) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "服务地址必须是合法的 http/https URL" }, { status: 400 });
  }
  if (queryUrlTemplate && (!isValidHttpUrl(queryUrlTemplate) || !queryUrlTemplate.includes("{taskId}"))) {
    return NextResponse.json(
      { code: "INVALID_REQUEST", msg: "查询地址模板必须是合法 URL 且包含 {taskId} 占位符" },
      { status: 400 },
    );
  }

  setSetting("base_url", baseUrl);
  if (queryUrlTemplate) {
    setSetting("query_url_template", queryUrlTemplate);
  } else {
    deleteSetting("query_url_template"); // 留空走默认拼接
  }
  return NextResponse.json({ code: 0, msg: "success" });
}
