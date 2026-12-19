package dev.macetarget;

import dev.macekill.api.NightXDescriptions;
import dev.macekill.api.Setting;
import dev.macekill.api.SettingGroup;

import java.util.List;
import java.util.Map;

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
    int hudOffsetX = 0;
    int hudOffsetY = 0;
    private Runnable hudEditorOpener;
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
                .add(Setting.integer("hud-offset-x", "HUD X 偏移", -400, 400, () -> hudOffsetX, v -> hudOffsetX = v))
                .add(Setting.integer("hud-offset-y", "HUD Y 偏移", -100, 400, () -> hudOffsetY, v -> hudOffsetY = v))
                .add(Setting.action("edit-hud", "拖动编辑 HUD 位置", () -> "打开 ›",
                        () -> {
                            if (hudEditorOpener != null) {
                                hudEditorOpener.run();
                            }
                        }))
                .add(Setting.bool("show-box", "目标框", () -> showBox, v -> showBox = v))
                .add(Setting.bool("show-health", "血条", () -> showHealth, v -> showHealth = v))
                .add(Setting.bool("show-name", "名字", () -> showName, v -> showName = v));

        NightXDescriptions.apply(groups, Map.ofEntries(
                Map.entry("enabled", "启用本 Target 插件；关闭后 MaceAura 回退到内置索敌"),
                Map.entry("range", "索敌最大距离（眼睛到碰撞箱）"),
                Map.entry("fov", "目标必须位于准星周围的角度内"),
                Map.entry("priority", "多个候选时按最低血量 / 最近 / 最靠准星排序"),
                Map.entry("sticky", "锁定后尽量不切换目标，直到死亡或超出距离"),
                Map.entry("switch-delay", "切换目标前至少等待的 tick 数"),
                Map.entry("require-sight", "只锁定视线可见的目标"),
                Map.entry("walls-range", "隔墙仍可锁定的距离上限"),
                Map.entry("entities", "按实体类型逐项勾选允许被锁定的目标（默认全选）"),
                Map.entry("ignore-tamed", "不锁定已被驯服的宠物"),
                Map.entry("ignore-named", "不锁定带命名牌/已命名实体"),
                Map.entry("ignore-invisible", "不锁定隐身目标"),
                Map.entry("ignore-team", "不锁定自己与同队玩家"),
                Map.entry("hud-scale", "TargetHUD 缩放比例"),
                Map.entry("hud-offset-x", "TargetHUD 水平偏移（0 为屏幕居中；与 Jade/玉 重叠时向右调大）"),
                Map.entry("hud-offset-y", "TargetHUD 垂直偏移（与 Jade/玉 重叠时向下调大）"),
                Map.entry("edit-hud", "打开拖动界面，直接拖动 TargetHUD 调整位置"),
                Map.entry("show-box", "在目标周围绘制 2D 目标框"),
                Map.entry("show-health", "在 TargetHUD 中绘制血条"),
                Map.entry("show-name", "在 TargetHUD 中显示目标名字")));
    }

    void onEditHud(Runnable opener) {
        this.hudEditorOpener = opener;
    }

    List<SettingGroup> groups() {
        return groups;
    }
}
