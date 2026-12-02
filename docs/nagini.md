# 纳吉尼（Nagini）召唤机制 · 实现说明

伏地魔专属机制的 **P0（骨架）** 版本。定位是**机制**而不是技能：不占 Z/X/C/V 四个技能槽，
也不占 R 大招槽（大招仍是阿瓦达索命）。

## 当前实现范围

| 已实现 | 说明 |
|---|---|
| 自动召唤 | `voldemort_presence` 被动在**每回合开始**召唤 1 条纳吉尼 |
| 跟随 / 索敌 | 闲置时在主人 4 格内随机点待命；主人 16 格内出现敌人自动追击；距主人 ≥24 格强制回防 |
| 咬击 | 1 秒 1 次：3 伤害 + 中毒 I 4 秒；对**已标记**目标 4.5 伤害；未标记目标附 3 秒发光 |
| 可被击杀 | 30 生命，只有**敌方参赛玩家**能伤到它；环境伤害、队友、自己都无效 |
| 联动 | 抗性 I 与蛇存活绑定；蛇死亡 → 灵魂反噬 + 45 秒重召；黑魔标记优先索敌 |
| 操作 | 主人潜行 = 召回（零新键位、零新网络包） |
| 表现 | GeckoLib 模型 + 2 秒循环 `slither` 动画；头顶血条 |
| 清理 | 主人淘汰 / 离开 / 断线 / 换职业 / 回合与对局结束都会移除 |
| 表现 | GeckoLib 模型 + 2 秒循环 `slither` 动画；32 秒不移动时动画降速到 0.55× |
| 调试 | `/ac nagini`（OP）在面前召唤一条，可在主城直接看模型 |

## 数值（P0）

| 参数 | 值 | 备注 |
|---|---|---|
| 生命 | 30 | 约 2 个常规技能 |
| 移速 | 0.32 | 略快于玩家步行 |
| 攻击 | 3 / 1 秒 | 标记目标 4.5 |
| 中毒 | 4 秒 | 不叠加 |
| 索敌 | 主人半径 16 格 | 黑魔标记目标优先 |
| 强制回防 | 距主人 ≥ 24 格 | 放弃追击、回到主人身边 |
| 闲置 | 主人半径 4 格内的随机点 | 每 80 tick 或主人走远后重新选点 |
| 紧急传送 | 48 格 | 仅作寻路卡死的兜底 |
| 击退抗性 | 0.6 | |

## 行为状态

```
IDLE（在主人 4 格内随机点待命）
  └─ 主人 16 格内出现敌人 → HUNT
HUNT（追敌 / 咬击）
  ├─ 目标死亡、跨维度、离蛇超 40 格 → 回 IDLE
  └─ 距主人 ≥ 24 格 → 强制放弃目标 → IDLE 并朝主人靠拢（40 tick 内不再索敌）
任意 --主人失效/跨维度/淘汰/换职业--> 移除
```

`tick()` 里手写 AI（每 10 tick 重新寻路、索敌扫描），没有使用原版 Goal，避免和本模组的队伍规则冲突。
闲置点会先做 8 次尝试，要求脚下有实体方块、身体两格为空，避免选到方块里。

## 代码入口

| 文件 | 作用 |
|---|---|
| `src/main/java/com/arcaneclash/entity/NaginiEntity.java` | 实体、AI、召唤/清理、GeckoLib 动画控制器 |
| `src/main/java/com/arcaneclash/classsystem/Passives.java` | `VoldemortPresencePassive`：每回合召唤 + 抗性 I |
| `src/main/java/com/arcaneclash/game/MatchManager.java` | `allowDamage` 伤害白名单、`onNaginiKilled`、淘汰/重置/断线清理 |
| `src/main/java/com/arcaneclash/spell/SpellTargeting.java` | `isAlly` / `isFriendlySummon`：友方召唤物不挡主人射线、不吃主人 AoE |
| `src/main/java/com/arcaneclash/spell/SpellCatalog.java` | 敌方大招的 `enemiesInRadius` 也能命中纳吉尼 |
| `src/client/java/com/arcaneclash/client/NaginiModel.java` / `NaginiRenderer.java` | 客户端渲染 |
| `src/main/java/com/arcaneclash/command/ArcaneClashCommands.java` | `/ac nagini` 调试命令 |

## 资产管线

美术源文件已放进仓库：`tools/nagini/`（`.bbmodel` + 5 张 16×16 贴图）。

```powershell
python tools/build_nagini_assets.py
```

脚本会把 Blockbench 工程转换成 GeckoLib 需要的三件套：

- `assets/arcane_clash/geo/entity/nagini.geo.json`
- `assets/arcane_clash/animations/entity/nagini.animation.json`
- `assets/arcane_clash/textures/entity/nagini.png`（5 张 16×16 贴图打包成 128×64 图集）

因为 GeckoLib 一个模型只能用一张贴图，而原模型每个面指向不同贴图，所以脚本把 5 张贴图
拼成图集，并把每个面的 UV 偏移到对应格子（2× 放大，保持像素风锐利）。

## 测试方法

1. `./gradlew runClient`
2. 主城直接 `/ac nagini`：看模型、动画、跟随与寻路；
3. 完整流程：`/ac game open` → `/ac join` → `/ac team join red` → `/ac class select voldemort`
   → 另开一个客户端进蓝队 → `/ac game start`，验证召唤、索敌、咬击、击杀与回合重置。

## 联动（已实现）

| 联动 | 规则 |
|---|---|
| 抗性 I | **仅当纳吉尼存活时**生效；蛇被击杀/移除立即失效，重召后恢复 |
| 灵魂反噬 | 蛇被击杀 → 伏地魔获得 **3 秒缓慢 II + 虚弱 II**，并收到提示 |
| 屠蛇者 | 击杀蛇的玩家获得 **10 秒移速 I + 吸收 I**，并有 actionbar 提示 |
| 重召 | 死亡后 **45 秒**自动重召；仅在对局进行中、主人存活时计时 |
| 血条 | 蛇头顶显示血条，随生命值实时变化 |
| 潜行召回 | 主人潜行时蛇放弃目标、回到主人身边；松开后恢复索敌 |
| 音效 | 召唤 / 咬击 / 死亡使用**自制 OGG 音效**（见下方来源，均为 CC0） |

## 音效来源

| 用途 | 文件 | 来源 | 许可 |
|---|---|---|---|
| 召唤 | `sounds/nagini_summon.ogg`（1.2s） | [Magic Spell 02](https://freesound.org/s/455205/) by LilMati | CC0 |
| 咬击 | `sounds/nagini_bite.ogg`（0.6s） | [Snake Hiss](https://freesound.org/s/553374/) by xoiziox（截取） | CC0 |
| 死亡 | `sounds/nagini_death.ogg`（0.9s） | [monster_sound_medium_death](https://freesound.org/s/559621/) by Leadstarson | CC0 |

三条音效都用了 ffmpeg 截短、单声道 44.1kHz、Vorbis q5 重新编码；CC0 不要求署名，这里记录仅为可追溯。

## 下一阶段（尚未实现）

- 击杀播报增强、屠蛇者增益
- 召唤特效打磨（音效已补齐）
- 多蛇上限 / 团队共享限制
