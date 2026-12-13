package dev.macetarget;

import dev.macekill.api.Setting;
import dev.macekill.api.SettingGroup;

import java.util.List;

/** Settings of the standalone Target add-on; the NightX tab is the module page. */
final class TargetSettings {

    enum Priority { LOWEST_HEALTH, CLOSEST, CROSSHAIR }

    private final SettingGroup general = new SettingGroup("target-general", "常规");
    private final SettingGroup filter = new SettingGroup("target-filter", "过滤");
    private final SettingGroup display = new SettingGroup("target-display", "显示");
    private final List<SettingGroup> groups = List.of(general, filter, display);

    boolean enabled = true;
    double range = 12.0;
    double fov = 180.0;
    boolean requireSight = false;
    double wallsRange = 3.8;
    Priority priority = Priority.LOWEST_HEALTH;
    boolean sticky = true;
    int switchDelay = 10;

    /** Meteor-style per-entity-type selection, owned outside the NightX setting store. */
    private final EntitySelection entities;
    private final Runnable openEntityPicker;
    boolean ignoreTamed = true;
    boolean ignoreNamed = false;
    boolean ignoreInvisible = false;
    boolean ignoreTeam = true;

    double hudScale = 1.0;
    int hudOffsetY = 0;
    boolean showBox = true;
    boolean showHealth = true;
    boolean showName = true;

    TargetSettings(EntitySelection entities, Runnable openEntityPicker) {
        this.entities = entities;
        this.openEntityPicker = openEntityPicker;
        general.add(Setting.bool("enabled", "启用 Target 模块", () -> enabled, v -> enabled = v))
                .add(Setting.decimal("range", "索敌距离", 1.0, 64.0, 0.5, () -> range, v -> range = v))
                .add(Setting.decimal("fov", "视野角度", 30.0, 360.0, 5.0, () -> fov, v -> fov = v))
                .add(Setting.choice("priority", "优先级", Priority.values(), () -> priority, v -> priority = v))
                .add(Setting.bool("sticky", "粘性锁定", () -> sticky, v -> sticky = v))
                .add(Setting.integer("switch-delay", "切换延迟", 0, 200, () -> switchDelay, v -> switchDelay = v))
                .add(Setting.bool("require-sight", "需要视线", () -> requireSight, v -> requireSight = v))
                .add(Setting.decimal("walls-range", "隔墙距离", 1.0, 6.0, 0.1, () -> wallsRange, v -> wallsRange = v));

        filter.add(Setting.action("entities", "选择实体", () -> entities.count() + " 种", openEntityPicker))
                .add(Setting.bool("ignore-tamed", "忽略已驯服", () -> ignoreTamed, v -> ignoreTamed = v))
                .add(Setting.bool("ignore-named", "忽略命名生物", () -> ignoreNamed, v -> ignoreNamed = v))
                .add(Setting.bool("ignore-invisible", "忽略隐身", () -> ignoreInvisible, v -> ignoreInvisible = v))
                .add(Setting.bool("ignore-team", "忽略同队/自己", () -> ignoreTeam, v -> ignoreTeam = v));

        display.add(Setting.decimal("hud-scale", "HUD 缩放", 0.5, 2.0, 0.1, () -> hudScale, v -> hudScale = v))
                .add(Setting.integer("hud-offset-y", "HUD Y 偏移", -100, 300, () -> hudOffsetY, v -> hudOffsetY = v))
                .add(Setting.bool("show-box", "目标框", () -> showBox, v -> showBox = v))
                .add(Setting.bool("show-health", "血条", () -> showHealth, v -> showHealth = v))
                .add(Setting.bool("show-name", "名字", () -> showName, v -> showName = v));
    }

    List<SettingGroup> groups() {
        return groups;
    }
}
