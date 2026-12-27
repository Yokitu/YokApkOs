# YokituOS

一个把自己伪装成「操作系统」的聊天 / 剧情 App。Kotlin + Jetpack Compose（Material3），多 Activity，数据全部存本机。

应用名就是 **YokituOS**，自带的启动器叫 **Tiyorium**。

## 下载

去 [Releases](https://github.com/Yokitu/YokApkOs/releases) 拿最新的 `YokituOS-<版本>-<构建号>.apk`。

- release 包 + 固定签名：后续版本可以直接覆盖安装，不用每次卸载重装。
- 从旧的 debug 签名版切过来需要先卸载一次（会清本地记录，建议先在设置里导一份备份）。
- 装好后到「关于」页看「构建」后面的编号，和 Release 标题对得上就是新版。

## 页面结构（0.10.0）

主页不是底部导航，是一张「多任务」列表：

| 页面 | 干什么 |
| --- | --- |
| 聊天 / AI | 剧情推进、多角色对话、AI 模式 |
| 任务管理器 | 好感 / 心情曲线（10 分钟到 7 天）、角色切换、AI 供应商、同步剧情、隐私仪表盘 |
| 设置 | 账户、Yokisogro 工坊、外观、数据、系统 |
| Tiyorium | 启动器：时钟、一目了然、电量与音乐提醒、常用应用、全部应用（可搜）、启动器设置 |

角色切换、AI 供应商、剧情同步已经整体搬到任务管理器，设置里不再重复放一份。

## 启动密码

只锁 YokituOS，Tiyorium 不要密码。三种样式随你挑：

- 4~16 位数字 PIN
- 4~16 位字母数字混用
- 3×3 图案（按顺序点四个以上圆点）

在 Tiyorium 设置里改。锁屏时长按标题就能「缩回去」；电视上按菜单键，或直接选「缩回去」。

## Tiyorium

- 可选桌面：manifest 里带了 HOME，装好后可以在系统里把它选成默认桌面，也能从应用列表直接打开。
- 「一目了然」文案按时段换：早上 5-8、中午 9-12、下午 13-17、晚上 18-22、半夜 23-4，另外还有一个「未开锁」。
- 文案默认在本地，也能从剧本源 manifest 的 `ui.glance` 一键同步（启动器设置里）。
- 长按任意处或按菜单键打开菜单，里面能进启动器设置。
- 常用应用：点开得多的排前面（最多四个），旁边是「全部应用」。
- 全部应用：按首字分组，能搜名字或包名；点开、长按出菜单（打开 / 应用信息 / 卸载 / 从常用里去掉）。
- 电视上方向键选中、确认键打开，按菜单键出「清空搜索 / 刷新列表 / 关掉」。
- 枚举本机应用要 `QUERY_ALL_PACKAGES`，卸载要 `REQUEST_DELETE_PACKAGES`，两个都已经在 manifest 里声明。

## 剧情里插 adb 指令

节点上写一个 `shell` 字段，跑到这个节点时会问一次：

```json
{ "id": "n9", "lines": ["我看一眼后台。"], "shell": "dumpsys activity processes" }
```

- 普通命令：确认一次，以后同类不再问。
- 危险命令（`reboot`、`recovery`、`pm clear`、`rm -rf`、`settings put` 等）：每次都问。
- 走 Shizuku 执行，输出结果会存到 `files/logs/shell_日期.txt`。
- 没开「允许角色使用 Shizuku」时不会跑，只会提醒你去开。

## 功能

- **剧情模式**：JSON 剧本，节点、旁白、分支选项、逐字显示；章节读完自动接下一章。
- **多角色**：可以添加、删除、改名、改亮色 / 暗色，切换当前角色（在任务管理器里）。
- **奖励系统**：好感度（-1000~1000）、糖果、小花、心情（-100~100，单次 ±15），都可以为负。
- **统计曲线**：每 2 秒采样一次，7 个时间窗可选，点曲线看当时的数值与奖励。
- **时令剧本**：`season` 写的日期前后 14 天内才会出现。
- **条件剧本**：好感 / 心情达标自动替换下一章；也可以挂上一章某个节点。
- **一剧多角色对白**：台词可以写成 `[名字, 亮色, 暗色, 文本]`，别的角色用描边气泡。
- **Yokisogro**：Scratch 式的剧情工坊，摆“旁白 / 台词 / 选项 / 好感变化 / 心情变化”块，存成 `角色名.yipp`，可分享。
- **AI 对话**：任何 OpenAI 兼容接口（Base URL + Key + 模型），人设可以来自剧本源 manifest。
- **外观**：主题色预设 / 自选 / 从壁纸取色；开机 Logo 跟着变色。
- **应用抽屉**：首字分组、按名字或包名搜索、常用应用排序，可卸载或跳应用信息。
- **电视友好**：遥控器方向键 + 确认键能走完所有页面，方向键难操作的地方按菜单键弹菜单。
- **晃动提示**：有意晃一下手机弹当前页面说明，可在设置关掉。
- **备份**：导出 `backup_日期_时间.ykos`（设置 + 角色 + 聊天 + 奖励 + 进度），可恢复。
- **撤回**：点自己发过的消息，确认后退回那条之前的记录。

剧情格式见 [`docs/STORY_CONDITIONS.md`](docs/STORY_CONDITIONS.md)，快查版见 [`docs/STORY_FORMAT.md`](docs/STORY_FORMAT.md)。

## 构建

```bash
# 本地（需要 Android SDK 35 + JDK 17）
./gradlew :app:assembleRelease -PbuildTag=local
```

推 `main` 会自动跑 GitHub Actions：`assembleRelease`、用仓库里的 `ci/release-keystore.b64` 解出固定签名 keystore、发布到 `nightly` 和以构建号为 tag 的独立 Release。构建失败时会把 gradle 日志尾巴贴成一个 issue，方便定位。

签名参数可用环境变量覆盖：`KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`（默认 `yokituos` / `yokitu` / `yokituos`）。

## 目录

```
app/src/main/java/com/yokitu/yokapkos/
  AppViewModel.kt        剧情推进、奖励、多角色、条件剧本、备份
  YokApp.kt              进程级容器：视图模型单例、统计采样
  MainActivity.kt        主页（带启动密码）
  ChatActivity.kt        聊天 / AI
  TasksActivity.kt       任务管理器
  SettingsActivity.kt    设置
  TiyoriumActivity.kt    启动器 + 启动器设置（应用抽屉在 ui/tiyorium/AppDrawer.kt）
  YokisogroActivity.kt   剧情工坊
  data/                  设置与存档、剧情仓库、同步、模型、统计、锁与文案
  ui/                    外壳 / 主页 / 聊天 / 任务 / 设置 / 锁屏 / 启动器 / 工坊 / 恢复
ci/                      固定签名 keystore（base64）
docs/                    剧情格式说明
```

## License

MIT
