package dev.macetarget;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.macekill.api.ConfigEngine;
import dev.macekill.api.MaceApi;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * {@code /macetarget config save|load <file>} - saves or loads only the Target module's settings
 * (plus its entity-type selection) in {@code config/Mace_config}.
 */
final class TargetCommands {

    private static final SuggestionProvider<FabricClientCommandSource> CONFIG_FILE_SUGGESTIONS =
            TargetCommands::suggestConfigFiles;

    private TargetCommands() {
    }

    static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(build()));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> build() {
        return ClientCommandManager.literal("macetarget")
                .executes(context -> {
                    chat(context.getSource(), "用法：/macetarget config save <文件名> | /macetarget config load <文件名>"
                            + "（文件位于 config/" + dev.macekill.api.ConfigManager.FOLDER_NAME
                            + "，只保存/加载 Target 模块）", ChatFormatting.GRAY);
                    return 1;
                })
                .then(ClientCommandManager.literal("config")
                        .executes(context -> {
                            chat(context.getSource(), "用法：/macetarget config save <文件名> | load <文件名> | list"
                                    + "（文件位于 config/" + dev.macekill.api.ConfigManager.FOLDER_NAME
                                    + "；load 前自动备份当前设置）", ChatFormatting.GRAY);
                            return 1;
                        })
                        .then(ClientCommandManager.literal("list")
                                .executes(context -> list(context.getSource())))
                        .then(ClientCommandManager.literal("save")
                                .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                        .suggests(CONFIG_FILE_SUGGESTIONS)
                                        .executes(context -> save(context.getSource(),
                                                StringArgumentType.getString(context, "name")))))
                        .then(ClientCommandManager.literal("load")
                                .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                        .suggests(CONFIG_FILE_SUGGESTIONS)
                                        .executes(context -> load(context.getSource(),
                                                StringArgumentType.getString(context, "name"))))));
    }

    private static int list(FabricClientCommandSource source) {
        List<ConfigEngine.ConfigFileInfo> files = MaceApi.configFiles();
        if (files.isEmpty()) {
            chat(source, "还没有配置文件（config/" + dev.macekill.api.ConfigManager.FOLDER_NAME + "）", ChatFormatting.GRAY);
            return 1;
        }
        chat(source, "Mace_config 配置文件（" + files.size() + " 个）：", ChatFormatting.GOLD);
        for (ConfigEngine.ConfigFileInfo info : files) {
            chat(source, " - " + info.fileName() + " [" + info.kindLabel() + "] " + info.summary(), ChatFormatting.GRAY);
        }
        return 1;
    }

    private static CompletableFuture<Suggestions> suggestConfigFiles(
            CommandContext<FabricClientCommandSource> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (ConfigEngine.ConfigFileInfo info : MaceApi.configFiles()) {
            if (info.fileName().toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(info.fileName());
            }
        }
        return builder.buildFuture();
    }

    private static int save(FabricClientCommandSource source, String rawName) {
        try {
            chat(source, MaceApi.saveModuleConfig(TargetConfigModule.MODULE_ID, rawName), ChatFormatting.GREEN);
            return 1;
        } catch (RuntimeException exception) {
            chat(source, "保存失败：" + exception.getMessage(), ChatFormatting.RED);
            return 0;
        }
    }

    private static int load(FabricClientCommandSource source, String rawName) {
        try {
            chat(source, MaceApi.loadModuleConfig(TargetConfigModule.MODULE_ID, rawName), ChatFormatting.GREEN);
            return 1;
        } catch (RuntimeException exception) {
            chat(source, "加载失败：" + exception.getMessage(), ChatFormatting.RED);
            return 0;
        }
    }

    private static void chat(FabricClientCommandSource source, String message, ChatFormatting color) {
        source.sendFeedback(Component.literal(message).withStyle(color));
    }
}
