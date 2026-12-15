# Leader API

Leader API 位于主 Mod JAR 的 `com.tonywww.slashblade_sendims.api.leader` 包中。当前不单独发布 API JAR。

需要让 AI Agent 实施接入时，请提供 [Leader API：AI Agent 集成指南](leader_api_ai_agent_guide.md)。

所有注册、窗口控制和招架写操作必须在逻辑服务端主线程调用。客户端仅可查询同步快照。

## 状态语义

Leader 的阶段互斥：

| 阶段 | 含义 |
| --- | --- |
| `NORMAL` | 当前没有招架窗口，也没有处于破防状态。 |
| `PARRYABLE` | 招架窗口开启，实体当前可以被招架。 |
| `PARRIED` | 招架已经成功，实体处于破防/易伤阶段。 |

请使用 `isParryable` 表达“当前能否被招架”，使用 `isParried` 表达“当前是否已经被招架”。API 没有把 `isParrying` 作为别名，因为系统并不记录实体自身执行招架动作的状态。

## 注册

注册单个已经生成的实体必须在逻辑服务端执行。默认使用 `EXTERNAL`：

```java
LeaderApi.registerLeader(mob);
```

也可以显式选择配置档：

```java
LeaderApi.registerLeader(mob, LeaderProfile.MANAGED);
```

- `MANAGED`：SenDims 负责生命初始化、队伍、随机特殊攻击、招架窗口和恢复流程。
- `EXTERNAL`：其他项目控制招架窗口；SenDims 仍负责招架成功、破防计时、伤害倍率、事件与同步。

在 common setup 的 `enqueueWork` 中注册实体类型后，该规则会应用于以后加入世界的实例：

```java
event.enqueueWork(() -> LeaderApi.registerLeaderType(
        ModEntities.EXAMPLE_BOSS.get(),
        LeaderProfile.EXTERNAL
));
```

单实体显式配置优先于类型默认配置。重复相同注册会成功；尝试用不同配置覆盖已有显式配置会返回 `false`。当前版本不提供注销 API，因为 `MANAGED` 可能已经添加永久属性修饰符和 scoreboard team。

## 控制与查询

`EXTERNAL` Leader 可以使用定时或无限期窗口：

```java
LeaderApi.openParryWindow(boss, 20);
LeaderApi.openParryWindow(boss);
LeaderApi.closeParryWindow(boss);
```

这些写操作只在逻辑服务端有效，对 `MANAGED` Leader 返回 `false`。定时窗口的持续时间必须大于零。

服务端返回权威状态；客户端返回服务器同步的只读快照：

```java
boolean canBeParried = LeaderApi.isParryable(entity);
boolean isVulnerable = LeaderApi.isParried(entity);

LeaderApi.getSnapshot(entity).ifPresent(snapshot -> {
    LeaderPhase phase = snapshot.phase();
    OptionalInt remaining = snapshot.remainingTicks();
});
```

玩家开始追踪实体以及状态真正变化时会发送快照。客户端倒计时在本地递减，不会每 tick 收包。实体尚未生成时到达的快照会按 UUID 暂存，并在实体加入客户端世界时应用。

## 客户端前摇指示器

`EXTERNAL` Leader 的消费项目可以只提供当前招式的归一化前摇进度，由 SenDimS 统一绘制头顶「危」和碰撞箱中心闪点：

```java
import com.tonywww.slashblade_sendims.api.leader.client.ClientLeaderIndicatorApi;

import java.util.OptionalDouble;

ClientLeaderIndicatorApi.registerExternalWarningProvider(entity -> {
    if (!(entity instanceof ExampleBoss boss) || !boss.isWarningVisible()) {
        return OptionalDouble.empty();
    }
    return OptionalDouble.of(boss.getWarningProgress());
});
```

注册必须从客户端初始化路径执行，并且每个提供器在进程生命周期内只注册一次。当前 API 不提供注销或重复注册去重；不要从客户端 tick、世界加载或资源重载事件重复调用注册方法。

提供器返回 `OptionalDouble.empty()` 表示当前不展示；可见进度约定为 `0.0` 到 `1.0`，核心会钳制有限的越界值并忽略 `NaN` 与无穷值。多个提供器按注册顺序查询，第一个返回有效进度的提供器生效。提供器及返回值不得为 `null`，提供器也不得抛出异常。

核心会为已同步为 EXTERNAL/PARRYABLE 的实体查询提供器并统一绘制。MANAGED Leader 使用核心自身的倒计时。

提供器会在客户端 tick 和实体渲染期间被频繁查询，必须保持轻量、无副作用；只读取已经同步到实体的 telegraph/动画状态，不要播放音效、生成粒子、修改实体、发送网络包或输出逐帧日志。没有可见 telegraph 但仍希望展示固定警告时，可以返回 `OptionalDouble.of(1.0)`。

拔刀剑连段起手沿用 SBSDValues.PARRY_COMBOS。服务端处理行动力消耗和连段替换后，仅通知出手玩家。突进时透明的弧形折射从屏幕两侧掠向内侧，上挑时由下向上扬起。挥空也有起手特效，普通斩击和被取消的连段不触发。确认招架结果后立即结束起手特效。

