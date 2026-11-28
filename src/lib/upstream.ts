// 上游 apisweet.com gpt-image-2 系列接口封装（仅服务端使用）
// API Key 与服务地址存放在 SQLite（api_keys / settings 表）：
// - 创建任务在启用的 Key 之间轮询分配，成功使用会更新 Key 的 last_used_at
// - 任务创建后绑定该 Key（key 可能分属不同账号，进度查询优先用同一把 Key）
// - 401 INVALID_API_KEY 会记录到对应 Key 的 last_error，便于在设置页排查
import { getApiKeyById, getNextApiKey, getSetting, markKeyError, markKeyUsed } from "./db";
import type { TaskStatus } from "./types";

const DEFAULT_BASE_URL = "https://apisweet.com";

// 服务地址与查询模板存于 settings 表；query_url_template 留空则按 base_url 拼接
function getUpstreamConfig(): { baseUrl: string; createUrl: string; queryUrlTemplate: string } {
  const baseUrl = (getSetting("base_url") || DEFAULT_BASE_URL).trim().replace(/\/+$/, "");
  const template = (getSetting("query_url_template") || "").trim();
  return {
    baseUrl,
    createUrl: `${baseUrl}/v1/draw/completions`,
    queryUrlTemplate: template || `${baseUrl}/v1/draw/result/{taskId}`,
  };
}

export class UpstreamError extends Error {
  constructor(
    public readonly httpStatus: number,
    public readonly code: string,
    message: string,
  ) {
    super(message);
    this.name = "UpstreamError";
  }
}

// 上游错误码 -> 中文提示（文档「错误格式与状态码」）
const ERROR_MESSAGES: Record<string, string> = {
  INVALID_REQUEST: "请求参数错误：请检查 JSON 格式、prompt、模型、比例或分辨率是否合法",
  MISSING_PROMPT: "缺少 prompt 参数",
  INVALID_MODEL: "模型不存在或不可用",
  INVALID_API_KEY: "API Key 无效、已禁用、已过期，或 IP 白名单不通过",
  INSUFFICIENT_BALANCE: "账户积分不足",
  INSUFFICIENT_QUOTA: "API Key 额度已超出上限",
  RATE_LIMIT_EXCEEDED: "创建请求过于频繁，请稍后重试",
  TASK_CREATE_FAILED: "上游任务记录创建失败，请稍后重试",
  BALANCE_DEDUCT_FAILED: "上游余额扣减异常，请稍后重试",
  SERVICE_ERROR: "上游服务异常，请稍后重试",
  MODEL_SERVICE_UNAVAILABLE: "模型服务暂时不可用，请稍后重试",
};

// 上游直接返回 HTTP 状态码（无文本错误码）时的兜底提示
const HTTP_STATUS_MESSAGES: Record<string, string> = {
  "400": "请求参数错误：缺少任务 ID 或参数格式不正确",
  "401": "API Key 无效、已禁用、已过期，或 IP 白名单不通过",
  "402": "账户积分不足",
  "404": "任务不存在，或不属于当前 API Key",
  "429": "请求过于频繁，请稍后重试",
  "500": "上游服务内部错误",
  "502": "上游服务异常",
};

const SUCCESS_STATUSES = new Set(["SUCCESS", "SUCCEEDED", "COMPLETED", "COMPLETE", "DONE", "FINISHED"]);
const FAILED_STATUSES = new Set(["FAILED", "FAILURE", "ERROR", "CANCELLED", "CANCELED"]);

export interface CreateTaskInput {
  model: string;
  prompt: string;
  images?: string[];
  aspectRatio?: string;
  imageSize?: string;
  quality?: string;
}

export interface CreateTaskResult {
  taskId: string;
  status: string;
  /** 本次创建使用的 Key id */
  keyId: number;
}

export interface QueryTaskResult {
  status: TaskStatus;
  urls: string[];
  /** 生成进度 0-100（上游返回 progress 字段时提供） */
  progress?: number;
  errorMessage: string | null;
}

