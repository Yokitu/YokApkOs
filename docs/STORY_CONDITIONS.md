# 剧情条件与用户名插值（0.3.0 起）

两个新规则，都是**向后兼容**的：旧剧情 JSON 一个字不用改，行为跟以前完全一样。

## 1. {user_name} 替换

台词、旁白、选项文字里写 `{user_name}`，运行时会换成用户在设置里填的用户名；没填就是「你」。

```json
{
  "id": "hi",
  "narration": "{user_name} 推门进来的时候，屋里刚亮灯。",
  "lines": ["{user_name}，今天怎么这么晚？"]
}
```

AI 对话模式本来就带用户名，这条只针对剧情 JSON。

## 2. 按好感度选输出（node.variants）

节点多一个可选字段 `variants`：一组「条件 + 台词」。从上往下匹配，**第一条 minAffinity ≤ 好感度 ≤ maxAffinity 并且 lines 非空的**生效，用来取代节点自己的 `lines`。一条都不命中就还是用 `lines`。

```json
{
  "id": "meet_again",
  "narration": "他又在同一个位置站着。",
  "lines": ["早。"],
  "variants": [
    { "minAffinity": 600, "lines": ["……你今天来得比平时早。我把位置给你留着了。"] },
    { "minAffinity": 200, "maxAffinity": 599, "lines": ["又见面了。"] }
  ]
}
```

- `minAffinity` 默认 0，`maxAffinity` 默认 1000（好感度总范围 0–1000）。
- 只写 `minAffinity` 就是「大于等于多少才说这句」；只写 `maxAffinity` 就是「小于等于多少才说」。
- 想写「小于 300 用一种，大于等于 300 用另一种」，就两条：`{ "maxAffinity": 299, ... }` 和 `{ "minAffinity": 300, ... }`。
- 变体只换台词，旁白 `narration`、选项 `choices`、跳转 `next` 还是节点自己的。

## 3. 按好感度选输入（choice.minAffinity / maxAffinity）

选项多两个可选字段，条件不满足的选项**不出现在界面上**：

```json
"choices": [
  { "text": "拍拍他的肩", "next": "pat", "affinity": 5, "minAffinity": 300 },
  { "text": "站远一点", "next": "step_back" }
]
```

- 条件不写 = 一直可见，旧剧情不受影响。
- 如果一个节点的选项全被条件挡住，就按节点自己的 `next` 往下走（`next` 为空则判定本章结束），不会卡住。
- 撤回消息时好感度一起回退，选项的可见性也就跟着回去。

## 4. 校验要点

- `minAffinity` / `maxAffinity` 必须是 0–1000 的整数，且 `minAffinity ≤ maxAffinity`。
- 条件取的是**当前**好感度，不是进入节点时快照值；同一节点里先加好感再出选项时，看到的是加完之后的值。
- 一个节点同一时刻只会显示一组台词，`revealed` 的进度按命中那组算；中途好感度变化不会把已经吐出来的台词收回去。
