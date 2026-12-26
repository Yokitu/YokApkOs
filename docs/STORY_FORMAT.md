# 剧情 JSON 格式（很简单，就四个东西）

一个 `.json` 文件 = 一章剧情。把文件放到 **TiryWebsite 仓库的 `Tirvod/YokituAPK_OS/`** 目录下，App 里在「任务管理器 → 同步剧情」点一下就能读全部有效剧情。

| 元素 | 字段 | 说明 |
| --- | --- | --- |
| 旁白 | `narration` | 灰色居中斜体的一行，用来写环境、动作、气氛。可以留空 |
| 角色的话 | `lines` | 字符串数组，一句一条，按顺序逐条弹出来（带逐字显示效果） |
| 选项 | `choices` | 玩家可点的按钮，每个选项能跳去不同节点、给不同好感度 |
| 奖励（好感度） | `affinity` | 整数。进节点时的 `affinity` 是进门奖励，选项里的 `affinity` 是选择奖励 |
| 命令（可选） | `shell` | 跑到这个节点时跑一条 shell 命令，要你确认一次；危险命令每次都问 |

更完整的写法、条件剧本、manifest 与 `shell` 的危险词表，见 [`STORY_CONDITIONS.md`](STORY_CONDITIONS.md)。
