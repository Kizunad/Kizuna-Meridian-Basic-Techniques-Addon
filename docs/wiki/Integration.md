# 安装与宿主接入

将 `fabric/build/libs/kizuna-meridian-basic-techniques-addon-fabric-0.1.0-SNAPSHOT.jar` 装在服务端和客户端。
硬依赖功法库 `meridian_technique`、Human `meridian_human_host` 与进度 `meridian_progression`（进度成就挂在它下面），Java 25、Minecraft 26.2。
本仓依赖功法库工作区中的清单发现、书卷与卷轴公开接口；该接口相对早期 89e37ec 已更新。
不修改依赖仓源码，不安装已取消的试玩目录。

`fabric.mod.json` 通过 `meridian_technique:catalogs` 声明目录；功法库负责真实清单发现、目录校验、
卷轴注册、创造栏、按卷学习与施放。无自定义入口，无第二份目录注册代码。
图标路径为 `assets/<namespace>/textures/gui/technique/<path>.png`。
三式真元费用接受任意属性及游离态以上相态；相变后的真炁或带主属性真元也能支付，
无需另备无属性游离态真元。调息、轻步、蓄力仍分别收取整式总额 10、15、8 元，按绑定来源均分。

生存来源：三卷各向七种生人（村民、流浪商人、掠夺者、卫道士、唤魔者、女巫、幻术师）声明 `scroll_drops`，概率 0.05。
Threatening 学卷表让这七种生人修成游炁、真炁后都会这三卷，凡人不会；玩家亲手杀死会这一卷的生人时每卷各自按 0.05 掉，
不是玩家打死的不掉。人人都会、碰得多，所以比单种生人的专门功法（0.25）低，一只修炼过的生人至少掉一卷约一成四。
0.05 是占位概率。

卷轴显示名为「基础功法·调息卷」「基础功法·轻步卷」「基础功法·蓄力卷」。服务端确认学习成功后，
功法库打开只读阅读界面，显示书名·卷名、各式名称和 `presentation.description`、前置卷，ESC 关闭。
阅读背景来自本仓 `assets/meridian_basic_techniques/textures/gui/scroll/<卷路径>.png`，
正文在中央纸面内换行和滚动；专属图缺失时使用功法库通用背景，每个缺失资源只警告一次。

调息、蓄力在起手开始发送持续表现，收势结束停止。表现 ID 为
`meridian_basic_techniques:technique_breath`、`:technique_charge`、`:technique_dash`。
Human 宿主负责映射 Players-Animation 的同名动作；`technique_dash` 须按实际冲量相对人物朝向，
选择 `technique_dash_forward/left/right/back` 四向。动画素材时长与功法效果时长分别由各自系统管理。
轻步施放只给予轻身，实际起跳才借用 `technique_dash`，落地停止；专属跃步动画尚未制作。
本仓不实现动画或运行时 Java；必需宿主与动画模块按整套装配安装。

三式都用功法库的 `sound` 效果（`SoundCue`）配原版音效，不带音频文件。服务端在 `at_millis` 时刻、施放者位置
（`CASTER`）按 `SoundSource.PLAYERS` 播放，类人与玩家同一路径。调息、蓄力起手被打断后，起效声不再播放。
轻步的起跳声写在跃步档 `leap.takeoff_sound`：每次实际跃起时在起跳者位置响，落地仍是原版方块脚步声。
带 ± 的音调每次播放在该范围内随机。

| 式 | 时刻 | 声音（`minecraft:`） | 音量 | 音调 | 锚点 | 用途 |
|---|---|---|---:|---|---|---|
| 调息 | 0 ms | `entity.player.breath` | 0.6 | 0.8 | CASTER | 吸气 |
| 调息 | 1100 ms | `block.amethyst_block.chime` | 0.5 | 0.7 | CASTER | 起效 |
| 轻步 | 280 ms | `block.amethyst_block.chime` | 0.4 | 0.9 | CASTER | 轻身起效 |
| 轻步 | 每次跃起 | `entity.rabbit.jump` | 0.6 | 0.7 ±0.05 | CASTER | 起跳 |
| 蓄力 | 0 ms | `entity.player.breath` | 0.5 | 0.6 | CASTER | 沉气 |
| 蓄力 | 1600 ms | `entity.experience_orb.pickup` | 0.3 | 0.5 | CASTER | 起效 |

