# 拔刀剑新特效（刀轨迹、命中反馈、刀光、SA）

参考：B 站 BV12TCvzqEeV（1:25 对砍的刀轨迹与命中闪光，0:45–0:52 圣剑 SA 的整套编排）。代码在 `bladevfx/`（两端）与 `client/bladevfx/`（客户端）。样板阶段（2026-12-09）：框架、全部刀的风格表、三个 SA 时间轴；其余 SA 定调后铺开。

## 哪些刀

刀表 `assets/slashblade_sendims/blade_vfx/blades.json`，两端都直接从 JAR 类路径读（`BladeVfxTable`），按刀的翻译键 `item.<命名空间>.<路径>` 查。由整合包 `docs/archive/blade_vfx_table.tsv`（刀定义、默认附魔、召唤剑颜色、配方首次出现的阶段）生成，生成脚本的规则：

- 2026-12-21 起，整合包现有的 233 项 NamedBlade 定义全部配置新特效，包括一阶段、无默认附魔和仅通过战利品获得的刀。折断版锈刀和阎魔刀使用原刀翻译键，与原刀共用风格和轨迹参数。
- 由 `python tools/blade_vfx/extract_blades.py <minecraft>` 更新整合包 `docs/archive/blade_vfx_table.tsv`，再运行 `python tools/blade_vfx/gen_blades.py <blade_vfx_table.tsv> src/main/resources/assets/slashblade_sendims/blade_vfx/blades.json tools/blade_vfx/blade_shapes.tsv`。新增刀须指定风格，遇到未配置的 ID 时生成器会列出遗漏并停止写入。
- `stage` 通常取首次出现的配方阶段。非阶段配方记作 5，无配方默认 2。汇流系列沿用独立的进度档位，星怒取 1。SA 复杂度分为前期（1–2）、中期（3）和后期（4–5）。每把刀可指定主色与副色，一般缺省主色取召唤剑颜色，排除黑、白和默认蓝。原有汇流刀保留风格默认色。
- `edge` 和 `trail` 控制刀轨迹的起点和覆盖比例。用 `python tools/blade_vfx/measure_shapes.py <minecraft> <blade_vfx_table.tsv> <临时测量结果.tsv>` 量取模型，将新刀的结果合入 `tools/blade_vfx/blade_shapes.tsv`。保留原有刀的校准值，未指定轨迹参数的刀继续由客户端按模型测量。
- Tetra 拔刀剑（`SlashBladeModularItem`）和电刀（`ItemFEModularBlade`，能量刀 `ItemFEBlade` 的子类）都是 `ItemSlashBlade`。SlashBladeTetra 用名刀锻造时把原刀整个 `bladeState`（翻译键、模型、SA、颜色）写进 Tetra 刀，查表按 `bladeState` 的翻译键，所以继承了名刀定义的 Tetra 刀自动用原刀的风格、配色、繁简档和轨迹形状；没有继承名刀的 Tetra 刀（翻译键 `item.slashbladetetra.slashblade`）保持原效果。2026-12-09 核对存档：继承「天顶·裂空」的 Tetra 刀翻译键为 `item.slashblade_sendims.zenith_final`。
- SA 特效对所有刀生效（刀表外的刀用 SA 的默认风格和刀的召唤剑颜色）。

风格（`BladeVfxStyle`）：steel、moon、frost、flame、madflame、thunder、sakura、blood、void、holy、cursed、wind、water、life、shadow、tech、fox、jade、prism。每个风格有默认配色、轨迹纹理（平滑、条纹、火焰、电光、雾）和命中点缀（余烬、樱瓣、冰晶、电弧、血滴、烟、闪烁、狐火、风线、涟漪、叶片、火花）。

每把刀另有以刀 ID 为种子的细微差异（`BladeVfxVariation`）：轨迹贴图单独生成（条纹数量与位置、噪声走向），丝带留存、各层位置与透明度、刃线粗细、白芯亮度、沿轨迹的起伏、主色小幅色相偏移、刀光弧长与头部角度、命中火花数量与散布。

## 刀轨迹

