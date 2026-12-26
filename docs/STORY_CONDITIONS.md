# 剧情格式说明（0.9.0）

一份剧情就是一个 JSON（或 JSON 数组），旧版本写法全部仍然有效。

## 基本结构

```json
{
  "id": "01_meet",
  "title": "01 · 初次开机",
  "start": "n1",
  "nodes": [
    { "id": "n1", "narration": "屏幕亮了。", "lines": ["第一次见面，{user_name}。"], "next": "n2" }
  ]
}
```

- `lines` 里写字符串就是当前角色在说。
- `{user_name}` 会换成用户的用户名，没填就显示「你」。

## 奖励：好感 / 糖果 / 小花 / 心情

节点和选项都可以带奖励，可以为负：

```json
{ "id": "n2", "lines": ["给你一颗糖。"], "affinity": 5, "candy": 1, "flower": 0, "mood": 3 }
```

- 好感度范围 -1000 ~ 1000；心情 -100 ~ 100，单次变化最多 ±15，写大了会截断。
- 糖果、小花只是数字，不会减到负数。
- 同一节点（同一组奖励值）只发一次，来回跑图不会重复领。

## 一剧多角色：台词可以带说话人和配色

`lines` 的元素支持四种写法：

```json
"lines": [
  "（默认：当前角色说）",
  ["西策铁", "#3D7BF7", "#12244A"],
  ["西策铁", "#3D7BF7", "#12244A", "我没意见。"],
  { "name": "西策铁", "light": "#3D7BF7", "dark": "#12244A", "text": "随你。" }
]
```

- 写成 `[名字, 亮色, 暗色]` 时，后面紧跟的一条同名字的台词（或直接用四元数组）会用这个配色。
- 名字不是当前角色：不填充、只有边缘的对话框，表示他在对用户说话。
- 名字就是当前角色：半透明对话框，表示这句话不是对用户说的（自言自语 / 内心 / 环境音）。

## 按好感 / 心情选台词（variants）

```json
"variants": [
  { "minAffinity": 600, "lines": ["……你今天来得比平时早。"] },
  { "minAffinity": 200, "maxAffinity": 599, "lines": ["又见面了。"] },
  { "maxMood": -20, "lines": ["不太想说话，你自便。"] }
]
```

从上往下、第一条命中的生效；一条都不命中就用节点自己的 `lines`。

## 按好感 / 心情选选项

```json
"choices": [
  { "text": "拍拍他的肩", "next": "pat", "affinity": 5, "minAffinity": 300 },
  { "text": "站远一点", "next": "step_back", "minMood": -10 }
]
```

条件不满足的选项不显示；全被挡掉时按节点的 `next` 走。

## 时令剧本

```json
{ "id": "25_christmas", "season": "12-25", "seasonWindow": 14 }
```

只在 `MM-DD` 前后 `seasonWindow` 天（默认 14）内出现，其余时间像不存在一样。

## 条件剧本（两种）

一、达标就替换下一章：

```json
{
  "id": "09_alt",
  "requires": { "affinityMin": 500, "moodMin": 10 },
  "priority": 10
}
```

到下一章时，只要条件成立，就用它替掉按顺序的那一章；`priority` 大的优先。

二、从上一章的指定对话接下去：

```json
{
  "id": "08b_branch",
  "afterStoryId": "08_main",
  "afterNodeId": "n2",
  "startAt": "n3"
}
```

上一章《08_main》在节点 `n2` 结束时，下一章就是本剧本的 `n3`。`afterNodeId` 不写就是不管停在哪个节点都接。

优先级：链接剧本（afterStoryId）大于条件剧本（requires）大于顺序下一章。

## 让剧情跑一条命令（shell）

节点上写 `shell`，跑到这里会先问你一次，再由 Shizuku 以 shell 身份执行：

```json
{ "id": "n9", "narration": "你把手搭在键盘上。", "shell": "dumpsys activity processes", "next": "n10" }
```

- 写不写 `adb shell` 前缀都行，会自己去掉。
- 普通命令：确认过一次，以后同类不再问。
- 危险命令（`reboot`、`recovery`、`bootloader`、`fastboot`、`rm -rf`、`pm uninstall`、`pm clear`、`pm grant`、`settings put`、`setprop`、`am force-stop`、`wipe`、`mkfs`、`dd if=` 等）：每次都问。
- 多行命令用分号连起来写，不要换行。
- 输出丢到 `files/logs/shell_日期时间.txt`，弹窗里只显示前 2000 字。
- 没开「允许角色使用 Shizuku」（设置里的恢复页）时不会执行。

## manifest.json

同步只收 manifest 地址（任务管理器里的同步剧情）。manifest 三种写法都行：

```json
["01_meet.json", "02_talk.json"]
```

```json
{
  "files": ["01_meet.json", "02_talk.json"],
  "characters": [
    {
      "id": "yocitu",
      "name": "Yocitu",
      "light": "#0E7C68",
      "dark": "#5FE3C4",
      "official": true,
      "persona": "……",
      "eatPhrases": ["糖你吃了。甜不甜？"],
      "giveBackPhrases": ["给我的？那我收着。"]
    }
  ],
  "ui": {
    "glance": {
      "morning": "早上好。",
      "noon": "中午了，去吃饭。",
      "afternoon": "下午。",
      "evening": "晚上了。",
      "midnight": "半夜了，还不睡？",
      "locked": "未开锁"
    }
  }
}
```

- `characters` 会直接写进 App 的角色列表（标成官方，官方人设不可改，只可改配色）。**人设正文以 manifest 为准**，App 里的 System Prompt 用的就是这里的 `persona`。
- `ui.glance` 是启动器 Tiyorium 的「一目了然」文案；没写就用 App 内的默认文案。时段划分：早上 5-8、中午 9-12、下午 13-17、晚上 18-22、半夜 23-4。
- 文件按 manifest 所在目录拉，拉不到会自动换镜像再试。

## 非剧本短语

角色里的 `eatPhrases` / `giveBackPhrases` 就是聊天页点「🍬」后吃掉 / 还回去时弹的短话，支持 `{user_name}`。

## 校验要点

- `minAffinity` 或 `maxAffinity` 在 -1000 到 1000，`minMood` 或 `maxMood` 在 -100 到 100，且 min 不能大于 max。
- 条件取的是当前值；同一节点里先加好感再出选项，看到的是加完之后的值。
- 一个节点同一时刻只显示一组台词，已吐出来的不会因为好感度变化被收回。
- `shell` 字段不是必需的，旧剧情不用改。