GameTest 单独装配正式 Human、Damage、功法服务及其依赖，验证代码不进入正式数据 JAR。
蓄力经 Framework 有效肌肉能力影响 Damage 的同剑实伤，不另写伤害倍率规则。
轻步绑定六块腿肌（双侧臀大肌、股直肌、腓肠肌），不设绝对力量门槛。
每次跃步每块约 133.33 W 做功 0.5 秒，总功率 800 W；普通走路保留正常消耗，
重疲劳或重伤使当前功率或耐力不足时，实际跃步退回普通跳，施放增益本身仍只收真元。
三类肌肉的基础爆发功率分别为 650、500、400 W，均高于分摊功率。

功法库从初始化目录注册 `breath`、`charge`、`light_body` 三种原版状态。
调息与蓄力的 `status_benefit.tissue` 复用组织槽与曲线数据；Basic 正式包仍然纯数据。
Human 和类人宿主执行同一 `status_benefit` 意图，
每次跃步通过功法宿主的 Framework 活动入口重新绑定腿肌并提交做功，命令给予状态也无需重复学卷或开脉。
服务端从眼睛射线求落点，按直线长度和起跳速度求飞行 tick 后计算初速度；客户端只预测，
Protobuf 请求不能提供位置、速度或身体数值。预测与服务端起点、初速度一致时不改本地位置，
落地不发传送包，偏差超过 0.25 格才纠正；落地间隔按服务端回执的可起跳时刻判断，客户端提前到达的请求由服务端挂起到该时刻。
飞行中原版客户端位置不能覆盖权威轨迹；碰撞、流体、落地与额外跌落伤害仍经过原版宿主。
客户端显示中性半透明落点描边，不生成粒子。状态图标位于
`assets/meridian_basic_techniques/textures/mob_effect/light_body.png`，18×18 RGBA，由 CPA 生成主体并像素缩小。

调息、蓄力的状态图分别位于同目录 `breath.png`、`charge.png`，与技能栏图标目录独立。
原版 HUD 和状态列表负责图标、名称和剩余时长，不新增药水瓶、酿造或独立 Buff UI。
原版 `/effect give @s meridian_basic_techniques:charge 10` 可直接施加能力，不要求学卷、境界、开脉或付费；
没有有效身体的实体只持有原版效果，不创建身体。amplifier 不放大肌肉倍率。
有限命令时长等比例缩放完整曲线，短覆盖按原版实际接受结果处理；无限时长只在接受时规范为目录有限时长。
超过 Framework 单条曲线上限的长命令效果分窗口续接，不在每 tick 重发曲线。

功法库通过 Framework `handleActivity` 原子替换状态自有修正，修正身份使用独立 `status/` 前缀。
清除前过滤实际存在的自有 ID，其他状态和旧 `cast/` 修正均保留；提交失败不发布成功图标。
卸载与停服时撤下状态曲线，重登/加载按原版剩余时间和保存的总时长恢复相位，不重新扣费或播放起手。
正常维度切换保留剩余时间，死亡不继承旧组织归属。
旧存档无需批量清理：调息历史曲线最晚于起手后 21.1 秒结束，原冷却至 22 秒；
蓄力历史曲线至 11.6 秒，原冷却至 12 秒。原有 `curve_ends` 也继续限制重施，避免迁移窗口乘叠。

## 功法谱里的立体示范

学会的卷在功法谱里，每式简介下面多一行「示范」，点开是一小段会动的画面：假人把这一式使一遍，标出按哪个键、什么时候出手、够得着多远。本包有示范的式：调息（`breath`）、蓄力（`charge`）、轻步（`light_step`）。

格挡是天生就会的，不在任何一卷里，功法谱不列它；溯息诀是一直运着的吐纳法，没有可演的一招。这两式没有示范。

- 数据在 `assets/meridian_basic_techniques/scene_demos/technique/<式名>.json`，每步的字是语言文件里的 `demo.meridian_basic_techniques.<式名>.*`，中英文各一份；格式见界面框架 wiki 的 Scene-Demos。
- 按键写 `$technique_key`，键下面的字写 `$technique_slot`：功法谱放的时候换成这一式所在槽位的键和「第 N 槽」，没装进槽时只写「这一式的槽位」。步骤文字里的 `%s` 也按同样的说法填。
- 出手时刻、距离、冷却是照 `technique_catalog.txtpb` 写的。改了目录里这些数，示范里的时刻和文字要跟着改。
- 假人的动作用 `player_animation` 驱动，播 Kizuna Players Animation 里这一式的动作。
- 本包不依赖界面框架和功法谱；没装它们时这些文件没人读，不影响别的。