// 兼容上游可能的错误结构：{ code: 401, msg } / { error: { code, message } } / { error: "INVALID_API_KEY" }
function extractUpstreamError(body: unknown): { code: string; message: string } {
  const b = (body ?? {}) as Record<string, any>;
  const rawCode =
    typeof b.error === "string"
      ? b.error
      : (b.error?.code ?? b.error_code ?? b.code);
  const code = String(rawCode ?? "UNKNOWN_ERROR");
  const fallback =
    ERROR_MESSAGES[code] ??
    ERROR_MESSAGES[String(b.code)] ??
    HTTP_STATUS_MESSAGES[code] ??
    `上游服务返回错误（${code}）`;
  const message = b.error?.message ?? b.message ?? b.msg ?? fallback;
  return { code, message };
}

// 上游可能在 HTTP 200 里返回业务错误码（如 402），映射回对应的 HTTP 状态
function mapBusinessStatus(httpStatus: number, body: unknown): number {
  const code = (body as Record<string, any> | null)?.code;
  return typeof code === "number" && code >= 400 && code < 600
    ? code
    : httpStatus === 200
      ? 502
      : httpStatus;
}

// 创建图片生成任务：POST /v1/draw/completions（Key 轮询分配）
export async function createGenerationTask(input: CreateTaskInput): Promise<CreateTaskResult> {
  const { createUrl } = getUpstreamConfig();
  const keyInfo = getNextApiKey();
  if (!keyInfo) {
    throw new UpstreamError(500, "NO_API_KEY", "尚未配置可用的 API Key：请到「设置」页添加并启用");
  }

  const payload: Record<string, unknown> = {
    model: input.model,
    prompt: input.prompt,
    images: input.images ?? [],
  };
  if (input.aspectRatio) payload.aspectRatio = input.aspectRatio;
  if (input.imageSize) payload.imageSize = input.imageSize;
  if (input.quality) payload.quality = input.quality;

  try {
    let res: Response;
    try {
      res = await fetch(createUrl, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${keyInfo.apiKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify(payload),
        signal: AbortSignal.timeout(30_000),
        cache: "no-store",
      });
    } catch (err) {
      throw new UpstreamError(
        502,
        "UPSTREAM_UNREACHABLE",
        `无法连接上游服务（${createUrl}）：${err instanceof Error ? err.message : String(err)}`,
      );
    }

    const body = await res.json().catch(() => null);

    if (!res.ok) {
      const { code, message } = extractUpstreamError(body);
      throw new UpstreamError(res.status, code, message);
    }
    // 文档成功响应为 { code: 200, msg: "success", data: { task_id, status } }
    if (body?.code !== 200 && body?.code !== 0) {
      const { code, message } = extractUpstreamError(body);
      throw new UpstreamError(mapBusinessStatus(res.status, body), code, message);
    }

    const data = body?.data;
    const taskId =
      typeof data?.task_id === "string" ? data.task_id : typeof data?.taskId === "string" ? data.taskId : "";
    if (!taskId) {
      throw new UpstreamError(502, "UPSTREAM_MALFORMED", "上游响应缺少 task_id，无法跟踪任务进度");
    }

    markKeyUsed(keyInfo.id);
    return { taskId, status: typeof data?.status === "string" ? data.status : "IN_PROGRESS", keyId: keyInfo.id };
  } catch (err) {
    if (err instanceof UpstreamError && err.httpStatus === 401) {
      markKeyError(keyInfo.id, err.message);
    }
    throw err;
  }
}

