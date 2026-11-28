// API Key 管理（仅管理员）：GET 列表 / POST 添加
import { NextRequest, NextResponse } from "next/server";
import { requireAdmin } from "@/lib/auth-guard";
import { createApiKey, listApiKeys } from "@/lib/db";

export const dynamic = "force-dynamic";

function unauthorized() {
  return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
}

function forbidden() {
  return NextResponse.json({ code: "FORBIDDEN", msg: "仅管理员可访问" }, { status: 403 });
}

export async function GET(req: NextRequest) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  return NextResponse.json({ code: 0, msg: "success", data: { keys: listApiKeys() } });
}

export async function POST(req: NextRequest) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "请求体必须是合法的 JSON" }, { status: 400 });
  }

  const name = typeof body.name === "string" ? body.name.trim().slice(0, 50) : "";
  const apiKey = typeof body.apiKey === "string" ? body.apiKey.trim() : "";
  if (!apiKey) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "API Key 不能为空" }, { status: 400 });
  }

  try {
    const record = createApiKey(name, apiKey);
    return NextResponse.json({ code: 0, msg: "success", data: record }, { status: 201 });
  } catch (err) {
    const message = err instanceof Error ? err.message : String(err);
    if (message.includes("UNIQUE")) {
      return NextResponse.json({ code: "INVALID_REQUEST", msg: "该 API Key 已存在" }, { status: 400 });
    }
    return NextResponse.json({ code: "INTERNAL_ERROR", msg: `添加失败：${message}` }, { status: 500 });
  }
}
