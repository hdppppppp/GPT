// SQLite 存储层：任务记录、API Key（多把轮询）、管理员账号、系统设置
// better-sqlite3，WAL 模式，文件位于 data/app.db
import fs from "node:fs";
import crypto from "node:crypto";
import path from "node:path";
import Database from "better-sqlite3";
import type { TaskRecord, TaskStatus } from "./types";

const DATA_DIR = path.join(process.cwd(), "data");
const DB_PATH = path.join(DATA_DIR, "app.db");

const SCHEMA_SQL = `
  CREATE TABLE IF NOT EXISTS tasks (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    task_id       TEXT UNIQUE,
    api_key_id    INTEGER,
    user_id       INTEGER,
    model         TEXT NOT NULL,
    prompt        TEXT NOT NULL,
    images        TEXT NOT NULL DEFAULT '[]',
    aspect_ratio  TEXT,
    image_size    TEXT,
    quality       TEXT,
    status        TEXT NOT NULL DEFAULT 'IN_PROGRESS',
    progress      INTEGER NOT NULL DEFAULT 0,
    result_urls   TEXT NOT NULL DEFAULT '[]',
    error_message TEXT,
    created_at    TEXT NOT NULL,
    updated_at    TEXT NOT NULL
  );

  CREATE TABLE IF NOT EXISTS api_keys (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    name         TEXT NOT NULL DEFAULT '',
    api_key      TEXT NOT NULL UNIQUE,
    enabled      INTEGER NOT NULL DEFAULT 1,
    last_used_at TEXT,
    last_error   TEXT,
    created_at   TEXT NOT NULL
  );

  CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role          TEXT NOT NULL DEFAULT 'user',
    created_at    TEXT NOT NULL
  );

  CREATE TABLE IF NOT EXISTS settings (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
  );
`;

// 懒加载：模块导入阶段不访问数据库（避免 next build 多进程收集页面数据时 SQLITE_BUSY），
// 首次请求时才初始化并用 globalThis 保住单例连接（dev 热重载下也复用）
const globalForDb = globalThis as unknown as { __taskDb?: Database.Database };
let cachedDb: Database.Database | undefined;

function sleepSync(ms: number): void {
  Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms);
}

function getDb(): Database.Database {
  if (cachedDb) return cachedDb;

  let lastErr: unknown;
  for (let attempt = 1; attempt <= 5; attempt++) {
    try {
      fs.mkdirSync(DATA_DIR, { recursive: true });
      // timeout: 锁等待（busy_timeout），并发访问时等待而非立刻报错
      const db = globalForDb.__taskDb ?? new Database(DB_PATH, { timeout: 10_000 });
      db.exec("PRAGMA journal_mode = WAL;");
      db.exec(SCHEMA_SQL);
      // 旧库升级：新列已存在时会报重复列，忽略
      try {
        db.exec("ALTER TABLE tasks ADD COLUMN progress INTEGER NOT NULL DEFAULT 0;");
      } catch {
        /* 列已存在 */
      }
      try {
        db.exec("ALTER TABLE tasks ADD COLUMN api_key_id INTEGER;");
      } catch {
        /* 列已存在 */
      }
      // 旧库升级：任务归属用户（C 端多用户后按用户隔离）
      try {
        db.exec("ALTER TABLE tasks ADD COLUMN user_id INTEGER;");
      } catch {
        /* 列已存在 */
      }
      // 旧库升级：账号角色（首次加列时，把当时已存在的账号——即初始化的管理员——升为 admin）
      try {
        db.exec("ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT 'user';");
        db.exec("UPDATE users SET role = 'admin';");
      } catch {
        /* 列已存在 */
      }
      globalForDb.__taskDb = db;
      cachedDb = db;
      return db;
    } catch (err) {
      lastErr = err;
      sleepSync(300 * attempt);
    }
  }
  throw new Error(`SQLite 初始化失败（data/app.db）：${lastErr instanceof Error ? lastErr.message : lastErr}`);
}

interface TaskRow {
  id: number;
  task_id: string | null;
  api_key_id: number | null;
  user_id: number | null;
  model: string;
  prompt: string;
  images: string;
  aspect_ratio: string | null;
  image_size: string | null;
  quality: string | null;
  status: string;
  progress: number | null;
  result_urls: string;
  error_message: string | null;
  created_at: string;
  updated_at: string;
}

function parseStringArray(raw: string | null | undefined): string[] {
  if (!raw) return [];
  try {
    const value = JSON.parse(raw);
    return Array.isArray(value)
      ? value.filter((item): item is string => typeof item === "string")
      : [];
  } catch {
    return [];
  }
}

