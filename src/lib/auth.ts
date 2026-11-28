// 认证模块：账号密码（scrypt 加密）+ HMAC 签名 Cookie 会话（无状态，7 天有效）
// 签名密钥存放在 SQLite settings 表（auth_secret），重启不变
import crypto from "node:crypto";
import { getAuthSecret } from "./db";

export const COOKIE_NAME = "gis_session";
export const SESSION_MAX_AGE_SECONDS = 7 * 24 * 3600;
const SESSION_TTL_MS = SESSION_MAX_AGE_SECONDS * 1000;

export function hashPassword(password: string): string {
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = crypto.scryptSync(password, salt, 64).toString("hex");
  return `${salt}:${hash}`;
}

export function verifyPassword(password: string, stored: string): boolean {
  const [salt, hash] = stored.split(":");
  if (!salt || !hash) return false;
  const candidate = crypto.scryptSync(password, salt, 64);
  const expected = Buffer.from(hash, "hex");
  return candidate.length === expected.length && crypto.timingSafeEqual(candidate, expected);
}

function sign(payload: string, secret: string): string {
  return crypto.createHmac("sha256", secret).update(payload).digest("hex");
}

// 会话 token：{userId}.{过期时间戳}.{HMAC 签名}
export function createSessionToken(userId: number): string {
  const expiresAt = Date.now() + SESSION_TTL_MS;
  const payload = `${userId}.${expiresAt}`;
  return `${payload}.${sign(payload, getAuthSecret())}`;
}

export function verifySessionToken(token: string | undefined): number | null {
  if (!token) return null;
  const parts = token.split(".");
  if (parts.length !== 3) return null;
  const [userIdPart, expiresPart, signature] = parts;

  const expiresAt = Number(expiresPart);
  if (!Number.isFinite(expiresAt) || expiresAt < Date.now()) return null;

  const userId = Number(userIdPart);
  if (!Number.isInteger(userId) || userId <= 0) return null;

  const expected = sign(`${userIdPart}.${expiresPart}`, getAuthSecret());
  const expectedBuf = Buffer.from(expected);
  const actualBuf = Buffer.from(signature);
  if (expectedBuf.length !== actualBuf.length || !crypto.timingSafeEqual(expectedBuf, actualBuf)) {
    return null;
  }
  return userId;
}
