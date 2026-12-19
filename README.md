# MaceTarget

> 中文文档 / Chinese: [README.zh-CN.md](README.zh-CN.md)

**MaceKill add-on** (not a standalone mod). Owns target selection for every consumer: filters, priority, sticky lock, switch delay, plus a TargetHUD panel and a 2D target box.

It registers itself through `MaceApi.registerTargetProvider(...)`, so [MaceAura](https://github.com/zsdefG/maceaura)'s melee and charge lock all use the same target.

## Requirements

- [MaceKill](https://github.com/zsdefG/macekill) **>= 2.0.29**
- Minecraft 1.21.1, Fabric Loader, Fabric API, Java 21

## Settings

| Group | Rows |
|---|---|
| 常规 | enable, range, FOV, priority (lowest health / closest / crosshair), sticky lock, switch delay, require sight, walls range |
| 过滤 | players, hostiles, passives, ignore tamed, ignore named, ignore invisible, ignore same team |
| 显示 | HUD scale, HUD Y offset, target box, health bar, name |

The HUD hides itself when the target dies or moves more than 64 blocks away.

## Config profiles

- `/macetarget config save <file>` / `/macetarget config load <file>` save/load only the Target module (settings + entity selection) in `config/Mace_config/`, with chat feedback, auto-backup/rollback; `/macetarget config list` prints summaries and file names tab-complete.

The MaceGUI config manager screen can also save/load it.

## Legacy builds

Older versions (including the pre-add-on 1.9.x / 1.14.x builds) are archived in [zsdefG/macekill-legacy](https://github.com/zsdefG/macekill-legacy).

## License

MIT.
