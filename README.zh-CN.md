# MaceTarget（MaceKill 插件）

**MaceKill 插件，不是独立模组**。统一接管所有消费者的索敌：过滤、优先级、粘性锁定、切换延迟，外加 TargetHUD 面板与 2D 目标框。

通过 `MaceApi.registerTargetProvider(...)` 注册自己，因此 [MaceAura](https://github.com/zsdefG/maceaura) 的近战、传送打击和蓄力锁定都使用同一个目标。

## 环境要求

- [MaceKill](https://github.com/zsdefG/macekill) **>= 2.0.13**
- Minecraft 1.21.1、Fabric Loader、Fabric API、Java 21

## 设置

| 分组 | 选项 |
|---|---|
| 常规 | 启用、索敌距离、视野角度、优先级（最低血量/最近/准星）、粘性锁定、切换延迟、需要视线、隔墙距离 |
| 过滤 | 玩家、敌对生物、被动生物、忽略已驯服、忽略命名、忽略隐身、忽略同队 |
| 显示 | HUD 缩放、HUD Y 偏移、目标框、血条、名字 |

目标死亡或距离超过 64 格时 HUD 自动隐藏。

## 旧版本

见 [zsdefG/macekill-legacy](https://github.com/zsdefG/macekill-legacy)。

## 许可证

MIT。