// 查询任务状态：GET /v1/draw/result/{task_id}
// 文档响应：{ code: 200, task_id, state, progress, created_at, completed_at, result: { image_url }, error }
export async function queryGenerationTask(
  taskId: string,
  preferredKeyId?: number | null,
): Promise<QueryTaskResult> {
  const { queryUrlTemplate } = getUpstreamConfig();
  // 优先用创建任务时的那把 Key；Key 已删除则回退到轮询分配
  const keyInfo =
    (preferredKeyId != null ? getApiKeyById(preferredKeyId) : null) ?? getNextApiKey();
  if (!keyInfo) {
    throw new UpstreamError(500, "NO_API_KEY", "尚未配置可用的 API Key");
  }

  const url = queryUrlTemplate.replace("{taskId}", encodeURIComponent(taskId));

  try {
    let res: Response;
    try {
      res = await fetch(url, {
        headers: { Authorization: `Bearer ${keyInfo.apiKey}` },
        signal: AbortSignal.timeout(15_000),
        cache: "no-store",
      });
    } catch (err) {
      throw new UpstreamError(
        502,
        "QUERY_UNREACHABLE",
        `查询任务状态失败：${err instanceof Error ? err.message : String(err)}`,
      );
    }

    const body = await res.json().catch(() => null);
    if (!res.ok) {
      const { code, message } = extractUpstreamError(body);
      throw new UpstreamError(res.status, code, message);
    }
    if (body?.code !== 200 && body?.code !== 0) {
      const { code, message } = extractUpstreamError(body);
      throw new UpstreamError(mapBusinessStatus(res.status, body), code, message);
    }

    // 文档状态字段为 state：IN_PROGRESS / COMPLETED / FAILED
    const state = String(body?.state ?? "").toUpperCase();
    const urls = extractImageUrls(body);
    const errorMessage = extractErrorMessage(body);
    const progress =
      typeof body?.progress === "number"
        ? Math.min(100, Math.max(0, Math.round(body.progress)))
        : undefined;

    let status: TaskStatus;
    if (SUCCESS_STATUSES.has(state) || (!state && urls.length > 0)) {
      status = "SUCCESS";
    } else if (FAILED_STATUSES.has(state)) {
      status = "FAILED";
    } else if (!state && urls.length === 0 && errorMessage) {
      status = "FAILED";
    } else {
      status = "IN_PROGRESS"; // 其余状态一律视为进行中，继续轮询
    }

    return {
      status,
      urls,
      progress: status === "SUCCESS" ? 100 : progress,
      errorMessage,
    };
  } catch (err) {
    if (err instanceof UpstreamError && err.httpStatus === 401) {
      markKeyError(keyInfo.id, err.message);
    }
    throw err;
  }
}

const URL_PATTERN = /^https?:\/\//i;

function collectUrls(value: unknown, out: string[], depth = 0): void {
  if (value == null || depth > 2) return;
  if (Array.isArray(value)) {
    for (const item of value) collectUrls(item, out, depth + 1);
    return;
  }
  if (typeof value === "string") {
    if (URL_PATTERN.test(value)) out.push(value);
    return;
  }
  if (typeof value === "object") {
    const obj = value as Record<string, any>;
    const direct = obj.url ?? obj.image_url ?? obj.imageUrl;
    if (typeof direct === "string" && URL_PATTERN.test(direct)) {
      out.push(direct);
      return;
    }
    for (const item of Object.values(obj)) collectUrls(item, out, depth + 1);
  }
}

function extractImageUrls(body: Record<string, any> | undefined): string[] {
  const out: string[] = [];
  // 文档结果在 result.image_url，其余字段做兼容兜底
  const candidates = [
    body?.result,
    body?.image_url,
    body?.image_urls,
    body?.images,
    body?.result_urls,
    body?.url,
  ];
  for (const candidate of candidates) collectUrls(candidate, out);
  return [...new Set(out)];
}

function extractErrorMessage(body: Record<string, any> | undefined): string | null {
  const raw = body?.error ?? body?.fail_reason ?? body?.failure_reason ?? body?.failReason ?? body?.error_message;
  if (!raw) return null;
  if (typeof raw === "string") return raw;
  if (typeof raw === "object") {
    if (typeof raw.message === "string") return raw.message;
    try {
      return JSON.stringify(raw);
    } catch {
      return String(raw);
    }
  }
  return String(raw);
}
