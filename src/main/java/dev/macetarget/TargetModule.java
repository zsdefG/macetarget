package dev.macetarget;

import dev.macekill.api.TargetProvider;
import dev.macekill.api.Targeting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/** Target selection published to the host through {@link TargetProvider}. */
final class TargetModule implements TargetProvider {

    private final TargetSettings settings;
    private final EntitySelection entities;
    private final Targeting meleePicker = new Targeting();
    private final Targeting tpPicker = new Targeting();

    TargetModule(TargetSettings settings, EntitySelection entities) {
        this.settings = settings;
        this.entities = entities;
    }

    TargetSettings settings() {
        return settings;
    }

    @Override
    public LivingEntity current() {
        return meleePicker.current();
    }

    @Override
    public LivingEntity acquire(Player player, Vec3 eye, double reach, List<LivingEntity> candidates) {
        return meleePicker.acquire(player, eye, reach, settings.wallsRange, options(),
                settings.sticky, settings.switchDelay, candidates);
    }

    @Override
    public double range() {
        return settings.range;
    }

    @Override
    public LivingEntity acquireTp(Player player, Vec3 eye, double reach, List<LivingEntity> candidates) {
        return tpPicker.acquire(player, eye, reach, settings.wallsRange, options(),
                settings.sticky, settings.switchDelay, candidates);
    }

    @Override
    public LivingEntity acquireRemote(Player player, Vec3 eye, double reach, List<LivingEntity> candidates) {
        return meleePicker.acquire(player, eye, reach, settings.wallsRange, options().fromRemoteEye(),
                settings.sticky, settings.switchDelay, candidates);
    }

    Targeting.Options options() {
        return new Targeting.Options(Set.of(), false, settings.ignoreTamed, settings.ignoreNamed,
                settings.ignoreInvisible, settings.fov, settings.requireSight, switch (settings.priority) {
            case CLOSEST -> Targeting.SortPriority.CLOSEST;
            case CROSSHAIR -> Targeting.SortPriority.CROSSHAIR;
            default -> Targeting.SortPriority.LOWEST_HEALTH;
        }, false);
    }

    @Override
    public void scan(Player player, ClientLevel level, Vec3 eye, double widest, List<LivingEntity> out) {
        Targeting.scan(player, level, eye, Math.max(widest, settings.range), options(), out);
        out.removeIf(entity -> !allowed(entity));
    }

    /**
     * Category gate. "任意实体" bypasses every category check (players still honour the team
     * filter), which is what lets the module lock onto armor stands, villagers, golems and any
     * other living entity the way Meteor's entity list does.
     */
    /**
     * The only category gate: the picker's per-type selection. Players additionally honour the
     * team filter; every other filter (named / tamed / invisible / sight) lives in Targeting.
     */
    private boolean allowed(Entity entity) {
        if (!entities.contains(entity.getType())) {
            return false;
        }
        return !(entity instanceof Player player) || (!settings.ignoreTeam || !sameTeam(player));
    }

    private static boolean sameTeam(Player other) {
        var self = net.minecraft.client.Minecraft.getInstance().player;
        return self != null && self.isAlliedTo(other);
    }
}
