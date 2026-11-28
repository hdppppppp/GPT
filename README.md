# GPT Image Studio

gpt-image-2 系列图片生成产品，包含两部分：

| 端 | 形态 | 目录 | 面向 |
| --- | --- | --- | --- |
| **App（C 端）** | Kotlin Multiplatform + Compose 应用 | `mobile-app/` | 注册用户：创作、看作品 |
| **Web（管理端 + 创作台）** | Next.js (App Router) + React + Ant Design | `src/` | 运营者/管理员：Key 轮询配置、用户管理；也可网页创作 |
| **后端 API** | Next.js Route Handlers + SQLite | `src/app/api/` | 两个端共用 |

## 功能总览

- **角色体系**：首个初始化账号为管理员（admin），App/网页注册账号为普通用户（user）
- **C 端 App**：登录/注册 → 创作（提示词、模型、比例、分辨率、质量、参考图）→ 作品列表（进行中任务每 5 秒轮询进度）→ 我的
- **任务按用户隔离**：普通用户只看自己的任务；管理员在 Web 端创作台亦可见自己的
- **API Key 多把轮询**（管理端维护）：创建任务按顺序轮转分配；进度查询优先用创建任务的那把 Key；401 记录到对应 Key 的最近错误
- **会话认证**：scrypt 密码 + HMAC 签名 HttpOnly Cookie（7 天）；账号删除后旧会话立即失效

## 快速开始

### 后端 + Web（本目录）

```bash
npm install
npm run build && npm run start     # 打开 http://localhost:3000
```

首次打开网页端登录页会要求**初始化管理员账号**（该账号即管理员）。之后进入 `/admin` 管理控制台：
1. 添加上游 API Key（`sk-...`，可多把轮询）
2. 服务地址默认 `https://apisweet.com`，一般无需修改

所有配置存于本地 SQLite（`data/app.db`），不使用环境变量。

### App（`mobile-app/`，未在本地构建）

用 Android Studio 打开 `mobile-app/`，改好服务器地址（`GisApi.kt` 的 `baseUrl`，模拟器默认 `http://10.0.2.2:3000`，真机改为电脑局域网 IP）后直接运行。详见 `mobile-app/README.md`。

## 数据库表（data/app.db，WAL，自动建表迁移）

| 表 | 用途 |
| --- | --- |
| `tasks` | `task_id`、`user_id`（归属）、`api_key_id`（创建时用的 Key）、参数、`status`、`progress`、`result_urls`、`error_message` |
| `api_keys` | Key：`api_key`（唯一）、`enabled`、`last_used_at`、`last_error` |
| `users` | `username`、`password_hash`（scrypt）、`role`（admin/user） |
| `settings` | `base_url`、`query_url_template`、`auth_secret`（会话签名密钥，自动生成） |

## 本项目接口文档

统一返回结构：成功 `{ "code": 0, "msg": "success", "data": ... }`；失败 `{ "code": "<错误码>", "msg": "<中文提示>" }`（HTTP 状态与语义一致）。

除 `/api/auth/*` 外全部需要登录（未登录 401）；`/api/keys*`、`/api/settings`、`/api/admin/*` 仅管理员（普通用户 403）。

### 认证

| 接口 | 说明 |
| --- | --- |
| `GET /api/auth/status` | 是否需要初始化（无任何账号时 `needsSetup: true`） |
| `POST /api/auth/setup` | 初始化管理员（仅无账号时可用），`{ username, password }`，成功自动登录 |
| `POST /api/auth/login` | 登录 |
| `POST /api/auth/register` | 用户自助注册（普通用户角色），成功自动登录 |
| `POST /api/auth/logout` | 退出登录 |

### 管理（仅管理员）

| 接口 | 说明 |
| --- | --- |
| `GET /api/keys` / `POST /api/keys` | Key 列表 / 添加 |
| `PATCH /api/keys/{id}` / `DELETE /api/keys/{id}` | 启用禁用 / 删除 |
| `GET /api/users` → `GET /api/admin/users` | 用户列表 |
| `DELETE /api/admin/users/{id}` | 删除用户（同时清理其任务；不能删自己） |
| `GET /api/settings` / `PUT /api/settings` | 服务地址读取 / 保存 |

### 生成任务（需登录）

| 接口 | 说明 |
| --- | --- |
| `POST /api/generate` | 创建任务。`model`（三个模型之一）、`prompt`（必填）、`images`（http/https 参考图数组，≤10 张）、`aspectRatio`、`imageSize`、`quality` |
| `GET /api/tasks` | 当前用户最近 100 条（按创建时间倒序，不请求上游） |
| `GET /api/tasks/{taskId}` | 详情；`IN_PROGRESS` 时代理查询上游并回写。普通用户仅能查自己的任务 |

任务状态：`IN_PROGRESS` / `SUCCESS`（`resultUrls`） / `FAILED`（`errorMessage`），`progress` 0-100。

## 上游接口（apisweet.com）

- 创建：`POST /v1/draw/completions`，认证 `Authorization: Bearer sk-...`
  - 参数：`model`（gpt-image-2 / gpt-image-2.5-flare / gpt-image-2.5-sunburst）、`prompt`、`images`（http/https 数组）、`aspectRatio`（1:1、4:3、3:4、16:9、9:16、3:2、2:3、2:1、1:2）、`imageSize`（1K/2K/4K）、`quality`（low/medium/high，默认 high）
  - 成功响应：`{ "code": 200, "msg": "success", "data": { "task_id": "xxxxx", "status": "IN_PROGRESS" } }`
- 查询：`GET /v1/draw/result/{task_id}`
  - 响应：`{ code: 200, task_id, state: IN_PROGRESS/COMPLETED/FAILED, progress, created_at, completed_at, result: { image_url }, error }`
  - `COMPLETED` → 读取 `result.image_url`；`FAILED` → 读取 `error.message`
- 错误码：400 `INVALID_REQUEST`/`MISSING_PROMPT`/`INVALID_MODEL`/`MISSING_ID`；401 `INVALID_API_KEY`（记录到 Key 最近错误）；402 `INSUFFICIENT_BALANCE`/`INSUFFICIENT_QUOTA`；404 `TASK_NOT_FOUND`；429 `RATE_LIMIT_EXCEEDED`；500 `TASK_CREATE_FAILED`/`BALANCE_DEDUCT_FAILED`/`INTERNAL_ERROR`；502 `SERVICE_ERROR`/`MODEL_SERVICE_UNAVAILABLE`

以上错误码均映射为中文提示透传给前端。

## 常见问题

- **App 登录不上 / 提示网络失败**：确认 `baseUrl` 与后端地址一致；真机用电脑局域网 IP；后端需已启动
- **提示"尚未初始化"**：先在网页端登录页创建管理员账号
- **提示"尚未配置可用的 API Key"**：管理员到 `/admin` 添加启用的 Key
- **任务一直"生成中"**：看服务端 `[tasks] 查询任务 ... 状态失败` 告警日志；401 看该 Key 的「最近错误」、404 检查查询地址模板、429 稍后重试
- **忘记管理员密码**：删除 `data/app.db` 中对应 `users` 记录（或整库）后重新初始化