闪避和瞬移实际生效时在画面边缘产生定向折射。原生超 SA 在切换连段后产生向内收束再向外扩散的透明脉冲，扩展模组通过 PerformSlashArtEvent 的 Super 类型触发。两条路径在短时间内去重。若收到招架结果，立即停止起手光效。

可见的前摇有起手和临近释放两次音效。红色内收标记表示可招架，蓝色外向标记表示不可招架。成功破防时，目标处会出现交叉金光、扩散环和破碎的「危」字，金色断菱持续到破防结束。

服务端在 `tryParry` 返回 `SUCCESS` 或 `ABSORBED` 时单独通知出手玩家。成功时「危」字的碎片和带光尾的金色碎屑冲向屏幕四边，伴随金属撞击、碎裂声和短促的局部震动。被吸收时只出现银蓝色的内收闪光。个人反馈不添加文字。旁观、重新追踪、`enterParriedState` 和未获接受的尝试都不会触发个人反馈。碎片在 HUD 前与场景合成，折射当前景物，环形冲击波从破碎瞬间的位置向外加速扩散，越过最远的屏幕角。波前与碎片尾迹沿运动方向产生局部模糊。冲击波和动作反馈使用场景原色，不叠加色调或色散，共享同一份半分辨率场景采样。折射、模糊和震动受游戏的屏幕效果强度设置控制。

## 标准前摇特效与调用位置

表中的剩余 tick 指距离 MANAGED Leader 特殊攻击的时间。计时常量见 SBSDValues。

| 阶段 | 剩余 tick | 行为与指示器 |
| --- | --- | --- |
| 蓝刀预警 | 60～41 | 服务端同步普通攻击的释放时刻。头顶「危」与碰撞箱中心闪点由白色渐变为蓝色，释放前闪亮。起手和释放前各响一次提示音。 |
| 普通攻击 | 40 | 两段交叉斩击，间隔 5 tick。 |
| 间隙 | 39～21 | 无预警。 |
| 红刀预警 | 20～-1 | 招架窗口开启。头顶「危」与碰撞箱中心闪点由白色渐变为暗红，释放前闪亮。起手和释放前各响一次偏低的金属提示音。 |
| 特殊攻击 | 0 之后 | 从 SBSDValues.ALL_LEADER_SA 随机一招，并让 6 格内玩家重伤。 |
| 破防 | PARRIED | 碰撞箱中心出现短促的金白闪光，同时播放金属撞击声，随后保留金色裂菱直到破防结束。 |

指示器的世界坐标会投影到屏幕，在世界与 HUD 特效合成完毕后绘制。实体渲染器无须单独绘制指示器。客户端只显示 96 格以内且正在追踪的 Leader。

### EXTERNAL Leader

- 接入方调用 LeaderApi.openParryWindow 开启招架窗口。红刀预警使用 ClientLeaderIndicatorApi 提供的 0～1 进度。支持传入渲染帧插值的提供器，原来按游戏 tick 返回进度的提供器也可使用。
- 破防提示由客户端根据同步的 PARRIED 状态绘制。
- 暮刃守卫的蓝刀直接使用同步的招式起始时间与前摇时长，红刀仍在原招架窗口显示。

### 招架判定与反馈

- 玩家用 `SBSDValues.PARRY_COMBOS` 中的招式（迅冲斩 `RAPID_SLASH`、上斩 `UPPERSLASH`）命中 `PARRYABLE` 的 Leader 时，由 `LeaderEventListener.HtiEventListener` → `LeaderCombatHandler.handleSlashBladeParry` 提交招架。当前要求玩家装备赛马娘魂，否则直接返回。
- 招架被接受后：玩家打出一次反击斩（`AttackManager.doSlash`，颜色 `0x6CF243`），回复 `slashblade_sendims:parry_heal_amount` + 20% 最大生命，并获得行动力。
- 破防期间受到的伤害乘以 `SBSDValues.PARRIED_DAMAGE_SCALE`（5），见 `LeaderCombatHandler.scaleIncomingDamage`。默认破防 180 tick、眩晕 80 tick，可在 `LeaderParryAttemptEvent` 中改写。
- MANAGED Leader 初始化（`SBSDLeader.initializeLeader`）：最大生命加 `sbsd.leader.health` 修饰（`MULTIPLY_TOTAL`，`LEADER_HP_SCALE = 5.0`，泰拉生物用其平方根取整），回满血，并加入 `sbsd_leaders` 队伍（队内不互伤）。

### 参考实现

暮刃守卫的蓝刀读取实体同步的招式计时。红刀在出招前 PARRY_TICK 打开招架窗口，通过 ClientLeaderIndicatorApi 提供进度。

## 触发招架

其他战斗系统可以绕过 SlashBlade combo 判定，提交一次标准招架：

