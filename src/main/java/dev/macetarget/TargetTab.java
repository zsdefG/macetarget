package dev.macetarget;

import dev.macekill.api.NightXTab;
import dev.macekill.api.SettingGroup;

import java.util.List;

/** The Target module page of the shared NightX screen. */
final class TargetTab implements NightXTab {

    private final TargetSettings settings;

    TargetTab(TargetSettings settings) {
        this.settings = settings;
    }

    @Override
    public String id() {
        return "macetarget";
    }

    @Override
    public String title() {
        return "Target";
    }

    @Override
    public List<SettingGroup> groups() {
        return settings.groups();
    }

    @Override
    public boolean addon() {
        return true;
    }
}
