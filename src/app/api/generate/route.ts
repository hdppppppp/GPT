// POST /api/generate —— 创建图片生成任务（转发到上游 POST /v1/draw/completions）
import { NextRequest, NextResponse } from "next/server";
import { ASPECT_RATIOS, IMAGE_SIZES, MODELS, QUALITIES } from "@/lib/options";
import { requireUser } from "@/lib/auth-guard";
import { createTask } from "@/lib/db";
import { createGenerationTask, UpstreamError } from "@/lib/upstream";
import type { TaskRecord } from "@/lib/types";

export const dynamic = "force-dynamic";

const MAX_REFERENCE_IMAGES = 10;

function fail(status: number, code: string, msg: string) {
  return NextResponse.json({ code, msg }, { status });
}

function ok(data: TaskRecord, status = 200) {
  return NextResponse.json({ code: 0, msg: "success", data }, { status });
}

// 空字符串视为未提供
function normalizeOptional(value: unknown): string | undefined {
  const text = typeof value === "string" ? value.trim() : "";
  return text || undefined;
}

export async function POST(req: NextRequest) {
  const user = await requireUser(req);
  if (!user) {
    return fail(401, "UNAUTHORIZED", "请先登录");
  }

  let body: Record<string, unknown>;
  try {
    body = await req.json();
  } catch {
    return fail(400, "INVALID_REQUEST", "请求体必须是合法的 JSON");
  }

  const prompt = typeof body.prompt === "string" ? body.prompt.trim() : "";
  if (!prompt) return fail(400, "MISSING_PROMPT", "prompt 不能为空");

  const model = typeof body.model === "string" ? body.model : "";
  if (!(MODELS as readonly string[]).includes(model)) {
    return fail(400, "INVALID_MODEL", `model 必须是以下之一：${MODELS.join("、")}`);
  }

  // 参考图：仅接受 http/https URL，不接受 base64
  const rawImages = Array.isArray(body.images) ? body.images : [];
  if (rawImages.length > MAX_REFERENCE_IMAGES) {
    return fail(400, "INVALID_REQUEST", `参考图最多 ${MAX_REFERENCE_IMAGES} 张`);
  }
  const images: string[] = [];
  for (const item of rawImages) {
    const url = typeof item === "string" ? item.trim() : "";
    if (!/^https?:\/\/.+/i.test(url)) {
      return fail(400, "INVALID_REQUEST", "images 仅接受 http/https URL，不支持 base64");
    }
    images.push(url);
  }

  const aspectRatio = normalizeOptional(body.aspectRatio);
  if (aspectRatio && !(ASPECT_RATIOS as readonly string[]).includes(aspectRatio)) {
    return fail(400, "INVALID_REQUEST", `aspectRatio 可选值：${ASPECT_RATIOS.join("、")}`);
  }

  const imageSize = normalizeOptional(body.imageSize);
  if (imageSize && !(IMAGE_SIZES as readonly string[]).includes(imageSize)) {
    return fail(400, "INVALID_REQUEST", `imageSize 可选值：${IMAGE_SIZES.join("、")}`);
  }

  const quality = normalizeOptional(body.quality);
  if (quality && !(QUALITIES as readonly string[]).includes(quality)) {
    return fail(400, "INVALID_REQUEST", `quality 可选值：${QUALITIES.join("、")}`);
  }

  try {
    const created = await createGenerationTask({ model, prompt, images, aspectRatio, imageSize, quality });
    const task = createTask({
      taskId: created.taskId,
      apiKeyId: created.keyId,
      userId: user.id,
      model,
      prompt,
      images,
      aspectRatio,
      imageSize,
      quality,
    });
    return ok(task, 201);
  } catch (err) {
    if (err instanceof UpstreamError) return fail(err.httpStatus, err.code, err.message);
    return fail(500, "INTERNAL_ERROR", `服务内部错误：${err instanceof Error ? err.message : String(err)}`);
  }
}
