// 单个 API Key（仅管理员）：PATCH 启用/禁用 / DELETE 删除
import { NextRequest, NextResponse } from "next/server";
import { requireAdmin } from "@/lib/auth-guard";
import { deleteApiKey, setApiKeyEnabled } from "@/lib/db";

export const dynamic = "force-dynamic";

function unauthorized() {
  return NextResponse.json({ code: "UNAUTHORIZED", msg: "请先登录" }, { status: 401 });
}

function forbidden() {
  return NextResponse.json({ code: "FORBIDDEN", msg: "仅管理员可访问" }, { status: 403 });
}

export async function PATCH(req: NextRequest, ctx: { params: Promise<{ id: string }> }) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  const { id } = await ctx.params;
  const keyId = Number(id);
  if (!Number.isInteger(keyId)) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "无效的 Key id" }, { status: 400 });
  }

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "请求体必须是合法的 JSON" }, { status: 400 });
  }

  if (typeof body.enabled !== "boolean") {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "enabled 必须是布尔值" }, { status: 400 });
  }
  if (!setApiKeyEnabled(keyId, body.enabled)) {
    return NextResponse.json({ code: "NOT_FOUND", msg: "Key 不存在" }, { status: 404 });
  }
  return NextResponse.json({ code: 0, msg: "success" });
}

export async function DELETE(req: NextRequest, ctx: { params: Promise<{ id: string }> }) {
  const guard = await requireAdmin(req);
  if (!guard) return unauthorized();
  if ("forbidden" in guard) return forbidden();

  const { id } = await ctx.params;
  const keyId = Number(id);
  if (!Number.isInteger(keyId)) {
    return NextResponse.json({ code: "INVALID_REQUEST", msg: "无效的 Key id" }, { status: 400 });
  }
  if (!deleteApiKey(keyId)) {
    return NextResponse.json({ code: "NOT_FOUND", msg: "Key 不存在" }, { status: 404 });
  }
  return NextResponse.json({ code: 0, msg: "success" });
}