```java
ParryResult result = LeaderApi.tryParry(
        target,
        attacker,
        ResourceLocation.fromNamespaceAndPath("examplemod", "shield_parry")
);
```

只有逻辑服务端、存活且未移除的已注册 Leader、当前为 `PARRYABLE` 时才会接受招架。返回值包括：

- `SUCCESS`：招架成功，目标进入 `PARRIED`。
- `ABSORBED`：招架已被目标的外部机制吸收，目标回到 `NORMAL`。
- `NOT_LEADER`：目标没有注册为 Leader。
- `NOT_PARRYABLE`：窗口未开启、目标已经破防、目标无效，或同一目标正在提交另一次招架。
- `WRONG_SIDE`：在逻辑客户端调用。

`ParryResult.isAccepted()` 对 `SUCCESS` 和 `ABSORBED` 都返回 `true`。消费方使用 `switch` 时必须显式处理新增的 `ABSORBED`。

`SUCCESS` 后 API 会：

1. 将目标切换为 `PARRIED` 并关闭窗口。
2. 应用标准 stun。
3. 同步客户端。
4. 发布状态变化事件和招架成功事件。

### 吸收招架与覆盖时长

`LeaderParryAttemptEvent` 在校验通过、状态提交前发布。它不可取消，但监听器可以：

```java
@SubscribeEvent
public static void onParryAttempt(LeaderParryAttemptEvent event) {
    if (shouldAbsorb(event.getTarget())) {
        event.setDecision(LeaderParryDecision.ABSORB);
        return;
    }
    event.setParriedTicks(100);
    event.setStunTicks(100);
}
```

`parriedTicks` 和 `stunTicks` 必须大于零。最后一个写入值生效；监听器不得在该事件中对同一目标再次调用 `tryParry`、窗口控制或强制破防。

吸收会关闭当前窗口、清除当前动作计时并返回 `NORMAL`，但不会应用 stun、`PARRIED` 或易伤。SlashBlade 自身把 `SUCCESS` 和 `ABSORBED` 都视为有效招架，因此两者都会执行一次标准反击和治疗奖励。

### 无窗口强制破防

盾牌格挡、护盾层归零等外部机制可以直接提交标准破防：

```java
ParryResult result = LeaderApi.enterParriedState(
        target,
        attacker,
        ResourceLocation.fromNamespaceAndPath("examplemod", "barrier_break"),
        100,
        100
);
```

该调用不要求招架窗口，也不会发布 `LeaderParryAttemptEvent`。目标必须是逻辑服务端上存活、未移除、已注册且尚未 `PARRIED` 的 Leader。成功后仍发布标准状态变化与 `LeaderParriedEvent`，但 SenDims 不会因为这个 API 调用自动发放 SlashBlade 玩家奖励。

## Forge 事件

事件发布在 `MinecraftForge.EVENT_BUS`：

- `LeaderParryAttemptEvent`：可修改但不可取消的预提交事件；包含旧快照、决议和破防/stun 时长。
- `LeaderStateChangedEvent`：服务端阶段或窗口期限真正变化后发布，包含旧/新快照和 `LeaderStateChangeCause`。
- `LeaderParriedEvent`：服务端招架成功后发布，包含目标、可空的触发者、来源 ID 和最终快照。
- `LeaderParryAbsorbedEvent`：服务端吸收招架后发布，最终快照阶段为 `NORMAL`。
- `ClientLeaderStateChangedEvent`：客户端应用同步快照后发布；旧快照可能为空。

```java
@SubscribeEvent
public static void onLeaderParried(LeaderParriedEvent event) {
    LivingEntity target = event.getTarget();
    ResourceLocation source = event.getSourceId();
}
```

正常招架顺序为：`LeaderParryAttemptEvent`、提交状态、应用目标反应、发送同步、`LeaderStateChangedEvent(PARRIED)`、`LeaderParriedEvent`。吸收顺序为：`LeaderParryAttemptEvent`、提交 `NORMAL`、发送同步、`LeaderStateChangedEvent(PARRY_ABSORBED)`、`LeaderParryAbsorbedEvent`。SlashBlade 自身的玩家治疗和反击奖励在结果事件之后执行。

## 兼容性

新破防使用绝对游戏时间保存截止点，`remainingTicks()`、服务端恢复和客户端倒计时使用同一时钟。旧存档中没有截止点的 `PARRIED` 状态继续使用原 action tick 兼容路径。

新枚举值均追加在末尾，旧 ordinal 不变。尽管如此，旧源码中的穷尽 `switch` 在升级后必须增加 `ABSORBED` 或 `default` 分支。旧代码可以继续读取原 NBT 字段，但新集成应只依赖 `LeaderApi` 和 `api.leader.event`，不要直接写实体 NBT，也不要调用 `SBSDLeader` 的原始 `CompoundTag` setter。

使用客户端前摇指示器时，消费项目的编译期和运行时 SenDimS JAR 都必须包含 `ClientLeaderIndicatorApi`。可选依赖项目应把所有直接 API 引用隔离在延迟加载的 compat 包内，避免未安装 SenDimS 时加载这些类。