package dev.macetarget;

import dev.macekill.api.MaceApi;
import net.fabricmc.api.ClientModInitializer;

/** Registers the Target module as a MaceKill add-on: tab, provider and HUD. */
public final class MaceTargetClient implements ClientModInitializer {

    private static TargetModule module;

    @Override
    public void onInitializeClient() {
        EntitySelection entities = EntitySelection.load();
        TargetSettings settings = new TargetSettings(entities, () -> {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            minecraft.setScreen(new EntityPickerScreen(entities, minecraft.screen));
        });
        settings.onEditHud(() -> {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            minecraft.setScreen(new TargetHudEditorScreen(settings));
        });
        module = new TargetModule(settings, entities);
        TargetTab tab = new TargetTab(settings);
        MaceApi.registerTab(tab);
        MaceApi.registerConfigModule(new TargetConfigModule(tab, entities));
        TargetCommands.register();
        MaceApi.registerTargetProvider(module);
        TargetHud hud = new TargetHud(module);
        MaceApi.hud().register2D(hud::render2D);
        String version = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getModContainer("macetarget")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("dev");
        MaceApi.registerAddon("Target", version);
        System.out.println("[MaceTarget] Target module registered as MaceKill add-on " + version);
    }

    /** The module instance other add-ons may query. */
    public static TargetModule module() {
        return module;
    }
}
