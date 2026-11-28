# GPT Image Studio App（KMP / Compose Multiplatform）

C 端 Android / iOS 客户端，对接本地 Next.js 后端 API（登录、注册、提交生成任务、轮询进度、作品列表）。

> 按要求**未在开发机本地构建**，源码已就绪：用 Android Studio 打开 `mobile-app/` 目录即可。

## 工程结构

```
mobile-app/
├── gradle/
│   ├── libs.versions.toml          # 版本目录（Kotlin 2.1 / CMP 1.7.3 / Ktor 3 / Coil 3）
│   └── wrapper/gradle-wrapper.properties
├── settings.gradle.kts
├── gradle.properties
└── composeApp/
    └── src/
        ├── commonMain/kotlin/com/gis/app/
        │   ├── App.kt                    # 根组件：会话探测 + 底部导航（创作/作品/我的）
        │   ├── network/GisApi.kt         # Ktor 客户端 + Cookie 会话 + DTO + 接口封装
        │   ├── ui/theme/Theme.kt         # 深色主题
        │   ├── ui/screens/LoginScreen.kt # 登录 / 注册
        │   ├── ui/screens/CreateScreen.kt# 创作页（提示词/模型/比例/分辨率/质量/参考图）
        │   ├── ui/screens/WorksScreen.kt # 作品页（进行中任务每 5 秒轮询）
        │   ├── ui/screens/ProfileScreen.kt
        │   └── ui/components/WorkCard.kt # 作品卡片（图片/进度/失败原因 + 详情弹窗）
        ├── androidMain/                  # MainActivity + Manifest（含 INTERNET、明文 http 权限）
        └── iosMain/                      # ComposeUIViewController 入口（iOS 壳工程自行生成）
```

## 快速开始（Android）

1. 用 **Android Studio**（Ladybug 或更新）打开 `mobile-app/` 目录，等待 Gradle Sync
   - 若提示 wrapper 相关问题，选择让 AS 修复或使用本地已安装的 Gradle（≥ 8.11）
2. 确认服务器地址：`composeApp/src/commonMain/kotlin/com/gis/app/network/GisApi.kt`
   ```kotlin
   var baseUrl: String = "http://192.168.31.10:3000"   // 当前指向局域网后端主机
   // Android 模拟器访问宿主机用 http://10.0.2.2:3000；IP 变了改这里即可
   ```
3. 先启动后端：在 `mobile-app/` 外的项目根目录运行 `npm run start`（或 `npm run dev`）
4. 选择 `composeApp` 的 Android 运行配置 → Run

> 后端默认账号体系：首个账号在**网页端登录页**初始化（角色 = 管理员）；App 端用「立即注册」创建普通用户账号。Key/服务地址等运营配置在网页端 `/admin` 管理控制台维护。

## iOS

- Kotlin 侧已包含 iOS（iosArm64 / iosSimulatorArm64）target 和 `MainViewController()` 入口
- Xcode 壳工程建议用 JetBrains Fleet / Android Studio 的 **KMP 向导**生成 `iosApp` 目录后挂接 `composeApp` 模块（生成向导会自动创建 Framework 引用配置）

## 主要依赖

| 库 | 用途 |
| --- | --- |
| Compose Multiplatform 1.7.3 (Material3) | UI |
| Ktor 3.x（core / content-negotiation / cookies / logging） | 网络请求，`HttpCookies` 维护登录会话 |
| kotlinx-serialization | DTO 解析（ignoreUnknownKeys 容错） |
| Coil 3（coil-compose + coil-network-ktor3） | 生成结果图片加载 |

## 与后端接口的对应关系

| App 功能 | 后端接口 |
| --- | --- |
| 登录 / 注册 / 退出 | `POST /api/auth/login` `register` `logout` |
| 初始化状态探测 | `GET /api/auth/status` |
| 提交生成任务 | `POST /api/generate` |
| 作品列表 | `GET /api/tasks`（按当前用户过滤） |
| 进度轮询 | `GET /api/tasks/{taskId}`（服务端代理查询上游） |

登录态由后端签发的 HttpOnly Cookie 维持，Ktor 的 `HttpCookies` 插件自动携带；「退出登录」会调用后端清除接口并清空本地 Cookie 存储。
