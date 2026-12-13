package dev.macetarget;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Per-entity-type selection, the Meteor-style "Entities" list: every entity type can be toggled on
 * its own instead of being bucketed into hostile/passive/player. Stored next to the game config so
 * it survives restarts and does not depend on the NightX setting kinds.
 */
final class EntitySelection {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<List<String>>() { }.getType();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("macetarget").resolve("entities.json");

    private final Set<ResourceLocation> selected = new LinkedHashSet<>();

    static EntitySelection load() {
        EntitySelection selection = new EntitySelection();
        if (Files.isRegularFile(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                List<String> ids = GSON.fromJson(reader, TYPE);
                if (ids != null) {
                    for (String id : ids) {
                        ResourceLocation key = ResourceLocation.tryParse(id);
                        if (key != null) {
                            selection.selected.add(key);
                        }
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // A broken file must not take the module down; fall back to defaults.
            }
        }
        if (selection.selected.isEmpty()) {
            selection.selectAll();
        }
        return selection;
    }

    boolean contains(EntityType<?> type) {
        return selected.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    boolean toggle(EntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (!selected.remove(key)) {
            selected.add(key);
        }
        save();
        return selected.contains(key);
    }

    void selectAll() {
        selected.clear();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (key != null) {
                selected.add(key);
            }
        }
        save();
    }

    void clear() {
        selected.clear();
        save();
    }

    int count() {
        return selected.size();
    }

    List<EntityType<?>> sortedTypes() {
        List<EntityType<?>> types = new ArrayList<>(BuiltInRegistries.ENTITY_TYPE.stream().toList());
        types.sort((a, b) -> String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(a))
                .compareTo(String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(b))));
        return types;
    }

    void save() {
        try {
            Files.createDirectories(FILE.getParent());
            List<String> ids = new ArrayList<>();
            for (ResourceLocation key : selected) {
                ids.add(key.toString());
            }
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(ids, writer);
            }
        } catch (IOException | RuntimeException ignored) {
            // Persistence is best effort; the in-memory selection still works this session.
        }
    }
}
