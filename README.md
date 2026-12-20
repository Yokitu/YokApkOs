# YokApkOs

**Yokitu "APK OS" :)**

> 一个 Android App（APK），名字叫“APK OS”，并不是真的 .iso 操作系统镜像。

## 📖 这是什么？

**YokApkOs** 是一个面向 Android 的 App，里面住着 **Yocitu** —— Yokitu 的分身（男生）。

在这里，你可以通过这个伪操作系统（就是个 apk，不要当真啦～）和 Yocitu 聊天，体验另一世界观下的独特交互。

> 💡 注：它与主小说《Tirvod Rilet (TrVR)》是不同故事线，但会相关（例如 Yk 与 Jd 的相遇，Yc 是知道的）。

## ✨ 现在有什么

| 页面 | 内容 |
| --- | --- |
| **开始（初次引导）** | 欢迎页 → 新手教程（聊天 / 剧情 / AI / 好感度）→ 起用户名 |
| **主页** | 聊天窗口：旁白、Yocitu 台词、选项、继续按钮；顶栏显示章节与好感度；可在「剧情 / AI」间切换 |
| **Yocitu** | 他的介绍、世界观、相处方式、当前好感度 / 对话数 |
| **设置** | 用户名、AI 接口（Base URL / Key / 模型 / 人设补充）、剧情同步、主题、清空数据 |
| **关于** | 版本、项目介绍、相关链接、技术栈、团队、协议 |

- **剧情模式**：点「继续」逐句推进，出现选项时选择，不同选项给不同好感度（0–100）。
- **AI 模式**：填任意 OpenAI 兼容接口即可自由对话，和剧情共用一个聊天窗口（AI 模式不加减好感度）。
- **剧情同步**：从 GitHub 目录手动拉取全部剧情 JSON，之后离线可读；App 内置一章示例。
- **本地优先**：用户名、聊天记录、好感度、API Key 全存在本机，无广告、不收集数据。

## 📦 下载 APK

每次 push 到 `main` 都会自动构建并发布到 [Releases](https://github.com/Yokitu/YokApkOs/releases/tag/nightly)（tag：`nightly`），直接下 `app-debug.apk` 安装即可（debug 签名）。

## 📝 剧情怎么写

看 **[docs/STORY_FORMAT.md](./docs/STORY_FORMAT.md)**，只有四个东西：`narration`（旁白）、`lines`（Yocitu 的话）、`choices`（选项）、`affinity`（好感度）。

剧情文件放在 **[TiryWebsite/Tirvod/YokituAPK_OS](https://github.com/Yokitu/TiryWebsite/tree/main/Tirvod/YokituAPK_OS)**，App 里「设置 → 剧情同步」（从 GitHub 或 [我们的网站](https://tiry.itlaozai.top/Tirvod/YokituAPK_OS/manifest.json) ）点一下就能读到全部有效剧情。

最小例子：

```json
{
  "id": "yk_01",
  "title": "开机第一天",
  "start": "n1",
  "nodes": [
    {
      "id": "n1",
      "narration": "屏幕亮起。",
      "lines": ["……有人把我唤醒了。"],
      "next": "n2"
    },
    {
      "id": "n2",
      "narration": "光标闪了两下。",
      "lines": ["你先说点什么吧。"],
      "choices": [
        { "text": "你好，Yocitu。", "next": "", "affinity": 5 }
      ]
    }
  ]
}
```

## 🛠️ 技术栈

- Kotlin + Jetpack Compose + Material 3（单 Activity，无第三方 UI 库）
- kotlinx.serialization（设置 / 聊天存档 / 剧情）
- DataStore Preferences（本机设置）、OkHttp（AI 接口与 GitHub 同步）
- minSdk 26 · targetSdk 35 · JVM 17

## 📁 目录结构

```
app/src/main/java/com/yokitu/yokapkos/
├─ YokApp.kt              # Application + 手写依赖容器
├─ MainActivity.kt
├─ AppViewModel.kt        # 设置 / 剧情 / AI / 同步 全部状态
├─ data/                  # 数据层：设置、聊天存档、剧情、同步、AI 客户端
└─ ui/
   ├─ AppRoot.kt          # 主题 + 底部导航（主页 / Yocitu / 设置 / 关于）
   ├─ onboarding/         # 初次引导（欢迎 → 教程 → 用户名）
   ├─ home/               # 聊天窗口
   ├─ yocitu/             # Yocitu 信息页
   ├─ settings/           # 设置
   ├─ about/              # 关于
   ├─ components/         # 通用卡片 / 输入框
   └─ theme/              # Material3 配色
app/src/main/assets/stories/   # 内置示例剧情
```

## 🔨 构建

仓库自带 GitHub Actions（`.github/workflows/android.yml`）：每次 push 到 `main` 会自动构建 debug 与 release（debug 签名）APK，并在 Actions 运行页面的 **Artifacts** 里提供下载。

本地构建需要 JDK 17 + Android SDK 35：

```bash
gradle :app:assembleDebug
```

> 仓库里没有提交 Gradle Wrapper 的 jar，所以用系统安装的 Gradle 8.9（或让 Android Studio 自己生成 wrapper）。

## 🔗 相关链接

- **Tiry 团队官网**：[tiry.itlaozai.top](https://tiry.itlaozai.top/)
- **TiryWebsite 主仓库**：[Yokitu/TiryWebsite](https://github.com/Yokitu/TiryWebsite)
- **剧情文件目录**：[TiryWebsite/Tirvod/YokituAPK_OS](https://github.com/Yokitu/TiryWebsite/tree/main/Tirvod/YokituAPK_OS)

## 👥 团队信息

- **开发者**：天边橒（团长）· [@Yokitu](https://github.com/Yokitu)
- **团队**：Tiry 团队

> 都是学生党，更新可能较慢，敬请谅解。

## 📄 开源协议

本项目采用 [MIT License](./LICENSE) 开源协议。