function toRecord(row: TaskRow): TaskRecord {
  return {
    id: row.id,
    taskId: row.task_id,
    apiKeyId: row.api_key_id,
    userId: row.user_id,
    model: row.model,
    prompt: row.prompt,
    images: parseStringArray(row.images),
    aspectRatio: row.aspect_ratio,
    imageSize: row.image_size,
    quality: row.quality,
    status: (row.status as TaskStatus) ?? "IN_PROGRESS",
    progress: row.progress ?? 0,
    resultUrls: parseStringArray(row.result_urls),
    errorMessage: row.error_message,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

export interface CreateTaskInput {
  taskId: string;
  apiKeyId: number | null;
  userId: number | null;
  model: string;
  prompt: string;
  images: string[];
  aspectRatio?: string;
  imageSize?: string;
  quality?: string;
}

export function createTask(input: CreateTaskInput): TaskRecord {
  const db = getDb();
  const now = new Date().toISOString();
  const info = db
    .prepare(
      `INSERT INTO tasks (task_id, api_key_id, user_id, model, prompt, images, aspect_ratio, image_size, quality, status, progress, result_urls, error_message, created_at, updated_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'IN_PROGRESS', 0, '[]', NULL, ?, ?)`,
    )
    .run(
      input.taskId,
      input.apiKeyId,
      input.userId,
      input.model,
      input.prompt,
      JSON.stringify(input.images),
      input.aspectRatio ?? null,
      input.imageSize ?? null,
      input.quality ?? null,
      now,
      now,
    );
  return getTaskById(Number(info.lastInsertRowid))!;
}

export function getTaskById(id: number): TaskRecord | null {
  const db = getDb();
  const row = db.prepare("SELECT * FROM tasks WHERE id = ?").get(id) as TaskRow | undefined;
  return row ? toRecord(row) : null;
}

export function getTaskByTaskId(taskId: string): TaskRecord | null {
  const db = getDb();
  const row = db.prepare("SELECT * FROM tasks WHERE task_id = ?").get(taskId) as TaskRow | undefined;
  return row ? toRecord(row) : null;
}

export function listTasks(limit = 100, userId?: number | null): TaskRecord[] {
  const db = getDb();
  const rows = (
    userId != null
      ? db.prepare("SELECT * FROM tasks WHERE user_id = ? ORDER BY id DESC LIMIT ?").all(userId, limit)
      : db.prepare("SELECT * FROM tasks ORDER BY id DESC LIMIT ?").all(limit)
  ) as TaskRow[];
  return rows.map(toRecord);
}

// 部分更新：仅传入需要修改的字段，其余保持原值
export function updateTask(
  taskId: string,
  patch: { status?: TaskStatus; progress?: number; resultUrls?: string[]; errorMessage?: string | null },
): TaskRecord | null {
  const db = getDb();
  const current = db.prepare("SELECT * FROM tasks WHERE task_id = ?").get(taskId) as TaskRow | undefined;
  if (!current) return null;

  const status = patch.status ?? (current.status as TaskStatus);
  const progress = patch.progress ?? current.progress ?? 0;
  const resultUrls = patch.resultUrls ?? parseStringArray(current.result_urls);
  const errorMessage = patch.errorMessage !== undefined ? patch.errorMessage : current.error_message;

  db
    .prepare("UPDATE tasks SET status = ?, progress = ?, result_urls = ?, error_message = ?, updated_at = ? WHERE task_id = ?")
    .run(status, progress, JSON.stringify(resultUrls), errorMessage, new Date().toISOString(), taskId);
  return getTaskByTaskId(taskId);
}

/* ============================ API Key 管理 ============================ */

export interface ApiKeyRecord {
  id: number;
  name: string;
  apiKey: string;
  enabled: boolean;
  lastUsedAt: string | null;
  lastError: string | null;
  createdAt: string;
}

interface ApiKeyRow {
  id: number;
  name: string;
  api_key: string;
  enabled: number;
  last_used_at: string | null;
  last_error: string | null;
  created_at: string;
}

function toApiKeyRecord(row: ApiKeyRow): ApiKeyRecord {
  return {
    id: row.id,
    name: row.name,
    apiKey: row.api_key,
    enabled: !!row.enabled,
    lastUsedAt: row.last_used_at,
    lastError: row.last_error,
    createdAt: row.created_at,
  };
}

export function listApiKeys(): ApiKeyRecord[] {
  const db = getDb();
  const rows = db.prepare("SELECT * FROM api_keys ORDER BY id").all() as ApiKeyRow[];
  return rows.map(toApiKeyRecord);
}

export function createApiKey(name: string, apiKey: string): ApiKeyRecord {
  const db = getDb();
  const info = db
    .prepare("INSERT INTO api_keys (name, api_key, created_at) VALUES (?, ?, ?)")
    .run(name.trim(), apiKey.trim(), new Date().toISOString());
  const row = db.prepare("SELECT * FROM api_keys WHERE id = ?").get(Number(info.lastInsertRowid)) as ApiKeyRow;
  return toApiKeyRecord(row);
}

export function setApiKeyEnabled(id: number, enabled: boolean): boolean {
  const db = getDb();
  return db.prepare("UPDATE api_keys SET enabled = ? WHERE id = ?").run(enabled ? 1 : 0, id).changes > 0;
}

export function deleteApiKey(id: number): boolean {
  const db = getDb();
  return db.prepare("DELETE FROM api_keys WHERE id = ?").run(id).changes > 0;
}

export function markKeyUsed(id: number): void {
  const db = getDb();
  // 创建成功视为使用正常：记录时间并清掉历史错误
  db.prepare("UPDATE api_keys SET last_used_at = ?, last_error = NULL WHERE id = ?").run(
    new Date().toISOString(),
    id,
  );
}

export function markKeyError(id: number, error: string): void {
  const db = getDb();
  db.prepare("UPDATE api_keys SET last_error = ? WHERE id = ?").run(error.slice(0, 500), id);
}

// 多 Key 轮询：在启用的 Key 之间按 id 顺序轮转分配（游标保存在进程内）
const globalForKeyCursor = globalThis as unknown as { __apiKeyCursor?: number };

export interface ApiKeyInfo {
  id: number;
  apiKey: string;
}

export function getNextApiKey(): ApiKeyInfo | null {
  const db = getDb();
  const rows = db
    .prepare("SELECT id, api_key FROM api_keys WHERE enabled = 1 ORDER BY id")
    .all() as { id: number; api_key: string }[];
  if (rows.length === 0) return null;
  const cursor = globalForKeyCursor.__apiKeyCursor ?? 0;
  globalForKeyCursor.__apiKeyCursor = cursor + 1;
  const row = rows[cursor % rows.length];
  return { id: row.id, apiKey: row.api_key };
}

// 按 id 取 Key（含已禁用的：禁用仅影响新任务分配，历史任务的进度查询仍用它）
export function getApiKeyById(id: number): ApiKeyInfo | null {
  const db = getDb();
  const row = db.prepare("SELECT id, api_key FROM api_keys WHERE id = ?").get(id) as
    | { id: number; api_key: string }
    | undefined;
  return row ? { id: row.id, apiKey: row.api_key } : null;
}

/* ============================ 管理员账号 ============================ */

export interface UserRow {
  id: number;
  username: string;
  password_hash: string;
  role: string;
}

export interface UserRecord {
  id: number;
  username: string;
  role: string;
  createdAt: string;
}

export function hasAnyUser(): boolean {
  const db = getDb();
  const row = db.prepare("SELECT COUNT(*) AS n FROM users").get() as { n: number };
  return row.n > 0;
}

export function createUser(username: string, passwordHash: string, role: "admin" | "user"): number {
  const db = getDb();
  const info = db
    .prepare("INSERT INTO users (username, password_hash, role, created_at) VALUES (?, ?, ?, ?)")
    .run(username.trim(), passwordHash, role, new Date().toISOString());
  return Number(info.lastInsertRowid);
}

function toUserRecord(row: UserRow & { created_at: string }): UserRecord {
  return {
    id: row.id,
    username: row.username,
    role: row.role || "user",
    createdAt: row.created_at,
  };
}

const USER_SELECT = "SELECT id, username, password_hash, role, created_at FROM users";

export function getUserByUsername(username: string): UserRow | null {
  const db = getDb();
  const row = db.prepare(`${USER_SELECT} WHERE username = ?`).get(username.trim()) as
    | (UserRow & { created_at: string })
    | undefined;
  return row ?? null;
}

export function getUserById(id: number): UserRow | null {
  const db = getDb();
  const row = db.prepare(`${USER_SELECT} WHERE id = ?`).get(id) as
    | (UserRow & { created_at: string })
    | undefined;
  return row ?? null;
}

export function listUsers(): UserRecord[] {
  const db = getDb();
  const rows = db.prepare(`${USER_SELECT} ORDER BY id`).all() as (UserRow & { created_at: string })[];
  return rows.map(toUserRecord);
}

// 删除用户并清理其任务（历史任务不留悬空数据）
export function deleteUser(id: number): boolean {
  const db = getDb();
  const removed = db.prepare("DELETE FROM users WHERE id = ?").run(id).changes > 0;
  if (removed) {
    db.prepare("DELETE FROM tasks WHERE user_id = ?").run(id);
  }
  return removed;
}

/* ============================ 系统设置（KV） ============================ */

export function getSetting(key: string): string | null {
  const db = getDb();
  const row = db.prepare("SELECT value FROM settings WHERE key = ?").get(key) as
    | { value: string }
    | undefined;
  return row?.value ?? null;
}

export function setSetting(key: string, value: string): void {
  const db = getDb();
  db.prepare("INSERT INTO settings (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value").run(
    key,
    value,
  );
}

export function deleteSetting(key: string): void {
  const db = getDb();
  db.prepare("DELETE FROM settings WHERE key = ?").run(key);
}

// 会话签名密钥：首次使用时自动生成并入库，重启不变
export function getAuthSecret(): string {
  let secret = getSetting("auth_secret");
  if (!secret) {
    secret = crypto.randomBytes(32).toString("hex");
    setSetting("auth_secret", secret);
  }
  return secret;
}