- 采样：`BladeRenderState.renderOverrided` 画 `blade`／`blade_damaged` 部件时取当前变换，算出丝带的两端（刀尖为模型里离原点最远的刀身顶点）。第三人称换回世界坐标（世界绘制开始时记下镜头），第一人称留在手部空间、在同一个手部阶段画。只在招式不是 none／standby／收刀、且刀尖相对持刀者够快时记点（高于 0.32 格/tick 开始，低于 0.16 停）。
- 厚度按刀的外形（`BladeShape`）：丝带只盖刀刃，从刀尖往回到 `start = edge + (1 − trail) × (1 − edge)`（占刀身轴向全长，从刀柄一端算）。`edge` 是刃起点（护手末端：刀柄一半里沿厚度方向最宽的截面，明显厚过刀尖段才算，没有就取 0.25），`trail` 是丝带盖住刃长的比例，按刃宽／刃长：`0.78 + 4 × (比值 − 0.038)`，限制在 0.65–1.0，普通太刀 0.78、细长的圣剑 0.73、大剑与宽刃到 1.0。刀表里每把刀的 `edge`／`trail` 由 `tools/blade_vfx/measure_shapes.py` 量出，护手被装饰或弯刀误判的 25 个模型人工校过（脚本里的 `FIX`），结果存在 `tools/blade_vfx/blade_shapes.tsv`；表里没有的刀（汇流系列等新加的刀）和断刀，客户端第一次画时按同一算法现量，每个模型只量一次（几毫秒）。
- 刀在鞘里不记：拔刀剑先画刀身（hardpointA）再画刀鞘（hardpointB），刀身的采样先挂起；画刀鞘时把刀身自己的轴套上刀鞘的变换，得到「收在鞘里时刀身该在的位置」，刀身与它夹角小于约 20° 且刀尖离这条线段不到刀长的 8%，就是在鞘里（收刀、拔刀、带鞘挥打），丢掉采样并断开轨迹。没有鞘的模型同样适用（用的是刀身自己的轴）。
- 连续：挥动中途变慢、招式状态短暂切换时不断开，停下的位置记为一个点，3 tick 内再挥动就接着这条轨迹画；超过 3 tick、刀进过鞘、断帧（2 tick 没画到刀）或换刀才另起一段，新的一段从上一帧刀的位置起头。相邻采样至少隔 0.25 tick（最新的点在凑够间隔前跟着刀走），一段的起点和停顿处的点不挪。
- 绘制：Catmull-Rom 补点，横截面用顶点色分层（内侧副色透明 → 主色 → 亮主色 → 外缘细刃线），主体走 `entityTranslucentEmissive`，白芯走 `eyes`（加色），AFTER_PARTICLES 画，开光影时由 Oculus 接管，阴影阶段跳过。
- 简化拔刀剑渲染（`SimplifiedBladeRendering`）开着时没有刀身可采样，不出轨迹。

## 命中反馈

服务端 `SlashBladeEvent.HitEvent`（新特效刀）按持刀者每 tick 合成一个包（消息 8），标记暴击（同 tick 的 `DoSlashEvent`）、连段收尾（A4、EX、A5、B7、C、空中末段、上挑、下劈落地等）和 SA（施放后 30 tick）。客户端：加色闪光、十字星芒（暴击与收尾换成放射光芒）、沿打击方向的火花、上飘余烬、风格点缀，暴击／收尾／SA 加冲击环；多目标时按目标数缩减。本地玩家的暴击、收尾、SA 命中有轻微震屏。

去掉的原粒子（只对新特效刀）：`AttackHelper` 的暴击粒子与伤害爱心、普通斩击飞行时的暴击粒子、虚无刀界碎裂时的附魔闪光。

## 刀光

`SlashEffectRenderer.render` 开头接管新特效刀的斩击：沿用原来的朝向、横滚、135° 扫动与淡出，弧换成和轨迹同材质的新月（外缘白芯、头亮尾暗、先展开再从尾部收）。颜色 alpha 字节为标记（役满 0x59、黄金穿刺 0x47）的仍交给原渲染。

## SA

服务端 `PerformSlashArtEvent`（失败的不算）发 SA 包（消息 9），客户端按 SA 的 ID 找时间轴（`SaScripts`），没有的保持原样。组件在 `SaFx`：闪光、星芒、地面冲击环、光柱、散景、地面速度线、尘土、余烬、火花、蓄力能量刃（沿刀身长出的锯齿光刃）；屏幕层 `BladeVfxScreen`（着色器 `blade_vfx_screen`：去色冲击帧、反相、径向模糊、闪光，只对施放者本人）。

投射物：拔刀剑本体的幻影刃（`EntityDrive`）画成新月刃加三层残影、沿途火花，次元斩（`EntityJudgementCut`）画成暗色空间球、光环与闪烁斩线，出现时一闪、消失时爆开。只换这两个类本身，子类（役满、首领的刃）保持原样。

样板时间轴：

| SA | 前期 | 中期加 | 后期加 |
| --- | --- | --- | --- |
| 幻影刃-纵 | 起手一闪；放出时正面爆闪、火花、地面刀痕 | 脚下冲击环、余烬 | 径向模糊与轻闪 |
| 次元斩 | 出刀一闪、脚下暗色涟漪 | 放射光芒 | 散景 |
| 虚无刀界 | 起手一闪；挥斩爆闪；碎裂闪光、冲击环、火花 | 光盘、散景、蓄力光刃、速度线；碎裂光柱与余烬 | 长光刃、符环与阵阵冲击环、挥斩前径向模糊、挥斩去色冲击帧与震屏；碎裂反相冲击帧、白闪、通天光柱与六道细光柱、两道地面冲击波、尘土 |

SenDims 自己已有定制画面的 SA（真·次元斩、圣剑、宿傩、黄金穿刺、混沌系列、大黑天、无王三式、役满）不加时间轴，只统一普攻的轨迹、命中与刀光。

## 配置

`config/slashblade_sendims.toml` 的 `[bladeVfx]`：`enabled`（服务端也看它决定去不去原粒子、发不发包）、`trails`、`hits`、`slashes`、`slashArts`、`screenEffects`、`intensity`、`cameraShake`、`particleBudget`、`maxDistance`。闪光强度另受 `zenithVisuals.flashIntensity` 约束。

## 网络

协议号 11（加了消息 8、9），客户端与服务端都要换 JAR。
