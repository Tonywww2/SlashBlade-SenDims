# 闪避成功事件

`com.tonywww.slashblade_sendims.events.SprintDodgeSuccessEvent`，发布在 `MinecraftForge.EVENT_BUS`，在逻辑服务端主线程发出，不可取消。

## 什么时候发布

特殊行动期间被攻击、拔刀剑判定闪避（`Untouchable.doUntouchable` 返回 `true`）后，SenDims 给这次特殊行动里的第一次闪避发放奖励：返还行动力（乘 `slashblade_sendims:ap_gain_percentage`）、按 `slashblade_sendims:sprint_cd_return` 缩短特殊行动冷却、播放成功提示。奖励结算完之后发布本事件（见 `mixin/slashblade/UntouchableMixin`）。

以下条件同时满足才发布，与奖励的条件相同：

- 闪避的是服务端玩家，攻击来源不为空且不是玩家自己；
- 玩家装备了马娘魂；
- 本次特殊行动还没结算过闪避成功（玩家持久数据 `sbsd.sprint.cd_success` 为 `false`）。

每次特殊行动最多发布一次。同一次特殊行动里的后续闪避、冷却归零、瞬移收尾直接结束本次结算，都不发布。

## 字段

| getter | 类型 | 内容 |
| --- | --- | --- |
| `getPlayer()` | `ServerPlayer` | 闪避成功的玩家 |
| `getAttacker()` | `Entity` | 被闪避的攻击来源 |
| `getApGained()` | `int` | 这次实际加到马娘魂上的行动力；行动力已满时为 0 |
| `getSprintCooldownAfter()` | `int` | 缩短之后的特殊行动冷却（刻） |

## 订阅

Java：

```java
@SubscribeEvent
public static void onSprintDodgeSuccess(SprintDodgeSuccessEvent event) {
    ServerPlayer player = event.getPlayer();
    Entity attacker = event.getAttacker();
}
```

KubeJS 启动脚本：

```js
ForgeEvents.onEvent('com.tonywww.slashblade_sendims.events.SprintDodgeSuccessEvent', event => {
  let player = event.getPlayer()
  let attacker = event.getAttacker()
})
```

奖励已经发放，监听器不需要也不应该再改行动力或特殊行动冷却。可选依赖 SenDims 的 Java 项目应把对事件类的直接引用放在延迟加载的 compat 类里，避免未安装 SenDims 时加载失败。
