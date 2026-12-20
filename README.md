# YokApkOs

**Yokitu "OS" :)**

> 一个 Android App（APK），名字叫“APK OS”，并不是真的 .iso 操作系统镜像。

> 现在下载效果会不符合预期:)

## 📖 这是什么？

**YokApkOs** 是一个面向 Android 的 App，里面住着 **Yocitu** —— Yokitu 的分身（男生）。

在这里，你可以通过这个伪操作系统（就是个 apk，不要当真啦～）和 Yocitu 聊天，体验另一世界观下的独特交互。

> 💡 注：它与主小说《Tirvod Rilet (TrVR)》是不同故事线，但会相关（例如 Yk 与 Jd 的相遇，Yc 是知道的）。

## ✨ 现在有什么

| 页面 | 内容 |
| --- | --- |
| **开始（初次引导）** | 欢迎页 → 新手教程（聊天 / 剧情 / AI / 好感度）→ 起用户名 |
| **主页** | 聊天窗口：旁白、台词（逐字弹出，点一下补全）、选项、继续按钮；顶栏显示章节与好感度；可在「剧情 / AI」间切换 |
| **角色** | 当前人设是谁、怎么相处、好感度进度（官方 / 自定义分别介绍） |
| **设置** | 用户名、角色人设（官方只读 / 自定义可改）、AI 接口（Base URL / Key / 模型）、剧情同步、主题（浅色 / 深色 / 主题色 / 壁纸取色）、清空数据 |
| **关于** | 版本与构建号、项目介绍、相关链接、技术栈、团队、协议 |

- **人设**：默认是官方 Yocitu（人设锁定，AI 模式下只能预览不能改）；切到「自定义」后可以自己写角色名和 AI 人设、同步自己仓库的剧情，官方剧情不再同步。
- **剧情模式**：点「继续」逐句推进，出现选项时选择，不同选项给不同好感度（0–1000，同一节点只加一次）。
- **AI 模式**：填任意 OpenAI 兼容接口即可自由对话，和剧情共用一个聊天窗口（AI 模式不加减好感度）。
- **撤回**：点自己发出去的消息，确认后那条及之后的记录会被删掉，好感度与剧情进度一起回退。
- **剧情同步**：优先走网站直链（`tiry.itlaozai.top`），不通再退 GitHub API / jsDelivr / 反代，之后离线可读；App 内置一章示例。
- **主题**：不再锁死绿色，8 个预设色 + 自定义 `#RRGGBB` + 从壁纸取色。
- **本地优先**：用户名、聊天记录、好感度、API Key 全存在本机，无广告、不收集数据。

## 📦 下载 APK

每次 push 到 `main` 都会自动构建，并发布到两个地方：

- **最新构建（稳定入口）**：[Releases · nightly](https://github.com/Yokitu/YokApkOs/releases/tag/nightly)（tag 固定是 `nightly`，文件每次覆盖）
- **本次构建的独立 Release**：tag 就是构建号，例如 [`b28-d66fcd8`](https://github.com/Yokitu/YokApkOs/releases/tag/b28-d66fcd8) —— 「发行版」列表里每多一条新记录，就是一个新版本

两种文件都是同一个包：

- `APKOS-<版本号>-<构建号>.apk` —— 每次构建都不同，拿到手就知道是哪一版
- `app-debug.apk` —— 稳定链接，内容每次同步更新

装完去「关于」页看 `版本 0.2.0（2）· 构建 bXX-xxxxxxx`，对得上就是新版（debug 签名，升级前请先卸载旧版）。

## 📝 剧情怎么写

看 **[docs/STORY_FORMAT.md](./docs/STORY_FORMAT.md)**，只有四个东西：`narration`（旁白）、`lines`（角色的话）、`choices`（选项）、`affinity`（好感度）。

剧情文件放在 **[TiryWebsite/Tirvod/YokituAPK_OS](https://github.com/Yokitu/TiryWebsite/tree/main/Tirvod/YokituAPK_OS)**，App 里「设置 → 剧情同步」（从 GitHub 或 [这里](https://tiry.itlaozai.top/Tirvod/YokituAPK_OS/manifest.json) ）点一下就能读到全部有效剧情。

新增一章时，记得把文件名加进同目录的 `manifest.json`（不想加也行，会退到 GitHub API，但有每小时 60 次的限制）。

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
├─ AppViewModel.kt        # 设置 / 剧情 / AI / 同步 / 撤回 全部状态
├─ data/                  # 数据层：设置、聊天存档、剧情、同步、AI 客户端、人设
└─ ui/
   ├─ AppRoot.kt          # 主题 + 底部导航（主页 / 角色 / 设置 / 关于）
   ├─ onboarding/         # 初次引导（欢迎 → 教程 → 用户名）
   ├─ home/               # 聊天窗口
   ├─ yocitu/             # 角色信息页
   ├─ settings/           # 设置
   ├─ about/              # 关于
   ├─ components/         # 通用卡片 / 输入框
   └─ theme/              # Material3 配色（种子色生成 + 壁纸取色）
app/src/main/assets/stories/   # 内置示例剧情
```

## 🔨 构建

仓库自带 GitHub Actions（`.github/workflows/android.yml`）：每次 push 到 `main` 会自动构建 debug 与 release（debug 签名）APK，同时发布到 `nightly`（稳定链接）和一个以构建号命名的 Release（发行版列表里能看到每一次构建）。

本地构建需要 JDK 17 + Android SDK 35：

```bash
gradle :app:assembleDebug
gradle :app:assembleDebug -PbuildTag=mytag   # 想让「关于」页显示指定构建号时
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
