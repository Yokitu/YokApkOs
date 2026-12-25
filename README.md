# YokituOS

一个把自己伪装成「操作系统」的聊天 / 剧情 App。Kotlin + Jetpack Compose（Material3），单 Activity，数据全部存在本机。

> 它自己管自己叫 APK OS，但那只是设定里的名字；应用名是 **YokituOS**。

## 下载

去 [Releases](https://github.com/Yokitu/YokApkOs/releases) 拿最新的 `YokituOS-<版本>-<构建号>.apk`。

- **release 包 + 固定签名**：后续版本可以直接覆盖安装，不用每次卸载重装。
- 从旧的 debug 签名版切过来需要先卸载一次（会清本地记录，建议先在设置里导一份备份）。
- 装好后到「关于」页看「构建」后面的编号，和 Release 标题对得上就是新版。

## 功能

- **剧情模式**：JSON 剧本，节点、旁白、分支选项、逐字显示；章节读完自动接下一章，全部读完停在「敬请期待」。
- **多角色**：不止两个角色，可以添加、删除、改名、改亮色 / 暗色，切换当前角色。
- **奖励系统**：好感度（-1000~1000）、糖果、小花、心情（-100~100，单次 ±15），都可以为负。
- **时令剧本**：`season` 写的日期前后 14 天内才会出现。
- **条件剧本**：好感 / 心情达标自动替换下一章；也可以挂上一章某个节点，从指定对话接着写。
- **一剧多角色对白**：台词可以写成 `[名字, 亮色, 暗色, 文本]`，别的角色用描边气泡，名字等于当前角色时用半透明气泡（不是对用户说的）。
- **非剧本短语**：聊天页点「🍬」可以吃掉或还给他，弹一句短话。
- **AI 对话**：任何 OpenAI 兼容接口（Base URL + Key + 模型），人设可改。
- **外观**：主题色预设 / 自选 / 从壁纸取色；开机 Logo 跟着主题色变色；顶部有 OS 状态条。
- **晃动提示**：有意晃一下手机弹当前页面说明，可在设置关掉。
- **十章结局**：官方剧情十章读完后象征性重启：关机 → 带 Logo 的更新屏 → 恭喜弹窗。
- **备份**：导出 `backup_日期_时间.ykos`（设置 + 角色 + 聊天 + 奖励 + 进度），可恢复。
- **撤回**：点自己发过的消息，确认后退回那条之前的记录、好感度、奖励和剧情进度。

剧情格式见 [`docs/STORY_CONDITIONS.md`](docs/STORY_CONDITIONS.md)。

## 构建

```bash
# 本地（需要 Android SDK 35 + JDK 17）
./gradlew :app:assembleRelease -PbuildTag=local
```

推 `main` 会自动跑 GitHub Actions：`assembleRelease` → 用仓库里的 `ci/release-keystore.b64` 解出固定签名 keystore → 发布到 `nightly` 和以构建号为 tag 的独立 Release。

签名参数可用环境变量覆盖：`KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`（默认 `yokituos` / `yokitu` / `yokituos`）。

## 目录

```
app/src/main/java/com/yokitu/yokapkos/
├── AppViewModel.kt        # 剧情推进、奖励、多角色、条件剧本、备份
├── YokApp.kt / MainActivity.kt
├── data/                  # 设置与存档、剧情仓库、同步、模型
└── ui/                    # AppRoot（OS 壳）/ home / yocitu / settings / about / theme
ci/                        # 固定签名 keystore（base64）
docs/                      # 剧情格式说明
```

## License

MIT
